package com.interviewprep.exception;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.*;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import java.time.Instant;
import java.util.Map;
import java.util.TreeMap;

@RestControllerAdvice
public class GlobalExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);
    private ResponseEntity<?> error(HttpStatus status, String message, Map<String, String> fields) {
        return ResponseEntity.status(status).body(Map.of("status", status.value(), "message", message,
            "errors", fields, "timestamp", Instant.now()));
    }
    @ExceptionHandler(ApiException.class)
    ResponseEntity<?> application(ApiException ex) { return error(ex.getStatus(), ex.getMessage(), Map.of()); }
    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<?> validation(MethodArgumentNotValidException ex) {
        Map<String, String> fields = new TreeMap<>();
        ex.getBindingResult().getFieldErrors().forEach(e -> fields.putIfAbsent(e.getField(), e.getDefaultMessage()));
        return error(HttpStatus.BAD_REQUEST, "Please check the highlighted fields.", fields);
    }
    @ExceptionHandler(HttpMessageNotReadableException.class)
    ResponseEntity<?> invalidJson() { return error(HttpStatus.BAD_REQUEST, "Invalid JSON or unsupported field.", Map.of()); }
    @ExceptionHandler(AuthenticationException.class)
    ResponseEntity<?> authentication() { return error(HttpStatus.UNAUTHORIZED, "Invalid email or password.", Map.of()); }
    @ExceptionHandler(DataIntegrityViolationException.class)
    ResponseEntity<?> duplicate() { return error(HttpStatus.CONFLICT, "An account with this email already exists.", Map.of()); }
    @ExceptionHandler(DataAccessException.class)
    ResponseEntity<?> database() { return error(HttpStatus.SERVICE_UNAVAILABLE, "Database temporarily unavailable. Please try again.", Map.of()); }
    @ExceptionHandler(org.springframework.web.multipart.MaxUploadSizeExceededException.class)
    ResponseEntity<?> oversized() { return error(HttpStatus.PAYLOAD_TOO_LARGE,"Resume must be a PDF smaller than 5 MB.",Map.of()); }
    @ExceptionHandler({org.springframework.web.bind.MissingServletRequestParameterException.class,
        org.springframework.web.multipart.support.MissingServletRequestPartException.class,
        org.springframework.web.method.annotation.MethodArgumentTypeMismatchException.class})
    ResponseEntity<?> invalidRequest() { return error(HttpStatus.BAD_REQUEST,"A required field is missing or invalid.",Map.of()); }
    @ExceptionHandler(org.springframework.web.servlet.resource.NoResourceFoundException.class)
    ResponseEntity<?> notFound() { return error(HttpStatus.NOT_FOUND,"Page or endpoint not found.",Map.of()); }
    @ExceptionHandler(org.springframework.web.HttpRequestMethodNotSupportedException.class)
    ResponseEntity<?> methodNotAllowed() { return error(HttpStatus.METHOD_NOT_ALLOWED,"HTTP method not supported for this endpoint.",Map.of()); }
    @ExceptionHandler(Exception.class)
    ResponseEntity<?> unexpected(Exception ex) {
        log.error("Unhandled API error of type {}", ex.getClass().getSimpleName());
        return error(HttpStatus.INTERNAL_SERVER_ERROR, "Something went wrong. Please try again.", Map.of());
    }
}
