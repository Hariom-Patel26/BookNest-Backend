package com.booknest.wallet.exception;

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
                handler.handleNotFound(new WalletException.WalletNotFoundException("Wallet not found"));
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(response.getBody()).containsEntry("message", "Wallet not found");
    }

    @Test
    void handleInsufficient_returns402() {
        ResponseEntity<Map<String, Object>> response =
                handler.handleInsufficient(new WalletException.InsufficientBalanceException("Low balance"));
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.PAYMENT_REQUIRED);
        assertThat(response.getBody()).containsEntry("message", "Low balance");
    }

    @Test
    void handleDuplicate_returns409() {
        ResponseEntity<Map<String, Object>> response =
                handler.handleDuplicate(new WalletException.WalletAlreadyExistsException("Already exists"));
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getBody()).containsEntry("message", "Already exists");
    }

    @Test
    void handleInvalidAmount_returns400() {
        ResponseEntity<Map<String, Object>> response =
                handler.handleInvalidAmount(new WalletException.InvalidAmountException("Negative amount"));
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).containsEntry("message", "Negative amount");
    }

    @Test
    void handleGeneral_returns500() {
        ResponseEntity<Map<String, Object>> response =
                handler.handleGeneral(new RuntimeException("Unexpected"));
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(response.getBody()).containsEntry("message", "Unexpected");
    }
}
