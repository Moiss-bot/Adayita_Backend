package com.adayita.caja.model;

import jakarta.persistence.*;

import lombok.Getter;
import lombok.Setter;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(
        name = "movimientos_caja",
        indexes = {
                @Index(
                        name = "idx_movimiento_caja",
                        columnList = "caja_id"
                ),
                @Index(
                        name = "idx_movimiento_caja_fecha",
                        columnList = "fecha_hora"
                )
        }
)
@Getter
@Setter
@NoArgsConstructor
public class MovimientoCaja {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Setter(AccessLevel.NONE)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "caja_id", nullable = false)
    private Caja caja;

    @Column(
            name = "operation_key",
            nullable = false,
            unique = true,
            updatable = false
    )
    private UUID operationKey;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TipoMovimientoCaja tipo;

    @Column(
            nullable = false,
            precision = 12,
            scale = 2
    )
    private BigDecimal monto;

    @Column(nullable = false, length = 250)
    private String motivo;

    @Column(name = "usuario_id", nullable = false)
    private Long usuarioId;

    @Column(
            name = "usuario_nombre",
            nullable = false,
            length = 100
    )
    private String usuarioNombre;

    @Column(
            name = "fecha_hora",
            nullable = false,
            updatable = false
    )
    @Setter(AccessLevel.NONE)
    private Instant fechaHora;

    @PrePersist
    private void prePersist() {

        if (fechaHora == null) {
            fechaHora = Instant.now();
        }
    }
}