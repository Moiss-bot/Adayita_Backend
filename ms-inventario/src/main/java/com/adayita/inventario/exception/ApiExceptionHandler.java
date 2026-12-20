package com.adayita.inventario.exception;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

@RestControllerAdvice
public class ApiExceptionHandler {

    private static final Logger log =
            LoggerFactory.getLogger(ApiExceptionHandler.class);

    private static final ZoneId ZONA_PERU =
            ZoneId.of("America/Lima");

    // VALIDACIONES DE LOS REQUEST

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> handleValidation(
            MethodArgumentNotValidException ex
    ) {

        String mensaje = ex.getBindingResult()
                .getFieldErrors()
                .stream()
                .map(error -> error.getDefaultMessage())
                .distinct()
                .collect(Collectors.joining("; "));

        return respuesta(
                HttpStatus.BAD_REQUEST.value(),
                mensaje
        );
    }

    // REGLAS DE NEGOCIO

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, Object>> handleResponseStatus(
            ResponseStatusException ex
    ) {

        return respuesta(
                ex.getStatusCode().value(),
                ex.getReason() != null
                        ? ex.getReason()
                        : "No se pudo realizar la operación"
        );
    }

    // RESTRICCIONES DE BASE DE DATOS

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, Object>> handleIntegrity(
            DataIntegrityViolationException ex
    ) {

        log.warn("Conflicto de integridad en inventario", ex);

        return respuesta(
                HttpStatus.CONFLICT.value(),
                "La operación genera un conflicto con los datos registrados"
        );
    }

    // CONCURRENCIA

    @ExceptionHandler({
            OptimisticLockingFailureException.class,
            PessimisticLockingFailureException.class
    })
    public ResponseEntity<Map<String, Object>> handleConcurrency(
            Exception ex
    ) {

        log.warn("Conflicto concurrente en inventario", ex);

        return respuesta(
                HttpStatus.CONFLICT.value(),
                "El inventario está siendo actualizado. Intente nuevamente"
        );
    }

    // JSON INCORRECTO

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, Object>> handleInvalidJson(
            HttpMessageNotReadableException ex
    ) {

        return respuesta(
                HttpStatus.BAD_REQUEST.value(),
                "El cuerpo de la solicitud contiene datos inválidos"
        );
    }

    // PARÁMETROS INCORRECTOS

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<Map<String, Object>> handleTypeMismatch(
            MethodArgumentTypeMismatchException ex
    ) {

        return respuesta(
                HttpStatus.BAD_REQUEST.value(),
                "Valor inválido para el parámetro: " + ex.getName()
        );
    }

    // PARÁMETROS OBLIGATORIOS

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<Map<String, Object>> handleMissingParameter(
            MissingServletRequestParameterException ex
    ) {

        return respuesta(
                HttpStatus.BAD_REQUEST.value(),
                "Falta el parámetro: " + ex.getParameterName()
        );
    }

    // RUTA NO ENCONTRADA

    @ExceptionHandler({
            NoHandlerFoundException.class,
            NoResourceFoundException.class
    })
    public ResponseEntity<Map<String, Object>> handleNotFound(
            Exception ex
    ) {

        return respuesta(
                HttpStatus.NOT_FOUND.value(),
                "El recurso solicitado no existe"
        );
    }

    // MÉTODO HTTP NO PERMITIDO

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<Map<String, Object>> handleMethodNotAllowed(
            HttpRequestMethodNotSupportedException ex
    ) {

        return ResponseEntity
                .status(HttpStatus.METHOD_NOT_ALLOWED)
                .headers(ex.getHeaders())
                .body(crearCuerpo(
                        HttpStatus.METHOD_NOT_ALLOWED.value(),
                        "Método HTTP no permitido"
                ));
    }

    // FORMATO NO SOPORTADO

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<Map<String, Object>> handleMediaType(
            HttpMediaTypeNotSupportedException ex
    ) {

        return respuesta(
                HttpStatus.UNSUPPORTED_MEDIA_TYPE.value(),
                "Formato de contenido no soportado"
        );
    }

    // ERRORES NO CONTROLADOS

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> handleGeneral(
            Exception ex
    ) {

        log.error("Error inesperado en ms-inventario", ex);

        return respuesta(
                HttpStatus.INTERNAL_SERVER_ERROR.value(),
                "Ocurrió un error interno en el servidor"
        );
    }

    // CONSTRUIR RESPUESTA

    private ResponseEntity<Map<String, Object>> respuesta(
            int status,
            String mensaje
    ) {

        return ResponseEntity
                .status(status)
                .body(crearCuerpo(status, mensaje));
    }

    private Map<String, Object> crearCuerpo(
            int status,
            String mensaje
    ) {

        Map<String, Object> body = new LinkedHashMap<>();

        body.put("timestamp", OffsetDateTime.now(ZONA_PERU));
        body.put("status", status);
        body.put("message", mensaje);

        return body;
    }
}