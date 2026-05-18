package com.booknest.auth.exception;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void handleNotFound_returns404() {
        ResponseEntity<Map<String, Object>> response = handler.handleNotFound(new UserNotFoundException("User not found"));
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(response.getBody()).containsEntry("message", "User not found");
    }

    @Test
    void handleDuplicate_returns409() {
        ResponseEntity<Map<String, Object>> response = handler.handleDuplicate(new EmailAlreadyExistsException("Email exists"));
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getBody()).containsEntry("message", "Email exists");
    }

    @Test
    void handleInvalidCreds_returns401() {
        ResponseEntity<Map<String, Object>> response = handler.handleInvalidCreds(new InvalidCredentialsException("Invalid creds"));
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void handleInvalidToken_returns401() {
        ResponseEntity<Map<String, Object>> response = handler.handleInvalidToken(new InvalidTokenException("Invalid token"));
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void handleSuspended_returns403() {
        ResponseEntity<Map<String, Object>> response = handler.handleSuspended(new AccountSuspendedException("Suspended"));
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void handleGeneral_returns500() {
        ResponseEntity<Map<String, Object>> response = handler.handleGeneral(new RuntimeException("Something failed"));
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(response.getBody().get("message").toString()).contains("Something failed");
    }
}
