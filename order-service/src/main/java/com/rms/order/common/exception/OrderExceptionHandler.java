package com.rms.order.common.exception;

import com.rms.order.integration.exception.LookupNotFoundException;
import com.rms.order.integration.exception.LookupRejectedException;
import com.rms.order.integration.exception.LookupUnavailableException;
import com.rms.order.integration.exception.RestaurantLookupRejectedException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.ObjectError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class OrderExceptionHandler {
    public record ErrorResponse(
            int status,
            String error,
            String message,
            LocalDateTime timestamp,
            Map<String, String> details
    ) {
    }

    @ExceptionHandler({
            OrderNotFoundException.class,
            OrderItemNotFoundException.class,
            BillNotFoundException.class,
            LookupNotFoundException.class
    })
    public ResponseEntity<ErrorResponse> notFound(RuntimeException exception) {
        return response(HttpStatus.NOT_FOUND, exception.getMessage(), null);
    }

    @ExceptionHandler(OrderConflictException.class)
    public ResponseEntity<ErrorResponse> conflict(OrderConflictException exception) {
        return response(HttpStatus.CONFLICT, exception.getMessage(), null);
    }

    @ExceptionHandler(LookupUnavailableException.class)
    public ResponseEntity<ErrorResponse> unavailable(LookupUnavailableException exception) {
        return response(HttpStatus.SERVICE_UNAVAILABLE, exception.getMessage(), null);
    }

    @ExceptionHandler(RestaurantLookupRejectedException.class)
    public ResponseEntity<ErrorResponse> rejected(RestaurantLookupRejectedException exception) {
        return response(HttpStatus.SERVICE_UNAVAILABLE, exception.getMessage(), null);
    }

    @ExceptionHandler(LookupRejectedException.class)
    public ResponseEntity<ErrorResponse> lookupRejected(LookupRejectedException exception) {
        return response(HttpStatus.BAD_GATEWAY, exception.getMessage(), null);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> validation(MethodArgumentNotValidException exception) {
        Map<String, String> details = new LinkedHashMap<>();
        exception.getBindingResult().getFieldErrors().forEach(error ->
                details.put(error.getField(), error.getDefaultMessage())
        );
        for (ObjectError error : exception.getBindingResult().getGlobalErrors()) {
            details.put(error.getObjectName(), error.getDefaultMessage());
        }
        return response(HttpStatus.BAD_REQUEST, "Validation failed", details);
    }

    private ResponseEntity<ErrorResponse> response(
            HttpStatus status,
            String message,
            Map<String, String> details
    ) {
        return ResponseEntity.status(status).body(new ErrorResponse(
                status.value(),
                status.getReasonPhrase(),
                message,
                LocalDateTime.now(),
                details
        ));
    }
}
