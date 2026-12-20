package com.adayita.ventas.service;

import com.adayita.ventas.dto.*;
import com.adayita.ventas.model.*;
import com.adayita.ventas.repository.JornadaVentaRepository;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Service
public class ReaperturaJornadaService {
    private final JornadaVentaRepository jornadas;
    private final JornadaAdmisionService admision;
    private final JornadaVentaService consulta;
    private final JdbcTemplate jdbc;
    public ReaperturaJornadaService(JornadaVentaRepository jornadas,JornadaAdmisionService admision,
            JornadaVentaService consulta,JdbcTemplate jdbc) {
        this.jornadas=jornadas;this.admision=admision;this.consulta=consulta;this.jdbc=jdbc;
    }

    @Transactional
    public JornadaVentaResponse reabrir(Long id, ReaperturaInternaRequest request) {
        admision.bloquearJornada();
        var jornada=jornadas.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND,"Jornada no encontrada"));
        var prev=jdbc.query("SELECT caja_id,cierre_operation_key FROM jornada_reaperturas WHERE operation_key=?",
                (rs,n)->new Registro(rs.getLong(1),rs.getObject(2,UUID.class)),request.operationKey());
        if (!prev.isEmpty()) {
            Registro r=prev.getFirst();
            if (!Objects.equals(r.id(),id) || !Objects.equals(r.cierre(),request.cierreOperationKey())
                    || jornada.getEstado()!=EstadoJornadaVenta.ABIERTA)
                throw conflicto("La reapertura no corresponde a la jornada actual");
            return consulta.consultar(id);
        }
        if (jornada.getEstado()!=EstadoJornadaVenta.CERRADA || jornada.getInventarioId()==null
                || !Objects.equals(jornada.getCierreOperationKey(),request.cierreOperationKey()))
            throw conflicto("No coincide el cierre de la jornada de ventas");
        if (!jornadas.findAllByEstadoIn(List.of(EstadoJornadaVenta.ABIERTA,EstadoJornadaVenta.CIERRE_EN_PROCESO)).isEmpty()
                || Boolean.TRUE.equals(jdbc.queryForObject("SELECT EXISTS (SELECT 1 FROM jornadas_venta WHERE caja_id>?)",Boolean.class,id))
                || jornadas.cierreArchivado(request.cierreOperationKey()))
            throw conflicto("Existe otra jornada activa, posterior o un cierre ya reabierto");
        jdbc.update("""
                INSERT INTO jornada_reaperturas(operation_key,caja_id,cierre_operation_key,cierre_anterior)
                SELECT ?,caja_id,?,to_jsonb(j) FROM jornadas_venta j WHERE caja_id=?
                """,request.operationKey(),request.cierreOperationKey(),id);
        jornada.setCierreOperationKey(null);
        jornada.setFechaSolicitudCierre(null);
        jornada.setFechaCierre(null);
        jornada.setCantidadVentas(null);
        jornada.setTotalVentas(null);
        jornada.setTotalEfectivo(null);
        jornada.setTotalYape(null);
        jornada.setTotalDeuda(null);
        jornada.setEstado(EstadoJornadaVenta.ABIERTA);
        jornadas.saveAndFlush(jornada);
        return consulta.consultar(id);
    }
    private record Registro(Long id,UUID cierre) {}
    private ResponseStatusException conflicto(String m) {return new ResponseStatusException(HttpStatus.CONFLICT,m);}
}
