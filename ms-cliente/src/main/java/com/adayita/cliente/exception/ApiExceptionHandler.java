package com.adayita.cliente.exception;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.support.DefaultMessageSourceResolvable;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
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
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@RestControllerAdvice
public class ApiExceptionHandler {

    private static final Logger log =
            LoggerFactory.getLogger(ApiExceptionHandler.class);

    private static final ZoneId ZONA_HORARIA =
            ZoneId.of("America/Lima");

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> validation(
            MethodArgumentNotValidException ex
    ) {

        String message = ex.getBindingResult()
                .getFieldErrors()
                .stream()
                .map(DefaultMessageSourceResolvable::getDefaultMessage)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.joining(". "));

        return response(
                HttpStatus.BAD_REQUEST,
                message.isBlank() ? "Datos inválidos" : message
        );
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, Object>> status(
            ResponseStatusException ex
    ) {

        return response(
                ex.getStatusCode(),
                ex.getReason()
        );
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, Object>> integrity(
            DataIntegrityViolationException ex
    ) {

        log.warn("Conflicto de integridad al procesar cliente");

        return response(
                HttpStatus.CONFLICT,
                "No se pudo completar la operación por un conflicto de datos"
        );
    }

    @ExceptionHandler({
            OptimisticLockingFailureException.class,
            PessimisticLockingFailureException.class
    })
    public ResponseEntity<Map<String, Object>> concurrency(
            Exception ex
    ) {

        return response(
                HttpStatus.CONFLICT,
                "El cliente está siendo modificado. Actualice los datos e intente nuevamente"
        );
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, Object>> invalidJson(
            HttpMessageNotReadableException ex
    ) {

        return response(
                HttpStatus.BAD_REQUEST,
                "El cuerpo de la solicitud contiene datos inválidos"
        );
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<Map<String, Object>> invalidParameter(
            MethodArgumentTypeMismatchException ex
    ) {

        return response(
                HttpStatus.BAD_REQUEST,
                "Valor inválido para el parámetro: " + ex.getName()
        );
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<Map<String, Object>> missingParameter(
            MissingServletRequestParameterException ex
    ) {

        return response(
                HttpStatus.BAD_REQUEST,
                "Falta el parámetro obligatorio: " + ex.getParameterName()
        );
    }

    @ExceptionHandler({
            NoHandlerFoundException.class,
            NoResourceFoundException.class
    })
    public ResponseEntity<Map<String, Object>> notFound(
            Exception ex
    ) {

        return response(
                HttpStatus.NOT_FOUND,
                "El recurso solicitado no existe"
        );
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<Map<String, Object>> methodNotAllowed(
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
    public ResponseEntity<Map<String, Object>> unsupportedMediaType(
            HttpMediaTypeNotSupportedException ex
    ) {

        return ResponseEntity
                .status(HttpStatus.UNSUPPORTED_MEDIA_TYPE)
                .headers(ex.getHeaders())
                .body(body(
                        HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                        "Formato de contenido no soportado"
                ));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> generic(
            Exception ex
    ) {

        log.error("Error interno al procesar el cliente", ex);

        return response(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "Error interno al procesar el cliente"
        );
    }

    private ResponseEntity<Map<String, Object>> response(
            HttpStatusCode status,
            String message
    ) {

        return ResponseEntity
                .status(status)
                .body(body(status, message));
    }

    private Map<String, Object> body(
            HttpStatusCode status,
            String message
    ) {

        HttpStatus httpStatus = HttpStatus.resolve(status.value());

        String mensaje = message == null || message.isBlank()
                ? httpStatus != null
                  ? httpStatus.getReasonPhrase()
                  : "Error en la solicitud"
                : message;

        return Map.of(
                "timestamp",
                OffsetDateTime.now(ZONA_HORARIA).toString(),
                "status",
                status.value(),
                "message",
                mensaje
        );
    }
}