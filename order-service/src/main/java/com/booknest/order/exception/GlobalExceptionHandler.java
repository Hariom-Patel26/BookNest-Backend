package com.booknest.order.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.LocalDateTime;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(OrderException.OrderNotFoundException.class)
    public ResponseEntity<Map<String,Object>> handleNotFound(OrderException.OrderNotFoundException ex) {
        return error(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler(OrderException.InvalidStatusException.class)
    public ResponseEntity<Map<String,Object>> handleInvalidStatus(OrderException.InvalidStatusException ex) {
        return error(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    @ExceptionHandler(OrderException.PaymentFailedException.class)
    public ResponseEntity<Map<String,Object>> handlePayment(OrderException.PaymentFailedException ex) {
        return error(HttpStatus.PAYMENT_REQUIRED, ex.getMessage());
    }

    @ExceptionHandler(OrderException.OrderCancellationException.class)
    public ResponseEntity<Map<String,Object>> handleCancellation(OrderException.OrderCancellationException ex) {
        return error(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    @ExceptionHandler(OrderException.PaymentVerificationException.class)
    public ResponseEntity<Map<String,Object>> handlePaymentVerification(OrderException.PaymentVerificationException ex) {
        return error(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String,Object>> handleGeneral(Exception ex) {
        return error(HttpStatus.INTERNAL_SERVER_ERROR, ex.getMessage());
    }

    private ResponseEntity<Map<String,Object>> error(HttpStatus status, String message) {
        return ResponseEntity.status(status).body(Map.of(
            "timestamp", LocalDateTime.now().toString(),
            "status", status.value(),
            "message", message
        ));
    }
}
