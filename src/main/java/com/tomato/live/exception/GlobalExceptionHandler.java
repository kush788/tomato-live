
package com.tomato.live.exception;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(IdempotencyConflictException.class)
    public ResponseEntity<Map<String, String>> handleIdempotencyConflict(
            IdempotencyConflictException exception) {

        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(Map.of(
                        "error", "IDEMPOTENCY_CONFLICT",
                        "message", exception.getMessage()
                ));
    }

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<Map<String, String>> handleIllegalState(
            IllegalStateException exception) {

        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(Map.of(
                        "error", "BUSINESS_RULE_VIOLATION",
                        "message", exception.getMessage()
                ));
    }

    @ExceptionHandler(OrderStatusConflictException.class)
    public ResponseEntity<Map<String, String>> handleOrderStatusConflict(
            OrderStatusConflictException exception) {

        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(Map.of(
                        "error", "ORDER_STATUS_CONFLICT",
                        "message", exception.getMessage()
                ));
    }
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> handleIllegalArgument(
            IllegalArgumentException exception) {

        if ("Order not found".equals(exception.getMessage())) {
            return ResponseEntity
                    .status(HttpStatus.NOT_FOUND)
                    .body(Map.of(
                            "error", "ORDER_NOT_FOUND",
                            "message", exception.getMessage()
                    ));
        }

        return ResponseEntity
                .badRequest()
                .body(Map.of(
                        "error", "INVALID_REQUEST",
                        "message", exception.getMessage()
                ));
    }
}
