
package com.stitchflow.backend.exception;

import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log =
        LoggerFactory.getLogger(GlobalExceptionHandler.class);

    public record ApiError(
        Instant timestamp,
        int status,
        String error,
        String message,
        String path,
        Map<String, String> fieldErrors
    ) {}

    private ResponseEntity<ApiError> response(
            int status,
            String message,
            HttpServletRequest request,
            Map<String, String> fieldErrors) {

        HttpStatus httpStatus = HttpStatus.resolve(status);

        String error = httpStatus == null
            ? "HTTP " + status
            : httpStatus.getReasonPhrase();

        ApiError body = new ApiError(
            Instant.now(),
            status,
            error,
            message,
            request.getRequestURI(),
            fieldErrors
        );

        return ResponseEntity.status(status).body(body);
    }

    private ResponseEntity<ApiError> response(
            HttpStatus status,
            String message,
            HttpServletRequest request) {

        return response(
            status.value(),
            message,
            request,
            Map.of()
        );
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> validationError(
            MethodArgumentNotValidException ex,
            HttpServletRequest request) {

        Map<String, String> fields = new LinkedHashMap<>();

        ex.getBindingResult().getFieldErrors().forEach(field -> {
            fields.putIfAbsent(
                field.getField(),
                field.getDefaultMessage() == null
                    ? "Invalid value"
                    : field.getDefaultMessage()
            );
        });

        String message = fields.isEmpty()
            ? "Request validation failed"
            : fields.values().iterator().next();

        return response(
            HttpStatus.BAD_REQUEST.value(),
            message,
            request,
            fields
        );
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ApiError> statusError(
            ResponseStatusException ex,
            HttpServletRequest request) {

        int status = ex.getStatusCode().value();

        String message = ex.getReason();

        if (message == null || message.isBlank()) {
            HttpStatus httpStatus = HttpStatus.resolve(status);
            message = httpStatus == null
                ? "Request could not be processed"
                : httpStatus.getReasonPhrase();
        }

        return response(status, message, request, Map.of());
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiError> invalidJson(
            HttpMessageNotReadableException ex,
            HttpServletRequest request) {

        return response(
            HttpStatus.BAD_REQUEST,
            "Invalid request body or field value",
            request
        );
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ApiError> oversizedUpload(
            MaxUploadSizeExceededException ex,
            HttpServletRequest request) {

        return response(
            HttpStatus.PAYLOAD_TOO_LARGE,
            "Uploaded files exceed the allowed size",
            request
        );
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiError> databaseConflict(
            DataIntegrityViolationException ex,
            HttpServletRequest request) {

        log.warn("Database constraint violation at {}",
            request.getRequestURI());

        return response(
            HttpStatus.CONFLICT,
            "The request conflicts with an existing record",
            request
        );
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ApiError> authenticationError(
            AuthenticationException ex,
            HttpServletRequest request) {

        return response(
            HttpStatus.UNAUTHORIZED,
            "Authentication is required",
            request
        );
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiError> forbiddenError(
            AccessDeniedException ex,
            HttpServletRequest request) {

        return response(
            HttpStatus.FORBIDDEN,
            "You do not have permission for this action",
            request
        );
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiError> unexpectedError(
            Exception ex,
            HttpServletRequest request) {

        if (ex instanceof ErrorResponse webError) {
            int status = webError.getStatusCode().value();

            if (status < 500) {
                HttpStatus httpStatus = HttpStatus.resolve(status);

                String message = httpStatus == null
                    ? "Request could not be processed"
                    : httpStatus.getReasonPhrase();

                return response(
                    status,
                    message,
                    request,
                    Map.of()
                );
            }
        }

        log.error(
            "Unexpected API error at {}",
            request.getRequestURI(),
            ex
        );

        return response(
            HttpStatus.INTERNAL_SERVER_ERROR,
            "An unexpected error occurred. Please try again.",
            request
        );
    }
}
