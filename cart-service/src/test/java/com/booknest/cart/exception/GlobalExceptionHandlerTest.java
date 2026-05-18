package com.booknest.cart.exception;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import feign.FeignException;
import feign.Request;
import feign.RequestTemplate;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();
    private final ObjectMapper mapper = new ObjectMapper();

    // ─── Helper to build a FeignException with a given status and body ────────
    private FeignException feignException(int status, String body) {
        Request request = Request.create(
                Request.HttpMethod.GET, "/test", Collections.emptyMap(),
                null, StandardCharsets.UTF_8, new RequestTemplate());
        byte[] bodyBytes = body != null ? body.getBytes(StandardCharsets.UTF_8) : new byte[0];
        return FeignException.errorStatus("test", feign.Response.builder()
                .status(status)
                .reason("Test")
                .request(request)
                .headers(Collections.emptyMap())
                .body(bodyBytes)
                .build());
    }

    @Test
    void handleNotFound_returns404() {
        ResponseEntity<Map<String, Object>> response =
                handler.handleNotFound(new CartException.CartNotFoundException("Cart not found"));
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(response.getBody()).containsEntry("message", "Cart not found");
    }

    @Test
    void handleItemNotFound_returns404() {
        ResponseEntity<Map<String, Object>> response =
                handler.handleItemNotFound(new CartException.ItemNotFoundException("Item not found"));
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(response.getBody()).containsEntry("message", "Item not found");
    }

    @Test
    void handleInvalidQty_returns400() {
        ResponseEntity<Map<String, Object>> response =
                handler.handleInvalidQty(new CartException.InvalidQuantityException("Qty must be > 0"));
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).containsEntry("message", "Qty must be > 0");
    }

    @Test
    void handleGeneral_returns500() {
        ResponseEntity<Map<String, Object>> response =
                handler.handleGeneral(new RuntimeException("Unexpected"));
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(response.getBody()).containsEntry("message", "Unexpected");
    }

    // ─── FeignException handler — JSON object body with "message" key ─────────
    @Test
    void handleFeignException_jsonObjectWithMessage_extractsMessage() throws JsonProcessingException {
        String body = mapper.writeValueAsString(Map.of("message", "Book not found"));
        FeignException ex = feignException(404, body);

        ResponseEntity<Map<String, Object>> response = handler.handleFeignException(ex);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(response.getBody()).containsEntry("message", "Book not found");
    }

    // ─── FeignException handler — JSON object body with "error" key ───────────
    @Test
    void handleFeignException_jsonObjectWithError_extractsError() throws JsonProcessingException {
        String body = mapper.writeValueAsString(Map.of("error", "Internal problem"));
        FeignException ex = feignException(500, body);

        ResponseEntity<Map<String, Object>> response = handler.handleFeignException(ex);
        assertThat(response.getBody()).containsEntry("message", "Internal problem");
    }

    // ─── FeignException handler — JSON array body with "message" key ──────────
    @Test
    void handleFeignException_jsonArrayWithMessage_extractsFirstMessage() throws JsonProcessingException {
        String body = mapper.writeValueAsString(
                java.util.List.of(Map.of("message", "From array")));
        FeignException ex = feignException(400, body);

        ResponseEntity<Map<String, Object>> response = handler.handleFeignException(ex);
        assertThat(response.getBody()).containsEntry("message", "From array");
    }

    // ─── FeignException handler — non-JSON short body ─────────────────────────
    @Test
    void handleFeignException_nonJsonShortBody_usesBodyAsMessage() {
        FeignException ex = feignException(502, "Bad Gateway");

        ResponseEntity<Map<String, Object>> response = handler.handleFeignException(ex);
        assertThat(response.getBody()).containsEntry("message", "Bad Gateway");
    }

    // ─── FeignException handler — non-JSON long body → falls back to ex.getMessage()
    @Test
    void handleFeignException_nonJsonLongBody_usesExceptionMessage() {
        String longBody = "x".repeat(200);
        FeignException ex = feignException(500, longBody);

        ResponseEntity<Map<String, Object>> response = handler.handleFeignException(ex);
        // Falls back to ex.getMessage() because body > 100 chars
        assertThat(response.getBody().get("message").toString()).isNotBlank();
    }

    // ─── FeignException handler — empty body ──────────────────────────────────
    @Test
    void handleFeignException_emptyBody_usesExceptionMessage() {
        FeignException ex = feignException(503, "");

        ResponseEntity<Map<String, Object>> response = handler.handleFeignException(ex);
        assertThat(response.getBody().get("message").toString()).isNotBlank();
    }

    // ─── FeignException handler — status <= 0 stays with 500 ──────────────────
    @Test
    void handleFeignException_negativeStatus_defaultsTo500() {
        // A status of 0 or negative defaults the response to 500 Internal Server Error
        Request request = Request.create(
                Request.HttpMethod.GET, "/test", Collections.emptyMap(),
                null, StandardCharsets.UTF_8, new RequestTemplate());
        FeignException ex = new FeignException.InternalServerError(
                "test msg", request, null, Collections.emptyMap());

        ResponseEntity<Map<String, Object>> response = handler.handleFeignException(ex);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
    }

    // ─── FeignException handler — invalid status throws exception → defaults to 500
    @Test
    void handleFeignException_invalidStatus_defaultsTo500() {
        FeignException ex = feignException(999, "invalid status");
        ResponseEntity<Map<String, Object>> response = handler.handleFeignException(ex);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
    }

    // ─── FeignException handler — status zero → defaults to 500
    @Test
    void handleFeignException_zeroStatus_defaultsTo500() {
        FeignException ex = feignException(0, "zero status");
        ResponseEntity<Map<String, Object>> response = handler.handleFeignException(ex);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
    }

    // ─── FeignException handler — JSON array with empty list ──────────────────
    @Test
    void handleFeignException_emptyJsonArray_usesDefaultMessage() {
        FeignException ex = feignException(400, "[]");

        ResponseEntity<Map<String, Object>> response = handler.handleFeignException(ex);
        assertThat(response.getBody()).containsEntry("message", "Service communication failure");
    }

    // ─── FeignException handler — null body ───────────────────────────────────
    @Test
    void handleFeignException_nullBody_usesExceptionMessage() {
        FeignException mockEx = org.mockito.Mockito.mock(FeignException.class);
        org.mockito.Mockito.when(mockEx.status()).thenReturn(500);
        org.mockito.Mockito.when(mockEx.contentUTF8()).thenReturn(null);
        org.mockito.Mockito.when(mockEx.getMessage()).thenReturn("Mocked fallback");
        
        ResponseEntity<Map<String, Object>> response = handler.handleFeignException(mockEx);
        assertThat(response.getBody()).containsEntry("message", "Mocked fallback");
    }

    // ─── FeignException handler — JSON array without message key ──────────────
    @Test
    void handleFeignException_jsonArrayWithoutMessage_usesDefaultMessage() throws JsonProcessingException {
        String body = mapper.writeValueAsString(
                java.util.List.of(Map.of("random", "value")));
        FeignException ex = feignException(400, body);

        ResponseEntity<Map<String, Object>> response = handler.handleFeignException(ex);
        assertThat(response.getBody()).containsEntry("message", "Service communication failure");
    }

    // ─── FeignException handler — JSON object without message or error key ────
    @Test
    void handleFeignException_jsonObjectWithoutMessageOrError_usesDefaultMessage() throws JsonProcessingException {
        String body = mapper.writeValueAsString(Map.of("random", "value"));
        FeignException ex = feignException(400, body);

        ResponseEntity<Map<String, Object>> response = handler.handleFeignException(ex);
        assertThat(response.getBody()).containsEntry("message", "Service communication failure");
    }
}
