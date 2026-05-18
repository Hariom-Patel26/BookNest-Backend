package com.booknest.order.exception;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void handleNotFound_returns404() {
        ResponseEntity<Map<String, Object>> response =
                handler.handleNotFound(new OrderException.OrderNotFoundException("Order not found: 1"));
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(response.getBody()).containsEntry("message", "Order not found: 1");
    }

    @Test
    void handleInvalidStatus_returns400() {
        ResponseEntity<Map<String, Object>> response =
                handler.handleInvalidStatus(new OrderException.InvalidStatusException("Invalid status: OOPS"));
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).containsEntry("message", "Invalid status: OOPS");
    }

    @Test
    void handlePayment_returns402() {
        ResponseEntity<Map<String, Object>> response =
                handler.handlePayment(new OrderException.PaymentFailedException("Insufficient funds"));
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.PAYMENT_REQUIRED);
        assertThat(response.getBody()).containsEntry("message", "Insufficient funds");
    }

    @Test
    void handleCancellation_returns400() {
        ResponseEntity<Map<String, Object>> response =
                handler.handleCancellation(new OrderException.OrderCancellationException("Already cancelled"));
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).containsEntry("message", "Already cancelled");
    }

    @Test
    void handlePaymentVerification_returns400() {
        ResponseEntity<Map<String, Object>> response =
                handler.handlePaymentVerification(
                        new OrderException.PaymentVerificationException("Sig mismatch"));
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).containsEntry("message", "Sig mismatch");
    }

    @Test
    void handleGeneral_returns500() {
        ResponseEntity<Map<String, Object>> response =
                handler.handleGeneral(new RuntimeException("Boom"));
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(response.getBody()).containsEntry("message", "Boom");
    }
}
