package com.adayita.producto.exception;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.context.support.DefaultMessageSourceResolvable;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.HttpMediaTypeNotSupportedException;

import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.Map;
import java.util.stream.Collectors;

@RestControllerAdvice
public class ApiExceptionHandler {

    private static final Logger log =
            LoggerFactory.getLogger(ApiExceptionHandler.class);

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> validation(
            MethodArgumentNotValidException ex
    ) {

        String message = ex.getBindingResult()
                .getFieldErrors()
                .stream()
                .map(DefaultMessageSourceResolvable::getDefaultMessage)
                .distinct()
                .collect(Collectors.joining(". "));

        return response(HttpStatus.BAD_REQUEST, message);
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, Object>> status(
            ResponseStatusException ex
    ) {

        return response(ex.getStatusCode(), ex.getReason());
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, Object>> integrity(
            DataIntegrityViolationException ex
    ) {

        log.warn("Conflicto de integridad al guardar producto", ex);

        return response(
                HttpStatus.CONFLICT,
                "No se pudo guardar el producto. Verifica que los datos no estén duplicados o incumplan alguna restricción."
        );
    }

    @ExceptionHandler({
            MissingServletRequestParameterException.class,
            HttpMessageNotReadableException.class,
            MethodArgumentTypeMismatchException.class
    })
    public ResponseEntity<Map<String, Object>> solicitudInvalida() {

        return response(
                HttpStatus.BAD_REQUEST,
                "Revisa los datos enviados en la solicitud."
        );
    }

    @ExceptionHandler({
            NoHandlerFoundException.class,
            NoResourceFoundException.class
    })
    public ResponseEntity<Map<String, Object>> noEncontrado() {

        return response(
                HttpStatus.NOT_FOUND,
                "Recurso no encontrado"
        );
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<Map<String, Object>> metodoNoPermitido(
            HttpRequestMethodNotSupportedException ex
    ) {

        return ResponseEntity
                .status(HttpStatus.METHOD_NOT_ALLOWED)
                .headers(ex.getHeaders())
                .body(body(
                        HttpStatus.METHOD_NOT_ALLOWED,
                        "Método HTTP no permitido"
                ));
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<Map<String, Object>> formatoNoPermitido() {

        return response(
                HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                "Formato de solicitud no soportado"
        );
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> generic(Exception ex) {

        log.error("Error inesperado al procesar el producto", ex);

        return response(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "Error interno al procesar el producto"
        );
    }

    private ResponseEntity<Map<String, Object>> response(
            HttpStatusCode status,
            String message
    ) {

        return ResponseEntity.status(status)
                .body(body(status, message));
    }

    private Map<String, Object> body(
            HttpStatusCode status,
            String message
    ) {

        return Map.of(
                "timestamp",
                OffsetDateTime.now(
                        ZoneId.of("America/Lima")
                ).toString(),

                "status",
                status.value(),

                "message",
                message == null || message.isBlank()
                        ? "Error al procesar la solicitud"
                        : message
        );
    }
}