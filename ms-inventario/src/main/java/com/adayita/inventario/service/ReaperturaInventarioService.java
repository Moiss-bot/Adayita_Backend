package com.adayita.inventario.service;

import com.adayita.inventario.dto.*;
import com.adayita.inventario.model.*;
import com.adayita.inventario.repository.*;
import com.adayita.inventario.mapper.InventarioMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import java.util.Objects;
import java.util.UUID;

@Service
public class ReaperturaInventarioService {
    private final InventarioRepository inventarios;
    private final MovimientoInventarioRepository movimientos;
    private final InventarioIdempotenteService bloqueo;
    private final InventarioMapper mapper;
    private final JdbcTemplate jdbc;
    public ReaperturaInventarioService(InventarioRepository inventarios, MovimientoInventarioRepository movimientos,
            InventarioIdempotenteService bloqueo, InventarioMapper mapper, JdbcTemplate jdbc) {
        this.inventarios=inventarios; this.movimientos=movimientos; this.bloqueo=bloqueo; this.mapper=mapper; this.jdbc=jdbc;
    }

    @Transactional
    public InventarioResponse reabrir(Long id, ReaperturaInternaRequest request, Long usuarioId) {
        bloqueo.bloquearOperaciones();
        Inventario inventario=inventarios.findOneById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND,"Inventario no encontrado"));
        var prev=jdbc.query("SELECT inventario_id,cierre_operation_key,usuario_id FROM inventario_reaperturas WHERE operation_key=?",
                (rs,n)->new Registro(rs.getLong(1),rs.getObject(2,UUID.class),rs.getLong(3)),request.operationKey());
        if (!prev.isEmpty()) {
            Registro r=prev.getFirst();
            if (!Objects.equals(r.id(),id) || !Objects.equals(r.cierre(),request.cierreOperationKey())
                    || !Objects.equals(r.usuarioId(),usuarioId) || inventario.getEstado()!=EstadoInventario.ABIERTO)
                throw conflicto("La reapertura no corresponde al inventario actual");
            return mapper.toResponse(inventario);
        }
        if (inventario.getEstado()!=EstadoInventario.CERRADO || !inventarios.findByEstadoOrderByFechaDesc(EstadoInventario.ABIERTO).isEmpty())
            throw conflicto("El inventario no está cerrado o existe otro inventario abierto");
        var cierres=movimientos.findByInventario_IdAndTipoOrderByFechaHoraDescIdDesc(id,TipoMovimiento.CIERRE);
        if (cierres.isEmpty() || !Objects.equals(cierres.getFirst().getOperationKey(),request.cierreOperationKey())
                || !Objects.equals(cierres.getFirst().getStockNuevo(),inventario.getCuartosDisponibles()))
            throw conflicto("El cierre o stock de inventario no coincide");
        if (Boolean.TRUE.equals(jdbc.queryForObject("SELECT EXISTS (SELECT 1 FROM inventario_reaperturas WHERE cierre_operation_key=?)",
                Boolean.class,request.cierreOperationKey())))
            throw conflicto("El cierre de inventario ya fue reabierto");
        jdbc.update("""
                INSERT INTO inventario_reaperturas(operation_key,inventario_id,cierre_operation_key,usuario_id,cierre_anterior)
                SELECT ?,id,?,?,to_jsonb(i) FROM inventarios i WHERE id=?
                """,request.operationKey(),request.cierreOperationKey(),usuarioId,id);
        // No producir, descontar ni reponer stock. Mantener el inventario original.
        inventario.setFechaCierre(null);
        inventario.setUsuarioCierreId(null);
        inventario.setEstado(EstadoInventario.ABIERTO);
        return mapper.toResponse(inventarios.saveAndFlush(inventario));
    }
    private record Registro(Long id,UUID cierre,Long usuarioId) {}
    private ResponseStatusException conflicto(String m) {return new ResponseStatusException(HttpStatus.CONFLICT,m);}
}
