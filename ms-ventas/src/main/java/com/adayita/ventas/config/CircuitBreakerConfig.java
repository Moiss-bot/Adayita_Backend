package com.adayita.ventas.config;

import feign.FeignException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.cloud.client.circuitbreaker.Customizer;
import org.springframework.cloud.circuitbreaker.resilience4j.Resilience4JCircuitBreakerFactory;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutionException;
import java.util.function.Predicate;

@Configuration
public class CircuitBreakerConfig {

    private static final Logger log =
            LoggerFactory.getLogger(
                    CircuitBreakerConfig.class
            );

    // CONFIGURACION DEL CIRCUIT BREAKER

    @Bean
    public Customizer<Resilience4JCircuitBreakerFactory>
    circuitBreakerCustomizer() {

        return factory -> factory.addCircuitBreakerCustomizer(
                circuitBreaker -> circuitBreaker
                        .getEventPublisher()
                        .onStateTransition(transition -> {

                            log.info(
                                    "Circuit Breaker [{}]: {}",
                                    transition.getCircuitBreakerName(),
                                    transition.getStateTransition()
                            );
                        })
        );
    }

    // IDENTIFICAR ERRORES DEL NEGOCIO

    public static boolean esErrorNegocio(
            Throwable throwable
    ) {

        Throwable causa = obtenerCausa(throwable);

        if (causa instanceof FeignException ex) {

            return switch (ex.status()) {

                case 400, 401, 403, 404, 409, 422 -> true;

                default -> false;
            };
        }

        return false;
    }

    // IDENTIFICAR FALLOS TECNICOS

    public static boolean esFalloTecnico(
            Throwable throwable
    ) {

        return !esErrorNegocio(throwable);
    }

    // OBTENER CAUSA ORIGINAL

    private static Throwable obtenerCausa(
            Throwable throwable
    ) {

        Throwable causa = throwable;

        while ((causa instanceof CompletionException
                || causa instanceof ExecutionException)
                && causa.getCause() != null
                && causa.getCause() != causa) {

            causa = causa.getCause();
        }

        return causa;
    }

    // PREDICADO PARA IGNORAR ERRORES DEL NEGOCIO

    public static class ErrorNegocioPredicate
            implements Predicate<Throwable> {

        @Override
        public boolean test(Throwable throwable) {

            return esErrorNegocio(throwable);
        }
    }
}