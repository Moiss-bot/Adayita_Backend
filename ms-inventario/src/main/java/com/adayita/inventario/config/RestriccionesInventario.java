package com.adayita.inventario.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class RestriccionesInventario
        implements ApplicationRunner {

    private static final Logger log =
            LoggerFactory.getLogger(
                    RestriccionesInventario.class
            );

    private final JdbcTemplate jdbcTemplate;

    public RestriccionesInventario(
            JdbcTemplate jdbcTemplate
    ) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {

        agregarRestriccion(
                "inventarios",
                "ck_inventario_cuartos_iniciales_v2",
                "cuartos_iniciales >= 0"
        );

        // La nueva restricción se valida antes de retirar la antigua.
        eliminarRestriccionAnterior("inventarios", "ck_inventario_cuartos_iniciales");

        agregarRestriccion(
                "inventarios",
                "ck_inventario_cuartos_disponibles",
                "cuartos_disponibles >= 0"
        );

        agregarRestriccion(
                "inventarios",
                "ck_inventario_stock_minimo",
                "stock_minimo >= 0"
        );

        agregarRestriccion(
                "inventarios",
                "ck_inventario_estado",
                "estado IN ('ABIERTO', 'CERRADO')"
        );

        agregarRestriccion(
                "inventarios",
                "ck_inventario_datos_cierre",
                """
                (
                    estado = 'ABIERTO'
                    AND fecha_cierre IS NULL
                    AND usuario_cierre_id IS NULL
                )
                OR
                (
                    estado = 'CERRADO'
                    AND fecha_cierre IS NOT NULL
                    AND usuario_cierre_id IS NOT NULL
                    AND fecha_cierre >= fecha_apertura
                )
                """
        );

        agregarRestriccion(
                "movimientos_inventario",
                "ck_movimiento_stock_anterior",
                "stock_anterior >= 0"
        );

        agregarRestriccion(
                "movimientos_inventario",
                "ck_movimiento_stock_nuevo",
                "stock_nuevo >= 0"
        );

        agregarRestriccion(
                "movimientos_inventario",
                "ck_movimiento_cantidad_v2",
                """
                (
                    tipo = 'CIERRE'
                    AND cantidad_cuartos = 0
                )
                OR
                (
                    tipo = 'INICIAL'
                    AND cantidad_cuartos >= 0
                )
                OR
                (
                    tipo NOT IN ('CIERRE', 'INICIAL')
                    AND cantidad_cuartos > 0
                )
                """
        );

        eliminarRestriccionAnterior("movimientos_inventario", "ck_movimiento_cantidad");

        agregarRestriccion(
                "movimientos_inventario",
                "ck_movimiento_venta",
                """
                tipo NOT IN (
                    'DESCUENTO_VENTA',
                    'REPOSICION_ANULACION'
                )
                OR
                (
                    venta_id IS NOT NULL
                    AND venta_id > 0
                )
                """
        );

        agregarRestriccion(
                "movimientos_inventario",
                "ck_movimiento_operacion_origen",
                """
                (
                    tipo = 'REPOSICION_ANULACION'
                    AND operacion_origen_key IS NOT NULL
                )
                OR
                (
                    tipo <> 'REPOSICION_ANULACION'
                    AND operacion_origen_key IS NULL
                )
                """
        );

        agregarRestriccion(
                "movimientos_inventario",
                "ck_movimiento_coherencia_stock",
                """
                CASE
                    WHEN tipo IN (
                        'INICIAL',
                        'PRODUCCION_ADICIONAL',
                        'AJUSTE_ENTRADA',
                        'REPOSICION_ANULACION'
                    )
                    THEN stock_nuevo::bigint =
                         stock_anterior::bigint + cantidad_cuartos

                    WHEN tipo IN (
                        'DESCUENTO_VENTA',
                        'AJUSTE_SALIDA'
                    )
                    THEN stock_nuevo::bigint =
                         stock_anterior::bigint - cantidad_cuartos

                    WHEN tipo = 'CIERRE'
                    THEN stock_nuevo = stock_anterior

                    ELSE FALSE
                END
                """
        );

        log.info(
                "Restricciones de inventario verificadas correctamente"
        );
    }

    private void eliminarRestriccionAnterior(String tabla, String nombre) {
        // Identificadores fijos y controlados por esta clase.
        if (existeRestriccion(tabla, nombre)) {
            jdbcTemplate.execute("ALTER TABLE " + tabla
                    + " DROP CONSTRAINT " + nombre);
        }
    }

    private void agregarRestriccion(
            String tabla,
            String nombre,
            String condicion
    ) {

        if (!existeRestriccion(tabla, nombre)) {

            jdbcTemplate.execute(
                    "ALTER TABLE " + tabla
                            + " ADD CONSTRAINT " + nombre
                            + " CHECK (" + condicion + ")"
            );
        }
    }

    private boolean existeRestriccion(String tabla, String nombre) {
        Boolean existe = jdbcTemplate.queryForObject(
                """
                SELECT EXISTS (
                    SELECT 1
                    FROM pg_constraint
                    WHERE conname = ?
                    AND conrelid = to_regclass(?)
                )
                """,
                Boolean.class,
                nombre,
                tabla
        );

        return Boolean.TRUE.equals(existe);
    }
}
