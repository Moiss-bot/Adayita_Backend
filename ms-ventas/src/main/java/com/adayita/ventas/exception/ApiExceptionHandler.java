package com.adayita.ventas.exception;

import feign.FeignException;

import io.github.resilience4j.circuitbreaker.CallNotPermittedException;

import jakarta.validation.ConstraintViolationException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;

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

import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import org.springframework.web.server.ResponseStatusException;

import java.time.OffsetDateTime;
import java.time.ZoneId;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.TimeoutException;
import java.util.stream.Collectors;

@RestControllerAdvice
public class ApiExceptionHandler {

    private static final Logger log =
            LoggerFactory.getLogger(
                    ApiExceptionHandler.class
            );

    private static final ZoneId ZONA_PERU =
            ZoneId.of("America/Lima");

    // VALIDACION DEL BODY

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> validation(
            MethodArgumentNotValidException ex
    ) {

        Map<String, String> errores =
                new LinkedHashMap<>();

        ex.getBindingResult()
                .getFieldErrors()
                .forEach(error ->
                        errores.putIfAbsent(
                                error.getField(),
                                error.getDefaultMessage() == null
                                        ? "Valor inválido"
                                        : error.getDefaultMessage()
                        )
                );

        return response(
                HttpStatus.BAD_REQUEST,
                "Los datos enviados no son válidos",
                errores
        );
    }

    // VALIDACION DE PARAMETROS

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<Map<String, Object>> constraint(
            ConstraintViolationException ex
    ) {

        String mensaje = ex.getConstraintViolations()
                .stream()
                .map(error ->
                        error.getPropertyPath()
                                + ": "
                                + error.getMessage()
                )
                .distinct()
                .collect(Collectors.joining(". "));

        return response(
                HttpStatus.BAD_REQUEST,
                mensaje
        );
    }

    // VALIDACION DE METODOS

    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<Map<String, Object>> methodValidation(
            HandlerMethodValidationException ex
    ) {

        return response(
                ex.getStatusCode(),
                ex.isForReturnValue()
                        ? "Error interno de validación"
                        : "Los parámetros enviados no son válidos"
        );
    }

    // JSON INCORRECTO

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, Object>> invalidJson(
            HttpMessageNotReadableException ex
    ) {

        return response(
                HttpStatus.BAD_REQUEST,
                "El cuerpo de la solicitud contiene datos inválidos"
        );
    }

    // TIPO DE PARAMETRO INCORRECTO

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<Map<String, Object>> invalidType(
            MethodArgumentTypeMismatchException ex
    ) {

        return response(
                HttpStatus.BAD_REQUEST,
                "Valor inválido para el parámetro: "
                        + ex.getName()
        );
    }

    // PARAMETRO OBLIGATORIO FALTANTE

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<Map<String, Object>> missingParameter(
            MissingServletRequestParameterException ex
    ) {

        return response(
                HttpStatus.BAD_REQUEST,
                "Falta el parámetro obligatorio: "
                        + ex.getParameterName()
        );
    }

    // CABECERA OBLIGATORIA FALTANTE

    @ExceptionHandler(MissingRequestHeaderException.class)
    public ResponseEntity<Map<String, Object>> missingHeader(
            MissingRequestHeaderException ex
    ) {

        if ("Authorization".equalsIgnoreCase(
                ex.getHeaderName()
        )) {

            return response(
                    HttpStatus.UNAUTHORIZED,
                    "Token de acceso requerido"
            );
        }

        return response(
                HttpStatus.BAD_REQUEST,
                "Falta una cabecera obligatoria"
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

    // USUARIO NO AUTENTICADO

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<Map<String, Object>> authentication(
            AuthenticationException ex
    ) {

        return response(
                HttpStatus.UNAUTHORIZED,
                "Usuario no autenticado"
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

    // CONFLICTOS DE INTEGRIDAD

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, Object>> integrity(
            DataIntegrityViolationException ex
    ) {

        log.warn(
                "Conflicto de integridad en ms-ventas: {}",
                ex.getClass().getSimpleName()
        );

        return response(
                HttpStatus.CONFLICT,
                "La operación genera un conflicto con los registros existentes"
        );
    }

    // CONFLICTOS DE CONCURRENCIA

    @ExceptionHandler(OptimisticLockingFailureException.class)
    public ResponseEntity<Map<String, Object>> concurrency(
            OptimisticLockingFailureException ex
    ) {

        return response(
                HttpStatus.CONFLICT,
                "El registro fue modificado por otra operación. "
                        + "Consulta su estado antes de continuar"
        );
    }

    // ERRORES DE COMUNICACION CON MICROSERVICIOS

    @ExceptionHandler(FeignException.class)
    public ResponseEntity<Map<String, Object>> feign(
            FeignException ex
    ) {

        log.warn(
                "Error de comunicación Feign. Estado HTTP: {}",
                ex.status()
        );

        return switch (ex.status()) {

            case 400 -> response(
                    HttpStatus.BAD_REQUEST,
                    "Los datos fueron rechazados por el servicio relacionado"
            );

            case 401 -> response(
                    HttpStatus.UNAUTHORIZED,
                    "No se pudo autenticar la solicitud"
            );

            case 403 -> response(
                    HttpStatus.FORBIDDEN,
                    "El servicio relacionado rechazó el acceso"
            );

            case 404 -> response(
                    HttpStatus.NOT_FOUND,
                    "El recurso solicitado no existe o no está disponible"
            );

            case 409 -> response(
                    HttpStatus.CONFLICT,
                    "La operación genera un conflicto en el servicio relacionado"
            );

            case 422 -> response(
                    HttpStatus.UNPROCESSABLE_ENTITY,
                    "El servicio relacionado no pudo procesar la operación"
            );

            case 504 -> response(
                    HttpStatus.GATEWAY_TIMEOUT,
                    "No se recibió una respuesta a tiempo. "
                            + "Consulta el estado de la operación"
            );

            case 503, -1 -> response(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Servicio temporalmente no disponible. "
                            + "Consulta el estado de la operación"
            );

            default -> response(
                    HttpStatus.BAD_GATEWAY,
                    "No se pudo confirmar la respuesta del servicio relacionado"
            );
        };
    }

    // CIRCUIT BREAKER ABIERTO

    @ExceptionHandler(CallNotPermittedException.class)
    public ResponseEntity<Map<String, Object>> circuitBreaker(
            CallNotPermittedException ex
    ) {

        log.warn(
                "Circuit Breaker abierto en ms-ventas"
        );

        return response(
                HttpStatus.SERVICE_UNAVAILABLE,
                "Servicio temporalmente no disponible. "
                        + "Consulta el estado de la operación antes de reintentar"
        );
    }

    // TIEMPO DE ESPERA AGOTADO

    @ExceptionHandler(TimeoutException.class)
    public ResponseEntity<Map<String, Object>> timeout(
            TimeoutException ex
    ) {

        return response(
                HttpStatus.GATEWAY_TIMEOUT,
                "Tiempo de espera agotado. "
                        + "No se pudo confirmar el resultado de la operación"
        );
    }

    // ERROR GENERAL

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> generic(
            Exception ex
    ) {

        log.error(
                "Error no controlado en ms-ventas",
                ex
        );

        return response(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "Error interno al procesar la operación"
        );
    }

    // CONSTRUIR RESPUESTA

    private ResponseEntity<Map<String, Object>> response(
            HttpStatusCode status,
            String mensaje
    ) {

        return response(
                status,
                mensaje,
                null
        );
    }

    private ResponseEntity<Map<String, Object>> response(
            HttpStatusCode status,
            String mensaje,
            Map<String, String> errores
    ) {

        Map<String, Object> body =
                new LinkedHashMap<>();

        HttpStatus httpStatus =
                HttpStatus.resolve(status.value());

        body.put(
                "timestamp",
                OffsetDateTime.now(ZONA_PERU).toString()
        );

        body.put(
                "status",
                status.value()
        );

        body.put(
                "error",
                httpStatus != null
                        ? httpStatus.getReasonPhrase()
                        : "HTTP " + status.value()
        );

        body.put(
                "message",
                mensaje == null || mensaje.isBlank()
                        ? "No se pudo procesar la solicitud"
                        : mensaje
        );

        if (errores != null && !errores.isEmpty()) {

            body.put("errors", errores);
        }

        return ResponseEntity
                .status(status)
                .body(body);
    }
}