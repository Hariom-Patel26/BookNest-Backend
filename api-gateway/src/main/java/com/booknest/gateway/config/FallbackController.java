package com.booknest.gateway.config;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/fallback")
public class FallbackController {

    @RequestMapping("/auth")
    public ResponseEntity<Map<String, String>> authFallback() {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
            .body(Map.of("message", "Auth Service is currently unavailable. Please try again later."));
    }

    @RequestMapping("/book")
    public ResponseEntity<Map<String, String>> bookFallback() {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
            .body(Map.of("message", "Book Service is currently unavailable. Please try again later."));
    }

    @RequestMapping("/cart")
    public ResponseEntity<Map<String, String>> cartFallback() {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
            .body(Map.of("message", "Cart Service is currently unavailable. Please try again later."));
    }

    @RequestMapping("/order")
    public ResponseEntity<Map<String, String>> orderFallback() {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
            .body(Map.of("message", "Order Service is currently unavailable. Please try again later."));
    }

    @RequestMapping("/wallet")
    public ResponseEntity<Map<String, String>> walletFallback() {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
            .body(Map.of("message", "Wallet Service is currently unavailable. Please try again later."));
    }

    @RequestMapping("/review")
    public ResponseEntity<Map<String, String>> reviewFallback() {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
            .body(Map.of("message", "Review Service is currently unavailable. Please try again later."));
    }
}
