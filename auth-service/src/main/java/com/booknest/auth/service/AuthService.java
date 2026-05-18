package com.booknest.auth.service;

import com.booknest.auth.dto.request.ChangePasswordRequest;
import com.booknest.auth.dto.request.RegisterRequest;
import com.booknest.auth.dto.request.UpdateProfileRequest;
import com.booknest.auth.dto.response.AuthResponse;
import com.booknest.auth.entity.User;

import java.util.List;

public interface AuthService {

    AuthResponse register(RegisterRequest request);

    AuthResponse login(String email, String password);

    void logout(String token);

    boolean validateToken(String token);

    AuthResponse refreshToken(String refreshToken);

    User getUserByEmail(String email);

    User getUserById(int userId);

    User updateProfile(int userId, UpdateProfileRequest request);

    void changePassword(int userId, ChangePasswordRequest request);

    void forgotPassword(String email);

    /**
     * Verify OTP, update the password, and return a fresh auth response so the
     * frontend can sign the user in immediately without making them retype the
     * password they just set.
     */
    AuthResponse resetPassword(String email, String otp, String newPassword);

    void deleteAccount(int userId);

    List<User> getAllUsers();

    void suspendUser(int userId);

    void activateUser(int userId);

    User registerOAuthUser(String email, String name, String provider);
}