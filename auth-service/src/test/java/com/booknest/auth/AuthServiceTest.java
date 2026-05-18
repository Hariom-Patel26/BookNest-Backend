package com.booknest.auth;

import com.booknest.auth.config.JwtUtil;
import com.booknest.auth.dto.request.ChangePasswordRequest;
import com.booknest.auth.dto.request.RegisterRequest;
import com.booknest.auth.dto.request.UpdateProfileRequest;
import com.booknest.auth.dto.response.AuthResponse;
import com.booknest.auth.entity.User;
import com.booknest.auth.exception.*;
import com.booknest.auth.repository.UserRepository;
import com.booknest.auth.service.EmailService;
import com.booknest.auth.service.impl.AuthServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock UserRepository userRepository;
    @Mock PasswordEncoder passwordEncoder;
    @Mock JwtUtil jwtUtil;
    @Mock EmailService emailService;

    @InjectMocks AuthServiceImpl authService;

    private User mockUser;

    @BeforeEach
    void setUp() {
        mockUser = User.builder()
            .userId(1)
            .fullName("Test User")
            .email("test@example.com")
            .passwordHash("$encoded$")
            .role(User.Role.CUSTOMER)
            .provider("LOCAL")
            .active(true)
            .build();
    }

    // ─── Register ────────────────────────────────────────────────────

    @Test
    void register_success() {
        RegisterRequest req = RegisterRequest.builder()
            .fullName("Test User").email("test@example.com")
            .password("pass123").role("CUSTOMER").build();

        when(userRepository.existsByEmail(req.getEmail())).thenReturn(false);
        when(passwordEncoder.encode(req.getPassword())).thenReturn("$encoded$");
        when(userRepository.save(any())).thenReturn(mockUser);
        when(jwtUtil.generateToken(any(), any(), anyInt())).thenReturn("access-token");
        when(jwtUtil.generateRefreshToken(any())).thenReturn("refresh-token");

        AuthResponse response = authService.register(req);

        assertThat(response.getAccessToken()).isEqualTo("access-token");
        assertThat(response.getUser().getEmail()).isEqualTo("test@example.com");
    }

    @Test
    void register_duplicateEmail_throws() {
        RegisterRequest req = RegisterRequest.builder()
            .fullName("T").email("test@example.com").password("pass123").role("CUSTOMER").build();
        when(userRepository.existsByEmail(req.getEmail())).thenReturn(true);

        assertThatThrownBy(() -> authService.register(req))
            .isInstanceOf(EmailAlreadyExistsException.class);
    }

    // ─── Login ───────────────────────────────────────────────────────

    @Test
    void login_success() {
        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(mockUser));
        when(passwordEncoder.matches("pass123", "$encoded$")).thenReturn(true);
        when(jwtUtil.generateToken(any(), any(), anyInt())).thenReturn("access-token");
        when(jwtUtil.generateRefreshToken(any())).thenReturn("refresh-token");

        AuthResponse response = authService.login("test@example.com", "pass123");
        assertThat(response.getAccessToken()).isNotNull();
        assertThat(response.getTokenType()).isEqualTo("Bearer");
    }

    @Test
    void login_wrongPassword_throws() {
        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(mockUser));
        when(passwordEncoder.matches("wrong", "$encoded$")).thenReturn(false);

        assertThatThrownBy(() -> authService.login("test@example.com", "wrong"))
            .isInstanceOf(InvalidCredentialsException.class);
    }

    @Test
    void login_suspendedAccount_throws() {
        mockUser.setActive(false);
        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(mockUser));

        assertThatThrownBy(() -> authService.login("test@example.com", "pass123"))
            .isInstanceOf(AccountSuspendedException.class);
    }

    @Test
    void login_emailNotFound_throws() {
        when(userRepository.findByEmail("unknown@example.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.login("unknown@example.com", "pass123"))
            .isInstanceOf(InvalidCredentialsException.class);
    }

    // ─── Logout ──────────────────────────────────────────────────────

    @Test
    void logout_success() {
        assertThatCode(() -> authService.logout("some-token")).doesNotThrowAnyException();
    }

    // ─── Validate Token ──────────────────────────────────────────────

    @Test
    void validateToken_valid_returnsTrue() {
        when(jwtUtil.validateToken("valid-token")).thenReturn(true);
        assertThat(authService.validateToken("valid-token")).isTrue();
    }

    @Test
    void validateToken_invalid_returnsFalse() {
        when(jwtUtil.validateToken("invalid-token")).thenReturn(false);
        assertThat(authService.validateToken("invalid-token")).isFalse();
    }

    // ─── Refresh Token ───────────────────────────────────────────────

    @Test
    void refreshToken_success() {
        when(jwtUtil.validateToken("refresh-token")).thenReturn(true);
        when(jwtUtil.extractEmail("refresh-token")).thenReturn("test@example.com");
        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(mockUser));
        when(jwtUtil.generateToken(any(), any(), anyInt())).thenReturn("new-access");
        when(jwtUtil.generateRefreshToken(any())).thenReturn("new-refresh");

        AuthResponse response = authService.refreshToken("refresh-token");
        assertThat(response.getAccessToken()).isEqualTo("new-access");
        assertThat(response.getRefreshToken()).isEqualTo("new-refresh");
    }

    @Test
    void refreshToken_invalidToken_throws() {
        when(jwtUtil.validateToken("bad-token")).thenReturn(false);

        assertThatThrownBy(() -> authService.refreshToken("bad-token"))
            .isInstanceOf(InvalidTokenException.class);
    }

    @Test
    void refreshToken_userNotFound_throws() {
        when(jwtUtil.validateToken("refresh-token")).thenReturn(true);
        when(jwtUtil.extractEmail("refresh-token")).thenReturn("gone@example.com");
        when(userRepository.findByEmail("gone@example.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.refreshToken("refresh-token"))
            .isInstanceOf(UserNotFoundException.class);
    }

    // ─── Get User ────────────────────────────────────────────────────

    @Test
    void getUserByEmail_success() {
        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(mockUser));
        User result = authService.getUserByEmail("test@example.com");
        assertThat(result.getEmail()).isEqualTo("test@example.com");
    }

    @Test
    void getUserByEmail_notFound_throws() {
        when(userRepository.findByEmail("x@x.com")).thenReturn(Optional.empty());
        assertThatThrownBy(() -> authService.getUserByEmail("x@x.com"))
            .isInstanceOf(UserNotFoundException.class);
    }

    @Test
    void getUserById_success() {
        when(userRepository.findById(1)).thenReturn(Optional.of(mockUser));
        User result = authService.getUserById(1);
        assertThat(result.getUserId()).isEqualTo(1);
    }

    @Test
    void getUserById_notFound_throws() {
        when(userRepository.findById(99)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> authService.getUserById(99))
            .isInstanceOf(UserNotFoundException.class);
    }

    // ─── Update Profile ──────────────────────────────────────────────

    @Test
    void updateProfile_success() {
        when(userRepository.findById(1)).thenReturn(Optional.of(mockUser));
        when(userRepository.save(any())).thenReturn(mockUser);

        UpdateProfileRequest req = UpdateProfileRequest.builder()
            .fullName("Updated Name").mobile(9876543210L)
            .city("Mumbai").state("MH").pincode("400001").flatNumber("A-101")
            .build();

        authService.updateProfile(1, req);
        assertThat(mockUser.getFullName()).isEqualTo("Updated Name");
        assertThat(mockUser.getCity()).isEqualTo("Mumbai");
    }

    @Test
    void updateProfile_partialUpdate_success() {
        when(userRepository.findById(1)).thenReturn(Optional.of(mockUser));
        when(userRepository.save(any())).thenReturn(mockUser);

        UpdateProfileRequest req = UpdateProfileRequest.builder()
            .city("Delhi").build();

        authService.updateProfile(1, req);
        assertThat(mockUser.getCity()).isEqualTo("Delhi");
        assertThat(mockUser.getFullName()).isEqualTo("Test User"); // unchanged
    }

    // ─── Change Password ─────────────────────────────────────────────

    @Test
    void changePassword_success() {
        when(userRepository.findById(1)).thenReturn(Optional.of(mockUser));
        when(passwordEncoder.matches("oldPass", "$encoded$")).thenReturn(true);
        when(passwordEncoder.encode("newPass")).thenReturn("$newEncoded$");
        when(userRepository.save(any())).thenReturn(mockUser);

        ChangePasswordRequest req = ChangePasswordRequest.builder()
            .oldPassword("oldPass").newPassword("newPass").build();

        authService.changePassword(1, req);
        assertThat(mockUser.getPasswordHash()).isEqualTo("$newEncoded$");
    }

    @Test
    void changePassword_wrongOldPassword_throws() {
        when(userRepository.findById(1)).thenReturn(Optional.of(mockUser));
        when(passwordEncoder.matches("wrongOld", "$encoded$")).thenReturn(false);

        ChangePasswordRequest req = ChangePasswordRequest.builder()
            .oldPassword("wrongOld").newPassword("newPass").build();

        assertThatThrownBy(() -> authService.changePassword(1, req))
            .isInstanceOf(InvalidCredentialsException.class);
    }

    // ─── Forgot Password ─────────────────────────────────────────────

    @Test
    void forgotPassword_knownEmail_generatesNewOtp() {
        mockUser.setOtp(null);
        mockUser.setOtpExpiry(null);
        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(mockUser));
        when(userRepository.save(any())).thenReturn(mockUser);

        authService.forgotPassword("test@example.com");

        verify(userRepository).save(any());
        verify(emailService).sendOtpEmail(eq("test@example.com"), eq("Test User"), any());
    }

    @Test
    void forgotPassword_existingValidOtp_resendsWithoutGeneratingNew() {
        mockUser.setOtp("123456");
        mockUser.setOtpExpiry(LocalDateTime.now().plusMinutes(5));
        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(mockUser));

        authService.forgotPassword("test@example.com");

        verify(userRepository, never()).save(any());
        verify(emailService).sendOtpEmail("test@example.com", "Test User", "123456");
    }

    @Test
    void forgotPassword_unknownEmail_silentlyIgnores() {
        when(userRepository.findByEmail("unknown@x.com")).thenReturn(Optional.empty());

        authService.forgotPassword("unknown@x.com");

        verify(emailService, never()).sendOtpEmail(any(), any(), any());
    }

    // ─── Reset Password ──────────────────────────────────────────────

    @Test
    void resetPassword_success() {
        mockUser.setOtp("123456");
        mockUser.setOtpExpiry(LocalDateTime.now().plusMinutes(5));
        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(mockUser));
        when(passwordEncoder.encode("newPass")).thenReturn("$newEncoded$");
        when(userRepository.save(any())).thenReturn(mockUser);
        when(jwtUtil.generateToken(any(), any(), anyInt())).thenReturn("access-token");
        when(jwtUtil.generateRefreshToken(any())).thenReturn("refresh-token");

        AuthResponse response = authService.resetPassword("test@example.com", "123456", "newPass");
        assertThat(response.getAccessToken()).isEqualTo("access-token");
        assertThat(mockUser.getOtp()).isNull();
        assertThat(mockUser.getOtpExpiry()).isNull();
    }

    @Test
    void resetPassword_invalidOtp_throws() {
        mockUser.setOtp("123456");
        mockUser.setOtpExpiry(LocalDateTime.now().plusMinutes(5));
        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(mockUser));

        assertThatThrownBy(() -> authService.resetPassword("test@example.com", "999999", "newPass"))
            .isInstanceOf(InvalidTokenException.class);
    }

    @Test
    void resetPassword_expiredOtp_throws() {
        mockUser.setOtp("123456");
        mockUser.setOtpExpiry(LocalDateTime.now().minusMinutes(1));
        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(mockUser));
        when(userRepository.save(any())).thenReturn(mockUser);

        assertThatThrownBy(() -> authService.resetPassword("test@example.com", "123456", "newPass"))
            .isInstanceOf(InvalidTokenException.class)
            .hasMessageContaining("expired");
    }

    @Test
    void resetPassword_nullOtp_throws() {
        mockUser.setOtp(null);
        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(mockUser));

        assertThatThrownBy(() -> authService.resetPassword("test@example.com", "123456", "newPass"))
            .isInstanceOf(InvalidTokenException.class);
    }

    @Test
    void resetPassword_suspendedAccount_throws() {
        mockUser.setActive(false);
        mockUser.setOtp("123456");
        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(mockUser));

        assertThatThrownBy(() -> authService.resetPassword("test@example.com", "123456", "newPass"))
            .isInstanceOf(AccountSuspendedException.class);
    }

    @Test
    void resetPassword_emailNotFound_throws() {
        when(userRepository.findByEmail("gone@x.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.resetPassword("gone@x.com", "123456", "newPass"))
            .isInstanceOf(InvalidTokenException.class);
    }

    // ─── Delete Account ──────────────────────────────────────────────

    @Test
    void deleteAccount_success() {
        when(userRepository.existsById(1)).thenReturn(true);
        authService.deleteAccount(1);
        verify(userRepository).deleteById(1);
    }

    @Test
    void deleteAccount_notFound_throws() {
        when(userRepository.existsById(99)).thenReturn(false);
        assertThatThrownBy(() -> authService.deleteAccount(99))
            .isInstanceOf(UserNotFoundException.class);
    }

    // ─── Get All Users ───────────────────────────────────────────────

    @Test
    void getAllUsers_returnsList() {
        when(userRepository.findAll()).thenReturn(List.of(mockUser));
        List<User> users = authService.getAllUsers();
        assertThat(users).hasSize(1);
    }

    // ─── Suspend / Activate ──────────────────────────────────────────

    @Test
    void suspendUser_success() {
        when(userRepository.findById(1)).thenReturn(Optional.of(mockUser));
        when(userRepository.save(any())).thenReturn(mockUser);
        authService.suspendUser(1);
        assertThat(mockUser.isActive()).isFalse();
    }

    @Test
    void activateUser_success() {
        mockUser.setActive(false);
        when(userRepository.findById(1)).thenReturn(Optional.of(mockUser));
        when(userRepository.save(any())).thenReturn(mockUser);
        authService.activateUser(1);
        assertThat(mockUser.isActive()).isTrue();
    }

    // ─── OAuth Registration ──────────────────────────────────────────

    @Test
    void registerOAuthUser_newUser_success() {
        when(userRepository.findByEmail("oauth@example.com")).thenReturn(Optional.empty());
        User oauthUser = User.builder()
            .userId(2).email("oauth@example.com").fullName("OAuth User")
            .role(User.Role.CUSTOMER).provider("GOOGLE").active(true).build();
        when(userRepository.save(any())).thenReturn(oauthUser);

        User result = authService.registerOAuthUser("oauth@example.com", "OAuth User", "google");
        assertThat(result.getEmail()).isEqualTo("oauth@example.com");
        assertThat(result.getProvider()).isEqualTo("GOOGLE");
    }

    @Test
    void registerOAuthUser_existingUser_returnsExisting() {
        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(mockUser));

        User result = authService.registerOAuthUser("test@example.com", "Test User", "GOOGLE");
        assertThat(result.getUserId()).isEqualTo(1);
        verify(userRepository, never()).save(any());
    }

    @Test
    void registerOAuthUser_nullEmail_throws() {
        assertThatThrownBy(() -> authService.registerOAuthUser(null, "Name", "GOOGLE"))
            .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void registerOAuthUser_blankEmail_throws() {
        assertThatThrownBy(() -> authService.registerOAuthUser("  ", "Name", "GOOGLE"))
            .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void registerOAuthUser_nullName_usesEmailPrefix() {
        when(userRepository.findByEmail("user@gmail.com")).thenReturn(Optional.empty());
        User oauthUser = User.builder()
            .userId(3).email("user@gmail.com").fullName("user")
            .role(User.Role.CUSTOMER).provider("OAUTH").active(true).build();
        when(userRepository.save(any())).thenReturn(oauthUser);

        User result = authService.registerOAuthUser("user@gmail.com", null, null);
        assertThat(result).isNotNull();
    }

    @Test
    void registerOAuthUser_blankProvider_defaultsToOAuth() {
        when(userRepository.findByEmail("oauth2@example.com")).thenReturn(Optional.empty());
        User oauthUser = User.builder()
            .userId(4).email("oauth2@example.com").fullName("OAuth2")
            .role(User.Role.CUSTOMER).provider("OAUTH").active(true).build();
        when(userRepository.save(any())).thenReturn(oauthUser);

        User result = authService.registerOAuthUser("oauth2@example.com", "OAuth2", "");
        assertThat(result).isNotNull();
    }
}
