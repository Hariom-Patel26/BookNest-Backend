package com.booknest.cart.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.LocalDateTime;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(CartException.CartNotFoundException.class)
    public ResponseEntity<Map<String,Object>> handleNotFound(CartException.CartNotFoundException ex) {
        return error(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler(CartException.ItemNotFoundException.class)
    public ResponseEntity<Map<String,Object>> handleItemNotFound(CartException.ItemNotFoundException ex) {
        return error(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler(CartException.InvalidQuantityException.class)
    public ResponseEntity<Map<String,Object>> handleInvalidQty(CartException.InvalidQuantityException ex) {
        return error(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    private static final String MESSAGE_KEY = "message";

    @ExceptionHandler(feign.FeignException.class)
    public ResponseEntity<Map<String,Object>> handleFeignException(feign.FeignException ex) {
        return error(extractStatus(ex), extractMessage(ex));
    }

    private HttpStatus extractStatus(feign.FeignException ex) {
        if (ex.status() > 0) {
            try {
                return HttpStatus.valueOf(ex.status());
            } catch (Exception e) { /* stay with 500 */ }
        }
        return HttpStatus.INTERNAL_SERVER_ERROR;
    }

    private String extractMessage(feign.FeignException ex) {
        String body = ex.contentUTF8();
        if (body == null || body.isBlank()) {
            return ex.getMessage();
        }
        try {
            com.fasterxml.jackson.databind.ObjectMapper mapper = new com.fasterxml.jackson.databind.ObjectMapper();
            if (body.trim().startsWith("[")) {
                java.util.List<Map<String, Object>> list = mapper.readValue(body, new com.fasterxml.jackson.core.type.TypeReference<>() {});
                if (!list.isEmpty() && list.get(0).containsKey(MESSAGE_KEY)) {
                    return list.get(0).get(MESSAGE_KEY).toString();
                }
            } else {
                Map<String, Object> map = mapper.readValue(body, new com.fasterxml.jackson.core.type.TypeReference<>() {});
                if (map.containsKey(MESSAGE_KEY)) {
                    return map.get(MESSAGE_KEY).toString();
                } else if (map.containsKey("error")) {
                    return map.get("error").toString();
                }
            }
            return "Service communication failure";
        } catch (Exception e) {
            return body.length() < 100 ? body : ex.getMessage();
        }
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String,Object>> handleGeneral(Exception ex) {
        return error(HttpStatus.INTERNAL_SERVER_ERROR, ex.getMessage());
    }

    private ResponseEntity<Map<String,Object>> error(HttpStatus status, String message) {
        return ResponseEntity.status(status).body(Map.of(
            "timestamp", LocalDateTime.now().toString(),
            "status", status.value(),
            MESSAGE_KEY, message
        ));
    }
}
