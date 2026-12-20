package com.adayita.caja.exception;

import feign.FeignException;

import jakarta.validation.ConstraintViolationException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.cloud.client.circuitbreaker.NoFallbackAvailableException;

import org.springframework.context.support.DefaultMessageSourceResolvable;

import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.dao.DataIntegrityViolationException;

import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;

import org.springframework.http.converter.HttpMessageNotReadableException;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;

import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.MissingServletRequestParameterException;

import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.server.ResponseStatusException;

import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.Map;
import java.util.stream.Collectors;

@RestControllerAdvice
public class ApiExceptionHandler {

    private static final Logger log =
            LoggerFactory.getLogger(
                    ApiExceptionHandler.class
            );

    private static final ZoneId ZONA_PERU =
            ZoneId.of("America/Lima");

    // ERRORES DE VALIDACION

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> validation(
            MethodArgumentNotValidException ex
    ) {

        String mensaje =
                ex.getBindingResult()
                        .getAllErrors()
                        .stream()
                        .map(
                                DefaultMessageSourceResolvable
                                        ::getDefaultMessage
                        )
                        .filter(valor ->
                                valor != null
                                        && !valor.isBlank()
                        )
                        .distinct()
                        .collect(
                                Collectors.joining(". ")
                        );

        return response(

                HttpStatus.BAD_REQUEST,

                mensaje
        );
    }

    // ERRORES DE VALIDACION DE RESTRICCIONES

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<Map<String, Object>> constraint(
            ConstraintViolationException ex
    ) {

        String mensaje =
                ex.getConstraintViolations()
                        .stream()
                        .map(violacion ->
                                violacion.getMessage()
                        )
                        .distinct()
                        .collect(
                                Collectors.joining(". ")
                        );

        return response(

                HttpStatus.BAD_REQUEST,

                mensaje
        );
    }

    // EXCEPCIONES CONTROLADAS DEL NEGOCIO

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, Object>> status(
            ResponseStatusException ex
    ) {

        return response(

                ex.getStatusCode(),

                ex.getReason()
        );
    }

    // DATOS INCORRECTOS EN LA SOLICITUD

    @ExceptionHandler({

            HttpMessageNotReadableException.class,

            MethodArgumentTypeMismatchException.class,

            MissingServletRequestParameterException.class,

            MissingRequestHeaderException.class
    })
    public ResponseEntity<Map<String, Object>> solicitudInvalida(
            Exception ex
    ) {

        return response(

                HttpStatus.BAD_REQUEST,

                "Revisa los datos enviados en la solicitud"
        );
    }

    // CONFLICTOS DE BASE DE DATOS

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, Object>> integrity(
            DataIntegrityViolationException ex
    ) {

        return response(

                HttpStatus.CONFLICT,

                "La operación ya existe o entra en conflicto "
                        + "con los datos registrados"
        );
    }

    // CONFLICTOS DE CONCURRENCIA

    @ExceptionHandler(ConcurrencyFailureException.class)
    public ResponseEntity<Map<String, Object>> concurrencia(
            ConcurrencyFailureException ex
    ) {

        return response(

                HttpStatus.CONFLICT,

                "La caja está siendo modificada por otra operación. "
                        + "Intente nuevamente con la misma clave"
        );
    }

    // AUTENTICACION REQUERIDA

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<Map<String, Object>> authentication(
            AuthenticationException ex
    ) {

        return response(

                HttpStatus.UNAUTHORIZED,

                "Autenticación requerida"
        );
    }

    // ACCESO DENEGADO

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<Map<String, Object>> accessDenied(
            AccessDeniedException ex
    ) {

        return response(

                HttpStatus.FORBIDDEN,

                "No tienes permisos para realizar esta operación"
        );
    }

    // ERRORES DE COMUNICACION ENTRE MICROSERVICIOS

    @ExceptionHandler(FeignException.class)
    public ResponseEntity<Map<String, Object>> feign(
            FeignException ex
    ) {

        log.warn(
                "Error de comunicación interna. Estado remoto: {}",
                ex.status()
        );

        HttpStatus status =
                ex.status() >= 500 || ex.status() <= 0
                        ? HttpStatus.SERVICE_UNAVAILABLE
                        : HttpStatus.BAD_GATEWAY;

        return response(

                status,

                "No se pudo obtener una respuesta válida "
                        + "del microservicio solicitado"
        );
    }

    // CIRCUIT BREAKER

    @ExceptionHandler(NoFallbackAvailableException.class)
    public ResponseEntity<Map<String, Object>> circuitBreaker(
            NoFallbackAvailableException ex
    ) {

        log.warn(
                "No se pudo completar una llamada interna protegida"
        );

        return response(

                HttpStatus.SERVICE_UNAVAILABLE,

                "El servicio solicitado no está disponible. "
                        + "Intente nuevamente más tarde"
        );
    }

    // ERRORES INESPERADOS

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> generic(
            Exception ex
    ) {

        log.error(
                "Error inesperado al procesar una operación de caja",
                ex
        );

        return response(

                HttpStatus.INTERNAL_SERVER_ERROR,

                "Error interno al procesar la operación de caja"
        );
    }

    // CONSTRUIR RESPUESTA DE ERROR

    private ResponseEntity<Map<String, Object>> response(

            HttpStatusCode status,

            String mensaje
    ) {

        HttpStatus httpStatus =
                HttpStatus.resolve(
                        status.value()
                );

        String error =
                httpStatus == null
                        ? "HTTP " + status.value()
                        : httpStatus.getReasonPhrase();

        String mensajeFinal =
                mensaje == null || mensaje.isBlank()
                        ? error
                        : mensaje;

        return ResponseEntity.status(status).body(

                Map.of(

                        "timestamp",
                        OffsetDateTime.now(ZONA_PERU).toString(),

                        "status",
                        status.value(),

                        "error",
                        error,

                        "message",
                        mensajeFinal
                )
        );
    }
}