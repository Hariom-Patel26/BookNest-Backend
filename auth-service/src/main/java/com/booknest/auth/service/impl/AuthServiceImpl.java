package com.booknest.auth.service.impl;

import com.booknest.auth.config.JwtUtil;
import com.booknest.auth.dto.request.ChangePasswordRequest;
import com.booknest.auth.dto.request.RegisterRequest;
import com.booknest.auth.dto.request.UpdateProfileRequest;
import com.booknest.auth.dto.response.AuthResponse;
import com.booknest.auth.dto.response.UserResponse;
import com.booknest.auth.entity.User;
import com.booknest.auth.exception.AccountSuspendedException;
import com.booknest.auth.exception.EmailAlreadyExistsException;
import com.booknest.auth.exception.InvalidCredentialsException;
import com.booknest.auth.exception.InvalidTokenException;
import com.booknest.auth.exception.UserNotFoundException;
import com.booknest.auth.repository.UserRepository;
import com.booknest.auth.service.AuthService;
import com.booknest.auth.service.EmailService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuthServiceImpl implements AuthService {

	private final UserRepository userRepository;
	private final PasswordEncoder passwordEncoder;
	private final JwtUtil jwtUtil;
	private final EmailService emailService;

	/**
	 * Configurable from application.yml — defaults to 10 minutes per requirement.
	 */
	@Value("${otp.expiry-minutes:10}")
	private int otpExpiryMinutes;

	/** SecureRandom is a process-wide singleton — safe to share. */
	private static final SecureRandom SECURE_RANDOM = new SecureRandom();

	// ─────────────────────────────────────────────────────────────────────
	// Standard auth (unchanged)
	// ─────────────────────────────────────────────────────────────────────

	@Override
	@Transactional
	public AuthResponse register(RegisterRequest request) {
		if (userRepository.existsByEmail(request.getEmail())) {
			throw new EmailAlreadyExistsException("Email already registered: " + request.getEmail());
		}

		// SECURITY: Public registration always creates a CUSTOMER. The `role`
		// field on the request is intentionally ignored — role escalation
		// happens only via the admin "promote" endpoint.
		User user = User.builder().fullName(request.getFullName()).email(request.getEmail())
				.passwordHash(passwordEncoder.encode(request.getPassword())).role(User.Role.CUSTOMER).provider("LOCAL")
				.mobile(request.getMobile()).active(true).build();

		User saved = userRepository.save(user);
		log.info("New user registered: {}", saved.getEmail());
		return buildAuthResponse(saved);
	}

	@Override
	public AuthResponse login(String email, String password) {
		User user = userRepository.findByEmail(email)
				.orElseThrow(() -> new InvalidCredentialsException("Invalid email or password"));

		if (!user.isActive()) {
			throw new AccountSuspendedException("Account is suspended. Contact support.");
		}
		if (!passwordEncoder.matches(password, user.getPasswordHash())) {
			throw new InvalidCredentialsException("Invalid email or password");
		}

		log.info("User logged in: {}", email);
		return buildAuthResponse(user);
	}

	@Override
	public void logout(String token) {
		// In production: add token to a blacklist (Redis)
		log.info("User logged out, token invalidated");
	}

	@Override
	public boolean validateToken(String token) {
		return jwtUtil.validateToken(token);
	}

	@Override
	public AuthResponse refreshToken(String refreshToken) {
		if (!jwtUtil.validateToken(refreshToken)) {
			throw new InvalidTokenException("Invalid or expired refresh token");
		}
		String email = jwtUtil.extractEmail(refreshToken);
		User user = userRepository.findByEmail(email).orElseThrow(() -> new UserNotFoundException("User not found"));
		return buildAuthResponse(user);
	}

	@Override
	public User getUserByEmail(String email) {
		return userRepository.findByEmail(email)
				.orElseThrow(() -> new UserNotFoundException("User not found: " + email));
	}

	@Override
	public User getUserById(int userId) {
		return userRepository.findById(userId)
				.orElseThrow(() -> new UserNotFoundException("User not found: " + userId));
	}

	@Override
	@Transactional
	public User updateProfile(int userId, UpdateProfileRequest request) {
		User user = getUserById(userId);
		if (request.getFullName() != null)
			user.setFullName(request.getFullName());
		if (request.getMobile() != null)
			user.setMobile(request.getMobile());
		if (request.getCity() != null)
			user.setCity(request.getCity());
		if (request.getState() != null)
			user.setState(request.getState());
		if (request.getPincode() != null)
			user.setPincode(request.getPincode());
		if (request.getFlatNumber() != null)
			user.setFlatNumber(request.getFlatNumber());
		return userRepository.save(user);
	}

	@Override
	@Transactional
	public void changePassword(int userId, ChangePasswordRequest request) {
		User user = getUserById(userId);
		if (!passwordEncoder.matches(request.getOldPassword(), user.getPasswordHash())) {
			throw new InvalidCredentialsException("Old password is incorrect");
		}
		user.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
		userRepository.save(user);
		log.info("Password changed for userId: {}", userId);
	}

	// ─────────────────────────────────────────────────────────────────────
	// Forgot / reset password
	// ─────────────────────────────────────────────────────────────────────

	/**
	 * Sends an OTP to the user's email if (and only if) the email is registered.
	 *
	 * <p>
	 * <b>Security:</b> we never throw {@link UserNotFoundException} here — doing so
	 * would let an attacker enumerate which emails are registered by comparing the
	 * response shape. Instead we silently succeed for unknown emails. The
	 * controller always returns the same generic message.
	 * </p>
	 */
	@Override
	@Transactional
	public void forgotPassword(String email) {
		userRepository.findByEmail(email).ifPresentOrElse(user -> {

			String otp;

			// Re-use an existing valid OTP within its window so users hammering
			// the button don't keep generating new codes (and don't get locked
			// out of one they already have in their inbox).
			if (user.getOtp() != null && user.getOtpExpiry() != null
					&& user.getOtpExpiry().isAfter(LocalDateTime.now())) {
				otp = user.getOtp();
				log.info("Active OTP already exists for {}; resending the same code", email);
			} else {
				otp = generateOtp();
				user.setOtp(otp);
				user.setOtpExpiry(LocalDateTime.now().plusMinutes(otpExpiryMinutes));
				userRepository.save(user);
				log.info("New OTP generated for {} (expires in {}m)", email, otpExpiryMinutes);
			}

			// Async — won't block the HTTP response on SMTP latency.
			emailService.sendOtpEmail(user.getEmail(), user.getFullName(), otp);

		}, () -> log.info("forgotPassword called for unknown email '{}' — silently ignoring", email));
	}

	/**
	 * Verify OTP, set the new password, and return a fresh {@link AuthResponse} so
	 * the frontend can sign the user in immediately.
	 */
	@Override
	@Transactional
	public AuthResponse resetPassword(String email, String otp, String newPassword) {
		User user = userRepository.findByEmail(email)
				.orElseThrow(() -> new InvalidTokenException("Invalid email or OTP"));

		if (!user.isActive()) {
			throw new AccountSuspendedException("Account is suspended. Contact support.");
		}

		// Generic message on purpose — don't reveal which of the two failed.
		if (user.getOtp() == null || !user.getOtp().equals(otp)) {
			throw new InvalidTokenException("Invalid OTP or email");
		}
		if (user.getOtpExpiry() == null || user.getOtpExpiry().isBefore(LocalDateTime.now())) {
			// Clear the stale code so the user has to request a fresh one.
			user.setOtp(null);
			user.setOtpExpiry(null);
			userRepository.save(user);
			throw new InvalidTokenException("OTP has expired. Please request a new one.");
		}

		user.setPasswordHash(passwordEncoder.encode(newPassword));
		user.setOtp(null);
		user.setOtpExpiry(null);
		User saved = userRepository.save(user);
		log.info("Password reset successfully for {}", saved.getEmail());

		// Auto-login: hand the frontend a fresh JWT.
		return buildAuthResponse(saved);
	}

	// ─────────────────────────────────────────────────────────────────────
	// Admin / OAuth (unchanged)
	// ─────────────────────────────────────────────────────────────────────

	@Override
	@Transactional
	public void deleteAccount(int userId) {
		if (!userRepository.existsById(userId)) {
			throw new UserNotFoundException("User not found: " + userId);
		}
		userRepository.deleteById(userId);
		log.info("Account deleted for userId: {}", userId);
	}

	@Override
	public List<User> getAllUsers() {
		return userRepository.findAll();
	}

	@Override
	@Transactional
	public void suspendUser(int userId) {
		User user = getUserById(userId);
		user.setActive(false);
		userRepository.save(user);
		log.info("User suspended: {}", userId);
	}

	@Override
	@Transactional
	public void activateUser(int userId) {
		User user = getUserById(userId);
		user.setActive(true);
		userRepository.save(user);
		log.info("User activated: {}", userId);
	}

	@Override
	@Transactional
	public User registerOAuthUser(String email, String name, String provider) {
		if (email == null || email.isBlank()) {
			throw new IllegalArgumentException("OAuth user email cannot be empty");
		}
		final String prov = (provider != null && !provider.isBlank()) ? provider.toUpperCase() : "OAUTH";

		String safeName;
		if (name != null && !name.isBlank()) {
			safeName = name;
		} else if (email.contains("@")) {
			safeName = email.substring(0, email.indexOf('@'));
		} else {
			safeName = email;
		}

		return userRepository.findByEmail(email).orElseGet(() -> {
			User user = User.builder().fullName(safeName).email(email).passwordHash("").role(User.Role.CUSTOMER)
					.provider(prov).active(true).build();
			User saved = userRepository.save(user);
			log.info("Created new OAuth user: email={}, provider={}", email, prov);
			return saved;
		});
	}

	// ─────────────────────────────────────────────────────────────────────
	// Helpers
	// ─────────────────────────────────────────────────────────────────────

	private AuthResponse buildAuthResponse(User user) {
		String accessToken = jwtUtil.generateToken(user.getEmail(), user.getRole().name(), user.getUserId());
		String refreshToken = jwtUtil.generateRefreshToken(user.getEmail());
		return AuthResponse.builder().accessToken(accessToken).refreshToken(refreshToken).tokenType("Bearer")
				.user(UserResponse.from(user)).build();
	}

	/**
	 * 6-digit numeric OTP, zero-padded. {@link SecureRandom} is unbiased over [0,
	 * 1_000_000).
	 */
	private String generateOtp() {
		return String.format("%06d", SECURE_RANDOM.nextInt(1_000_000));
	}
}