package com.booknest.wallet.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.LocalDateTime;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(WalletException.WalletNotFoundException.class)
    public ResponseEntity<Map<String,Object>> handleNotFound(WalletException.WalletNotFoundException ex) {
        return error(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler(WalletException.InsufficientBalanceException.class)
    public ResponseEntity<Map<String,Object>> handleInsufficient(WalletException.InsufficientBalanceException ex) {
        return error(HttpStatus.PAYMENT_REQUIRED, ex.getMessage());
    }

    @ExceptionHandler(WalletException.WalletAlreadyExistsException.class)
    public ResponseEntity<Map<String,Object>> handleDuplicate(WalletException.WalletAlreadyExistsException ex) {
        return error(HttpStatus.CONFLICT, ex.getMessage());
    }

    @ExceptionHandler(WalletException.InvalidAmountException.class)
    public ResponseEntity<Map<String,Object>> handleInvalidAmount(WalletException.InvalidAmountException ex) {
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
