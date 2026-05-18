package com.booknest.auth.config;

import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

import javax.crypto.SecretKey;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

@Component
public class JwtUtil {

	@Value("${jwt.secret}")
	private String secret;

	@Value("${jwt.expiration:86400000}")
	private long expiration; // 24 hours

	@Value("${jwt.refresh-expiration:604800000}")
	private long refreshExpiration; // 7 days

	private SecretKey getSigningKey() {
		return Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
	}

	public String generateToken(String email, String role, int userId) {
		Map<String, Object> claims = new HashMap<>();
		claims.put("role", role);
		claims.put("email", email);
		claims.put("userId", userId);
		return createToken(claims, email, expiration);
	}

	public String generateRefreshToken(String email) {
		Map<String, Object> claims = new HashMap<>();
		claims.put("type", "refresh");
		return createToken(claims, email, refreshExpiration);
	}

	private String createToken(Map<String, Object> claims, String subject, long validity) {
		return Jwts.builder().claims().add(claims).and().subject(subject).issuedAt(new Date())
				.expiration(new Date(System.currentTimeMillis() + validity)).signWith(getSigningKey()).compact();
	}

	public boolean validateToken(String token) {
		try {
			Jwts.parser().verifyWith(getSigningKey()).build().parseSignedClaims(token);
			return true;
		} catch (JwtException | IllegalArgumentException e) {
			return false;
		}
	}

	public String extractEmail(String token) {
		return extractClaim(token, Claims::getSubject);
	}

	public String extractRole(String token) {
		return extractAllClaims(token).get("role", String.class);
	}

	public <T> T extractClaim(String token, Function<Claims, T> claimsResolver) {
		return claimsResolver.apply(extractAllClaims(token));
	}

	private Claims extractAllClaims(String token) {
		return Jwts.parser().verifyWith(getSigningKey()).build().parseSignedClaims(token).getPayload();
	}

	public boolean isTokenExpired(String token) {
		return extractClaim(token, Claims::getExpiration).before(new Date());
	}
}
