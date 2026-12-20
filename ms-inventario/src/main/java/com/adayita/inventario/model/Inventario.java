package com.adayita.inventario.model;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.Instant;

@Entity
@Table(name = "inventarios")
public class Inventario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private LocalDate fecha;

    @Column(name = "cuartos_iniciales", nullable = false)
    private Integer cuartosIniciales;

    @Column(name = "cuartos_disponibles", nullable = false)
    private Integer cuartosDisponibles;

    @Column(name = "stock_minimo", nullable = false)
    private Integer stockMinimo = 8;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoInventario estado = EstadoInventario.ABIERTO;

    @Column(name = "usuario_apertura_id", nullable = false)
    private Long usuarioAperturaId;

    @Column(name = "usuario_cierre_id")
    private Long usuarioCierreId;

    @Column(name = "fecha_apertura", nullable = false)
    private Instant fechaApertura;

    @Column(name = "fecha_cierre")
    private Instant fechaCierre;

    @Version
    private Long version;

    public Inventario() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public LocalDate getFecha() {
        return fecha;
    }

    public void setFecha(LocalDate fecha) {
        this.fecha = fecha;
    }

    public Integer getCuartosIniciales() {
        return cuartosIniciales;
    }

    public void setCuartosIniciales(Integer cuartosIniciales) {
        this.cuartosIniciales = cuartosIniciales;
    }

    public Integer getCuartosDisponibles() {
        return cuartosDisponibles;
    }

    public void setCuartosDisponibles(Integer cuartosDisponibles) {
        this.cuartosDisponibles = cuartosDisponibles;
    }

    public Integer getStockMinimo() {
        return stockMinimo;
    }

    public void setStockMinimo(Integer stockMinimo) {
        this.stockMinimo = stockMinimo;
    }

    public EstadoInventario getEstado() {
        return estado;
    }

    public void setEstado(EstadoInventario estado) {
        this.estado = estado;
    }

    public Long getUsuarioAperturaId() {
        return usuarioAperturaId;
    }

    public void setUsuarioAperturaId(Long usuarioAperturaId) {
        this.usuarioAperturaId = usuarioAperturaId;
    }

    public Long getUsuarioCierreId() {
        return usuarioCierreId;
    }

    public void setUsuarioCierreId(Long usuarioCierreId) {
        this.usuarioCierreId = usuarioCierreId;
    }

    public Instant getFechaApertura() {
        return fechaApertura;
    }

    public void setFechaApertura(Instant fechaApertura) {
        this.fechaApertura = fechaApertura;
    }

    public Instant getFechaCierre() {
        return fechaCierre;
    }

    public void setFechaCierre(Instant fechaCierre) {
        this.fechaCierre = fechaCierre;
    }

    public Long getVersion() {
        return version;
    }
}