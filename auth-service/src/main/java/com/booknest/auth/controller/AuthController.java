package com.booknest.auth.controller;

import com.booknest.auth.dto.request.ChangePasswordRequest;
import com.booknest.auth.dto.request.ForgotPasswordRequest;
import com.booknest.auth.dto.request.LoginRequest;
import com.booknest.auth.dto.request.RefreshTokenRequest;
import com.booknest.auth.dto.request.RegisterRequest;
import com.booknest.auth.dto.request.ResetPasswordRequest;
import com.booknest.auth.dto.request.UpdateProfileRequest;
import com.booknest.auth.dto.response.AuthResponse;
import com.booknest.auth.dto.response.UserResponse;
import com.booknest.auth.entity.User;
import com.booknest.auth.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    public static final String MESSAGE = "message";

    private final AuthService authService;

    // ─── Registration & Login ────────────────────────────────────────────────

    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.register(request));
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.login(request.getEmail(), request.getPassword()));
    }

    @PostMapping("/logout")
    public ResponseEntity<Map<String, String>> logout(@RequestHeader("Authorization") String authHeader) {
        String token = authHeader.replace("Bearer ", "");
        authService.logout(token);
        return ResponseEntity.ok(Map.of(MESSAGE, "Logged out successfully"));
    }

    @PostMapping("/refresh")
    public ResponseEntity<AuthResponse> refresh(@Valid @RequestBody RefreshTokenRequest request) {
        return ResponseEntity.ok(authService.refreshToken(request.getRefreshToken()));
    }

    @PostMapping("/forgot-password")
    public ResponseEntity<Map<String, String>> forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
        // The service is intentionally silent for unknown emails (no exception),
        // so this controller always returns the same generic message — preventing
        // attackers from enumerating registered emails.
        authService.forgotPassword(request.getEmail());
        return ResponseEntity.ok(Map.of(
                MESSAGE, "OTP has been sent to registered email. It is valid for 10 minutes."
        ));
    }

    @PostMapping("/reset-password")
    public ResponseEntity<AuthResponse> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        // Returns a fresh AuthResponse so the SPA can sign the user in
        // immediately, no second round-trip to /login required.
        AuthResponse auth = authService.resetPassword(
                request.getEmail(), request.getOtp(), request.getNewPassword());
        return ResponseEntity.ok(auth);
    }

    // ─── Token Validation (called by gateway / other services) ──────────────

    @GetMapping("/validate")
    public ResponseEntity<Map<String, Boolean>> validate(@RequestParam String token) {
        return ResponseEntity.ok(Map.of("valid", authService.validateToken(token)));
    }

    // ─── Profile ─────────────────────────────────────────────────────────────

    @GetMapping("/profile/{userId}")
    public ResponseEntity<UserResponse> getProfile(@PathVariable int userId) {
        return ResponseEntity.ok(UserResponse.from(authService.getUserById(userId)));
    }

    @PutMapping("/profile/{userId}")
    public ResponseEntity<UserResponse> updateProfile(
            @PathVariable int userId,
            @RequestBody UpdateProfileRequest request) {
        return ResponseEntity.ok(UserResponse.from(authService.updateProfile(userId, request)));
    }

    @PutMapping("/change-password/{userId}")
    public ResponseEntity<Map<String, String>> changePassword(
            @PathVariable int userId,
            @Valid @RequestBody ChangePasswordRequest request) {
        authService.changePassword(userId, request);
        return ResponseEntity.ok(Map.of(MESSAGE, "Password updated successfully"));
    }

    @DeleteMapping("/account/{userId}")
    public ResponseEntity<Map<String, String>> deleteAccount(@PathVariable int userId) {
        authService.deleteAccount(userId);
        return ResponseEntity.ok(Map.of(MESSAGE, "Account deleted successfully"));
    }

    // ─── Admin Operations ────────────────────────────────────────────────────

    @GetMapping("/users")
    public ResponseEntity<List<UserResponse>> getAllUsers() {
        List<UserResponse> users = authService.getAllUsers()
                .stream().map(UserResponse::from).toList();
        return ResponseEntity.ok(users);
    }

    @GetMapping("/users/{userId}")
    public ResponseEntity<UserResponse> getUserById(@PathVariable int userId) {
        return ResponseEntity.ok(UserResponse.from(authService.getUserById(userId)));
    }

    @PutMapping("/users/{userId}/suspend")
    public ResponseEntity<Map<String, String>> suspendUser(@PathVariable int userId) {
        authService.suspendUser(userId);
        return ResponseEntity.ok(Map.of(MESSAGE, "User suspended"));
    }

    @PutMapping("/users/{userId}/activate")
    public ResponseEntity<Map<String, String>> activateUser(@PathVariable int userId) {
        authService.activateUser(userId);
        return ResponseEntity.ok(Map.of(MESSAGE, "User activated"));
    }

    @DeleteMapping("/users/{userId}")
    public ResponseEntity<Map<String, String>> deleteUser(@PathVariable int userId) {
        authService.deleteAccount(userId);
        return ResponseEntity.ok(Map.of(MESSAGE, "User deleted"));
    }

    // ─── OAuth Callback (GitHub) ──────────────────────────────────────────────

    @PostMapping("/oauth/register")
    public ResponseEntity<AuthResponse> oauthRegister(@RequestBody Map<String, String> payload) {
        String email = payload.get("email");
        String name = payload.get("name");
        String prov = payload.get("provider");
        User user = authService.registerOAuthUser(email, name, prov);
        AuthResponse response = AuthResponse.builder()
                .tokenType("Bearer")
                .user(UserResponse.from(user))
                .build();
        return ResponseEntity.ok(response);
    }
}