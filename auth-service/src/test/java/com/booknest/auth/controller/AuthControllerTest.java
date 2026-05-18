package com.booknest.auth.controller;

import com.booknest.auth.dto.request.*;
import com.booknest.auth.dto.response.AuthResponse;
import com.booknest.auth.dto.response.UserResponse;
import com.booknest.auth.entity.User;
import com.booknest.auth.service.AuthService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(AuthController.class)
@AutoConfigureMockMvc(addFilters = false)
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private AuthService authService;

    @Autowired
    private ObjectMapper objectMapper;

    private User mockUser;
    private UserResponse userResponse;
    private AuthResponse authResponse;

    @BeforeEach
    void setUp() {
        mockUser = User.builder()
                .userId(1)
                .email("test@example.com")
                .fullName("Test User")
                .role(User.Role.CUSTOMER)
                .active(true)
                .build();
        
        userResponse = UserResponse.from(mockUser);
        
        authResponse = AuthResponse.builder()
                .accessToken("access")
                .refreshToken("refresh")
                .tokenType("Bearer")
                .user(userResponse)
                .build();
    }

    @Test
    void logout_success() throws Exception {
        mockMvc.perform(post("/api/v1/auth/logout")
                .with(csrf())
                .header("Authorization", "Bearer token123"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Logged out successfully"));
    }

    @Test
    void getProfile_success() throws Exception {
        when(authService.getUserById(1)).thenReturn(mockUser);
        
        mockMvc.perform(get("/api/v1/auth/profile/1")
                .with(user("test@example.com"))) // Mocks an authenticated user
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("test@example.com"));
    }

    @Test
    void getAllUsers_success() throws Exception {
        when(authService.getAllUsers()).thenReturn(List.of(mockUser));
        
        mockMvc.perform(get("/api/v1/auth/users")
                .with(user("admin").roles("ADMIN"))) // Mocks an Admin user
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].email").value("test@example.com"));
    }

    @Test
    void login_success() throws Exception {
        LoginRequest req = new LoginRequest("test@example.com", "pass123");
        when(authService.login(anyString(), anyString())).thenReturn(authResponse);

        mockMvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk()) // Now it will be 200, not 302
                .andExpect(jsonPath("$.accessToken").value("access"));
    }

    @Test
    void register_success() throws Exception {
        RegisterRequest req = RegisterRequest.builder()
                .email("test@example.com").fullName("Test User").password("pass123").build();
        when(authService.register(any())).thenReturn(authResponse);

        mockMvc.perform(post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.accessToken").value("access"));
    }

    @Test
    void suspendUser_success() throws Exception {
        mockMvc.perform(put("/api/v1/auth/users/1/suspend"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("User suspended"));
    }

    @Test
    void activateUser_success() throws Exception {
        mockMvc.perform(put("/api/v1/auth/users/1/activate"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("User activated"));
    }

    @Test
    void refresh_success() throws Exception {
        RefreshTokenRequest req = new RefreshTokenRequest("refresh_token_123");
        when(authService.refreshToken("refresh_token_123")).thenReturn(authResponse);

        mockMvc.perform(post("/api/v1/auth/refresh")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").value("access"));
    }

    @Test
    void forgotPassword_success() throws Exception {
        ForgotPasswordRequest req = new ForgotPasswordRequest();
        req.setEmail("test@example.com");

        mockMvc.perform(post("/api/v1/auth/forgot-password")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("OTP has been sent to registered email. It is valid for 10 minutes."));
    }

    @Test
    void resetPassword_success() throws Exception {
        ResetPasswordRequest req = new ResetPasswordRequest();
        req.setEmail("test@example.com");
        req.setOtp("123456");
        req.setNewPassword("newPass");
        when(authService.resetPassword("test@example.com", "123456", "newPass")).thenReturn(authResponse);

        mockMvc.perform(post("/api/v1/auth/reset-password")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").value("access"));
    }

    @Test
    void validate_success() throws Exception {
        when(authService.validateToken("valid_token")).thenReturn(true);

        mockMvc.perform(get("/api/v1/auth/validate").param("token", "valid_token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(true));
    }

    @Test
    void validate_invalidToken() throws Exception {
        when(authService.validateToken("bad")).thenReturn(false);

        mockMvc.perform(get("/api/v1/auth/validate").param("token", "bad"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(false));
    }

    @Test
    void updateProfile_success() throws Exception {
        UpdateProfileRequest req = UpdateProfileRequest.builder().fullName("Updated Name").build();
        when(authService.updateProfile(eq(1), any())).thenReturn(mockUser);

        mockMvc.perform(put("/api/v1/auth/profile/1")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Test User"));
    }

    @Test
    void changePassword_success() throws Exception {
        ChangePasswordRequest req = new ChangePasswordRequest("oldPass123", "newPass123");

        mockMvc.perform(put("/api/v1/auth/change-password/1")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Password updated successfully"));
    }

    @Test
    void deleteAccount_success() throws Exception {
        mockMvc.perform(delete("/api/v1/auth/account/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Account deleted successfully"));
    }

    @Test
    void getUserById_success() throws Exception {
        when(authService.getUserById(1)).thenReturn(mockUser);

        mockMvc.perform(get("/api/v1/auth/users/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("test@example.com"));
    }

    @Test
    void deleteUser_success() throws Exception {
        mockMvc.perform(delete("/api/v1/auth/users/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("User deleted"));
    }

    @Test
    void oauthRegister_success() throws Exception {
        when(authService.registerOAuthUser(anyString(), anyString(), anyString())).thenReturn(mockUser);

        String payload = objectMapper.writeValueAsString(
                java.util.Map.of("email", "oauth@example.com", "name", "OAuth User", "provider", "GITHUB"));

        mockMvc.perform(post("/api/v1/auth/oauth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(payload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.user.email").value("test@example.com"));
    }
}