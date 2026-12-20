package com.adayita.producto.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
public class IndicesProducto implements ApplicationRunner {

    private static final Logger log =
            LoggerFactory.getLogger(IndicesProducto.class);

    private final JdbcTemplate jdbc;

    public IndicesProducto(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void run(ApplicationArguments args) {

        jdbc.execute("""
                CREATE UNIQUE INDEX IF NOT EXISTS
                uk_productos_nombre
                ON productos (UPPER(nombre))
                """);

        log.info("Índice único de productos verificado correctamente");
    }
}