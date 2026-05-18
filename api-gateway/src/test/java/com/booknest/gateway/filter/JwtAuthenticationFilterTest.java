package com.booknest.gateway.filter;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.cloud.gateway.filter.GatewayFilter;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class JwtAuthenticationFilterTest {

    private JwtAuthenticationFilter filter;
    private GatewayFilterChain chain;
    private final String secret = "booknest-super-secret-key-for-jwt-token-generation-2024";

    @BeforeEach
    void setUp() throws Exception {
        filter = new JwtAuthenticationFilter();
        // inject secret
        java.lang.reflect.Field secretField = JwtAuthenticationFilter.class.getDeclaredField("jwtSecret");
        secretField.setAccessible(true);
        secretField.set(filter, secret);

        chain = mock(GatewayFilterChain.class);
        when(chain.filter(any(ServerWebExchange.class))).thenReturn(Mono.empty());
    }

    private String generateToken(int userId, String role, String email) {
        SecretKey key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        return Jwts.builder()
                .subject(String.valueOf(userId))
                .claim("userId", userId)
                .claim("role", role)
                .claim("email", email)
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + 100000))
                .signWith(key)
                .compact();
    }

    @Test
    void testOpenEndpoint_allow() {
        MockServerHttpRequest request = MockServerHttpRequest.post("/api/v1/auth/login").build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);
        GatewayFilter gatewayFilter = filter.apply(new JwtAuthenticationFilter.Config());
        gatewayFilter.filter(exchange, chain);
        assertThat(exchange.getResponse().getStatusCode()).isNull();
    }

    @Test
    void testOpenEndpoint_getBooks_allow() {
        MockServerHttpRequest request = MockServerHttpRequest.get("/api/v1/books/search").build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);
        GatewayFilter gatewayFilter = filter.apply(new JwtAuthenticationFilter.Config());
        gatewayFilter.filter(exchange, chain);
        assertThat(exchange.getResponse().getStatusCode()).isNull();
    }

    @Test
    void testMissingAuthHeader() {
        MockServerHttpRequest request = MockServerHttpRequest.post("/api/v1/orders").build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);
        GatewayFilter gatewayFilter = filter.apply(new JwtAuthenticationFilter.Config());
        gatewayFilter.filter(exchange, chain);
        assertThat(exchange.getResponse().getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void testInvalidAuthHeaderFormat() {
        MockServerHttpRequest request = MockServerHttpRequest.post("/api/v1/orders")
                .header(HttpHeaders.AUTHORIZATION, "Basic token")
                .build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);
        GatewayFilter gatewayFilter = filter.apply(new JwtAuthenticationFilter.Config());
        gatewayFilter.filter(exchange, chain);
        assertThat(exchange.getResponse().getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void testValidToken() {
        String token = generateToken(1, "USER", "test@test.com");
        MockServerHttpRequest request = MockServerHttpRequest.post("/api/v1/orders")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);
        GatewayFilter gatewayFilter = filter.apply(new JwtAuthenticationFilter.Config());
        gatewayFilter.filter(exchange, chain);
        // If successful, status code is null (not set in response yet)
        assertThat(exchange.getResponse().getStatusCode()).isNull();
    }

    @Test
    void testInvalidToken() {
        MockServerHttpRequest request = MockServerHttpRequest.post("/api/v1/orders")
                .header(HttpHeaders.AUTHORIZATION, "Bearer invalid_token")
                .build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);
        GatewayFilter gatewayFilter = filter.apply(new JwtAuthenticationFilter.Config());
        gatewayFilter.filter(exchange, chain);
        assertThat(exchange.getResponse().getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }
}
