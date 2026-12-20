package com.adayita.caja.service;

import com.adayita.caja.client.*;
import com.adayita.caja.dto.*;
import com.adayita.caja.mapper.CajaMapper;
import com.adayita.caja.model.*;
import com.adayita.caja.repository.CajaRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Service
public class ReaperturaCajaService {
    // Same global lock as CajaPersistenciaService.reservarApertura.
    private static final long LOCK_APERTURA=0x4144415943414A41L;
    private final CajaRepository cajas;
    private final CajaMapper mapper;
    private final InventarioClient inventario;
    private final VentaClient ventas;
    private final JdbcTemplate jdbc;
    private final ObjectMapper json;
    private final TransactionTemplate tx;
    private final String tokenVentas,tokenInventario;

    public ReaperturaCajaService(CajaRepository cajas,CajaMapper mapper,InventarioClient inventario,
            VentaClient ventas,JdbcTemplate jdbc,ObjectMapper json,PlatformTransactionManager tm,
            @Value("${caja.internal.token:}") String tokenVentas,
            @Value("${caja.inventario-token:}") String tokenInventario) {
        this.cajas=cajas;this.mapper=mapper;this.inventario=inventario;this.ventas=ventas;this.jdbc=jdbc;this.json=json;
        this.tokenVentas=tokenVentas;this.tokenInventario=tokenInventario;
        tx=new TransactionTemplate(tm);
        tx.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        tx.setIsolationLevel(TransactionDefinition.ISOLATION_READ_COMMITTED);
    }

    public CajaResponse reabrir(Long id,ReabrirCajaRequest request,Long usuarioId,String usuario,String authorization) {
        if (request==null || request.operationKey()==null || request.cierreOperationKey()==null
                || request.operationKey().equals(request.cierreOperationKey()) || request.motivo()==null
                || request.motivo().isBlank() || request.motivo().strip().length()>250 || !request.efectivoEnCaja()
                || usuarioId==null || usuarioId<=0 || usuario==null || usuario.isBlank() || usuario.length()>100)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Motivo y confirmación de efectivo obligatorios");
        if (tokenVentas==null || tokenVentas.isBlank() || tokenInventario==null || tokenInventario.isBlank())
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Comunicación interna no configurada");
        // Durable reservation before any remote mutation.
        tx.executeWithoutResult(status->reservar(id,request,usuarioId,usuario,authorization));
        try {
            // Serializes attempts for this box, including retries after a timeout.
            return Objects.requireNonNull(tx.execute(status->finalizar(id,request,authorization)));
        } catch (ResponseStatusException ex) {
            throw ex;
        } catch (RuntimeException ex) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Reapertura pendiente. Reintente la misma operación desde Caja; no genere una nueva clave.",ex);
        }
    }

    private void reservar(Long id,ReabrirCajaRequest r,Long usuarioId,String usuario,String authorization) {
        jdbc.queryForObject("SELECT 1 FROM pg_advisory_xact_lock(?)",Integer.class,LOCK_APERTURA);
        Caja caja=bloquear(id);
        var previa=buscar(r.operationKey());
        if (previa!=null) {
            if (!Objects.equals(previa.cajaId(),id) || !Objects.equals(previa.usuarioId(),usuarioId)
                    || !Objects.equals(previa.cierreOperationKey(),r.cierreOperationKey())
                    || !previa.motivo().equals(r.motivo().strip()))
                throw conflicto("La clave de reapertura ya corresponde a otra solicitud");
            return;
        }
        if (caja.getEstado()!=EstadoCaja.CERRADA || caja.getTipo()!=TipoCaja.VENTAS
                || caja.getInventarioId()==null || !caja.getFecha().equals(PeruTime.hoy())
                || caja.getFechaCierre()==null || !Objects.equals(caja.getCierreOperationKey(),r.cierreOperationKey()))
            throw conflicto("Solo se puede reabrir el cierre vigente de la caja de ventas de hoy");
        if (Boolean.TRUE.equals(jdbc.queryForObject("SELECT EXISTS (SELECT 1 FROM cajas WHERE id>? OR estado<>'CERRADA')",
                Boolean.class,id)) || cajas.cierreArchivado(r.cierreOperationKey()))
            throw conflicto("Existe otra caja activa o posterior, o el cierre ya fue reabierto");

        // Preflight: do not reserve if a service is unavailable or the remote closure disagrees.
        Integer stockAlCierre;
        try {
            var j=ventas.consultarJornada(id,authorization,tokenVentas);
            var i=inventario.obtenerInventario(caja.getInventarioId(),authorization);
            if (j==null || !Objects.equals(j.cajaId(),id) || !Objects.equals(j.inventarioId(),caja.getInventarioId())
                    || !Objects.equals(j.fecha(),caja.getFecha()) || !"CERRADA".equals(j.estado())
                    || !Objects.equals(j.cierreOperationKey(),r.cierreOperationKey())
                    || j.operacionesPendientes()==null || j.operacionesPendientes()!=0L
                    || i==null || !Objects.equals(i.id(),caja.getInventarioId()) || !Objects.equals(i.fecha(),caja.getFecha())
                    || !"CERRADO".equals(i.estado()) || i.cuartosDisponibles()==null || i.cuartosDisponibles()<0)
                throw conflicto("No coinciden los cierres de ventas e inventario");
            stockAlCierre=i.cuartosDisponibles();
        } catch (ResponseStatusException ex) {throw ex;}
        catch (RuntimeException ex) {throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"No se pudo verificar el cierre original",ex);}

        jdbc.update("""
                INSERT INTO caja_reaperturas(operation_key,caja_id,cierre_operation_key,usuario_id,usuario_nombre,motivo,cierre_anterior)
                SELECT ?,id,?,?,?,?,to_jsonb(c) || jsonb_build_object('cuartos_disponibles',CAST(? AS integer)) FROM cajas c WHERE id=?
                """,r.operationKey(),r.cierreOperationKey(),usuarioId,usuario,r.motivo().strip(),stockAlCierre,id);
        // Existing pending state participates in the active-session unique index.
        // Preserve the old close fields until all remote operations are confirmed.
        caja.setEstado(EstadoCaja.APERTURA_EN_PROCESO);
        caja.setMensajeError("Reapertura de caja pendiente de confirmación");
        cajas.saveAndFlush(caja);
    }

    private CajaResponse finalizar(Long id,ReabrirCajaRequest r,String authorization) {
        Caja caja=bloquear(id);
        var auditoria=buscar(r.operationKey());
        if (auditoria==null || !Objects.equals(auditoria.cajaId(),id)) throw conflicto("No existe la reserva de reapertura");
        if (auditoria.confirmada()!=null) return mapper.toResponse(caja);
        if (caja.getEstado()!=EstadoCaja.APERTURA_EN_PROCESO || !Objects.equals(caja.getCierreOperationKey(),r.cierreOperationKey()))
            throw conflicto("La caja no tiene la reapertura pendiente indicada");
        var interna=new ReaperturaInternaRequest(r.operationKey(),r.cierreOperationKey());
        InventarioDTO i=inventario.reabrirInventario(caja.getInventarioId(),authorization,tokenInventario,interna);
        if (i==null || !Objects.equals(i.id(),caja.getInventarioId()) || !Objects.equals(i.fecha(),caja.getFecha())
                || !"ABIERTO".equals(i.estado()) || i.fechaCierre()!=null || i.cuartosDisponibles()==null || i.cuartosDisponibles()<0)
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,"Inventario no confirmado");
        JornadaVentaDTO j=ventas.reabrirJornada(id,authorization,tokenVentas,interna);
        if (j==null || !Objects.equals(j.cajaId(),id) || !Objects.equals(j.inventarioId(),caja.getInventarioId())
                || !Objects.equals(j.fecha(),caja.getFecha()) || !Objects.equals(j.aperturaOperationKey(),caja.getAperturaOperationKey())
                || !"ABIERTA".equals(j.estado()) || j.cierreOperationKey()!=null)
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,"Jornada de ventas no confirmada");

        // The prior closure remains immutable in the audit table. Current totals
        // are recalculated from the original sales, payments and manual movements.
        caja.setCierreOperationKey(null);
        caja.setUsuarioCierreId(null);caja.setUsuarioCierreNombre(null);
        caja.setFechaSolicitudCierre(null);caja.setFechaCierre(null);caja.setObservacion(null);
        caja.setCantidadVentas(null);caja.setTotalVentas(null);caja.setTotalEfectivo(null);caja.setTotalYape(null);
        caja.setTotalDeuda(null);caja.setTotalIngresos(null);caja.setTotalEgresos(null);
        caja.setEfectivoEsperado(null);caja.setEfectivoContado(null);caja.setDiferenciaEfectivo(null);
        caja.setYapeVerificado(null);caja.setDiferenciaYape(null);
        caja.setEstado(EstadoCaja.ABIERTA);caja.setMensajeError(null);
        Caja guardada=cajas.saveAndFlush(caja);
        jdbc.update("UPDATE caja_reaperturas SET confirmada=now() WHERE operation_key=?",r.operationKey());
        return mapper.toResponse(guardada);
    }

    public List<ReaperturaCajaResponse> historial(Long id) {
        if (!cajas.existsById(id)) throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Caja no encontrada");
        return jdbc.query("SELECT * FROM caja_reaperturas WHERE caja_id=? ORDER BY solicitada DESC", fila(), id);
    }
    private ReaperturaCajaResponse buscar(UUID key) {
        var rows=jdbc.query("SELECT * FROM caja_reaperturas WHERE operation_key=?",fila(),key);
        return rows.isEmpty()?null:rows.getFirst();
    }
    private RowMapper<ReaperturaCajaResponse> fila() {
        return (rs,n)->{
            try {
                var confirmada=rs.getTimestamp("confirmada");
                return new ReaperturaCajaResponse(rs.getObject("operation_key",UUID.class),rs.getObject("cierre_operation_key",UUID.class),
                    rs.getLong("caja_id"),rs.getLong("usuario_id"),rs.getString("usuario_nombre"),rs.getString("motivo"),
                    rs.getTimestamp("solicitada").toInstant(),confirmada==null?null:confirmada.toInstant(),
                    json.readTree(rs.getString("cierre_anterior")));
            } catch(JsonProcessingException ex) {throw new IllegalStateException("Auditoría de cierre inválida",ex);}
        };
    }
    private Caja bloquear(Long id) {return cajas.findOneById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Caja no encontrada"));}
    private ResponseStatusException conflicto(String m) {return new ResponseStatusException(HttpStatus.CONFLICT,m);}
}
