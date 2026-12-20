package com.adayita.inventario.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
public class IndicesInventario implements ApplicationRunner {

    private static final Logger log =
            LoggerFactory.getLogger(
                    IndicesInventario.class
            );

    private final JdbcTemplate jdbcTemplate;

    public IndicesInventario(
            JdbcTemplate jdbcTemplate
    ) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void run(ApplicationArguments args) {

        jdbcTemplate.execute("""
                CREATE UNIQUE INDEX IF NOT EXISTS
                    uk_movimiento_descuento_venta
                ON movimientos_inventario (venta_id)
                WHERE tipo = 'DESCUENTO_VENTA'
                    AND venta_id IS NOT NULL
                """);

        jdbcTemplate.execute("""
                CREATE UNIQUE INDEX IF NOT EXISTS
                    uk_movimiento_inicial_inventario
                ON movimientos_inventario (inventario_id)
                WHERE tipo = 'INICIAL'
                """);

        jdbcTemplate.execute("""
                CREATE UNIQUE INDEX IF NOT EXISTS
                    uk_movimiento_cierre_inventario
                ON movimientos_inventario (inventario_id)
                WHERE tipo = 'CIERRE'
                """);

        jdbcTemplate.execute("""
                CREATE INDEX IF NOT EXISTS
                    idx_movimiento_usuario
                ON movimientos_inventario (usuario_id)
                """);

        jdbcTemplate.execute("""
                CREATE INDEX IF NOT EXISTS
                    idx_movimiento_fecha_hora
                ON movimientos_inventario (fecha_hora)
                """);

        log.info(
                "Índices de inventario verificados correctamente"
        );
    }
}