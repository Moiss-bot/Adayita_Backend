package com.adayita.ventas.model;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "ventas", indexes = {
        @Index(name = "idx_ventas_fecha",
                columnList = "fecha"),
        @Index(name = "idx_ventas_cliente",
                columnList = "cliente_id"),
        @Index(name = "idx_ventas_usuario",
                columnList = "usuario_id"),
        @Index(name = "idx_ventas_inventario",
                columnList = "inventario_id"),
        @Index(name = "idx_ventas_estado",
                columnList = "estado"),
        @Index(name = "idx_ventas_caja",
                columnList = "caja_id")
})
public class Venta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "operation_key", nullable = false,
            unique = true, updatable = false)
    private UUID operationKey;

    @Column(name = "caja_id", updatable = false)
    private Long cajaId;

    @Column(name = "cliente_id")
    private Long clienteId;

    @Column(name = "cliente_nombre", length = 220)
    private String clienteNombre;

    @Column(name = "usuario_id", nullable = false)
    private Long usuarioId;

    @Column(name = "usuario_nombre",
            nullable = false, length = 50)
    private String usuarioNombre;

    @Column(name = "inventario_id", nullable = false)
    private Long inventarioId;

    @Column(name = "fecha", nullable = false, updatable = false)
    private Instant fecha;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal total = BigDecimal.ZERO;

    @Column(name = "total_cuartos", nullable = false)
    private Integer totalCuartos = 0;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private EstadoVenta estado = EstadoVenta.EN_PROCESO;

    @Column(name = "fecha_confirmacion")
    private Instant fechaConfirmacion;

    @Column(name = "fecha_anulacion")
    private Instant fechaAnulacion;

    @Column(name = "usuario_anulacion_id")
    private Long usuarioAnulacionId;

    @Column(name = "usuario_anulacion_nombre", length = 50)
    private String usuarioAnulacionNombre;

    @Column(name = "motivo_anulacion", length = 250)
    private String motivoAnulacion;

    @OneToMany(mappedBy = "venta", cascade = CascadeType.PERSIST)
    @OrderBy("id ASC")
    private List<VentaDetalle> detalles = new ArrayList<>();

    @Version
    private Long version;

    public Venta() {
    }

    @PrePersist
    public void prePersist() {

        if (fecha == null) {
            fecha = PeruTime.ahora();
        }
    }

    public void agregarDetalle(VentaDetalle detalle) {

        detalles.add(detalle);
        detalle.setVenta(this);
    }

    public Long getId() {
        return id;
    }

    public UUID getOperationKey() {
        return operationKey;
    }

    public void setOperationKey(UUID operationKey) {
        this.operationKey = operationKey;
    }

    public Long getCajaId() {
        return cajaId;
    }

    public void setCajaId(Long cajaId) {
        this.cajaId = cajaId;
    }

    public Long getClienteId() {
        return clienteId;
    }

    public void setClienteId(Long clienteId) {
        this.clienteId = clienteId;
    }

    public String getClienteNombre() {
        return clienteNombre;
    }

    public void setClienteNombre(String clienteNombre) {
        this.clienteNombre = clienteNombre;
    }

    public Long getUsuarioId() {
        return usuarioId;
    }

    public void setUsuarioId(Long usuarioId) {
        this.usuarioId = usuarioId;
    }

    public String getUsuarioNombre() {
        return usuarioNombre;
    }

    public void setUsuarioNombre(String usuarioNombre) {
        this.usuarioNombre = usuarioNombre;
    }

    public Long getInventarioId() {
        return inventarioId;
    }

    public void setInventarioId(Long inventarioId) {
        this.inventarioId = inventarioId;
    }

    public Instant getFecha() {
        return fecha;
    }

    public BigDecimal getTotal() {
        return total;
    }

    public void setTotal(BigDecimal total) {
        this.total = total;
    }

    public Integer getTotalCuartos() {
        return totalCuartos;
    }

    public void setTotalCuartos(Integer totalCuartos) {
        this.totalCuartos = totalCuartos;
    }

    public EstadoVenta getEstado() {
        return estado;
    }

    public void setEstado(EstadoVenta estado) {
        this.estado = estado;
    }

    public Instant getFechaConfirmacion() {
        return fechaConfirmacion;
    }

    public void setFechaConfirmacion(Instant fechaConfirmacion) {
        this.fechaConfirmacion = fechaConfirmacion;
    }

    public Instant getFechaAnulacion() {
        return fechaAnulacion;
    }

    public void setFechaAnulacion(Instant fechaAnulacion) {
        this.fechaAnulacion = fechaAnulacion;
    }

    public Long getUsuarioAnulacionId() {
        return usuarioAnulacionId;
    }

    public void setUsuarioAnulacionId(Long usuarioAnulacionId) {
        this.usuarioAnulacionId = usuarioAnulacionId;
    }

    public String getUsuarioAnulacionNombre() {
        return usuarioAnulacionNombre;
    }

    public void setUsuarioAnulacionNombre(
            String usuarioAnulacionNombre
    ) {
        this.usuarioAnulacionNombre = usuarioAnulacionNombre;
    }

    public String getMotivoAnulacion() {
        return motivoAnulacion;
    }

    public void setMotivoAnulacion(String motivoAnulacion) {
        this.motivoAnulacion = motivoAnulacion;
    }

    public List<VentaDetalle> getDetalles() {
        return detalles;
    }

    public Long getVersion() {
        return version;
    }
}