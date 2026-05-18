package com.booknest.auth.config;

import com.booknest.auth.entity.User;
import com.booknest.auth.exception.AccountSuspendedException;
import com.booknest.auth.service.AuthService;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.authentication.SimpleUrlAuthenticationSuccessHandler;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriComponentsBuilder;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/**
 * Handles a successful OAuth2 authentication (Google / GitHub).
 *
 * <p>Flow:
 * <ol>
 *   <li>Extract email + display name from the {@link OAuth2User} attributes.
 *   <li>If no email → redirect to frontend with {@code ?error=...} (never throw a
 *       Whitelabel page at the user).
 *   <li>{@link AuthService#registerOAuthUser} — find by email or create as CUSTOMER.
 *   <li>If the account is suspended, redirect with {@code ?error=account_suspended}.
 *   <li>Issue our own JWT (access + refresh) and redirect to
 *       <code>{frontend}/oauth2/callback?token=...&refreshToken=...&userId=...</code>.
 * </ol>
 *
 * <p>Failure-mode philosophy: we always redirect to the frontend, never let
 * Spring's default error page (Whitelabel) be the user-visible result.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class CustomOAuth2SuccessHandler extends SimpleUrlAuthenticationSuccessHandler {

    private final AuthService authService;
    private final JwtUtil jwtUtil;

    /** Defaults to localhost so the app boots even when the env var is missing. */
    @Value("${app.frontend-url:http://localhost:3000}")
    private String frontendUrl;

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request,
                                        HttpServletResponse response,
                                        Authentication authentication)
            throws IOException, ServletException {

        try {
            OAuth2AuthenticationToken authToken = (OAuth2AuthenticationToken) authentication;
            OAuth2User oauth2User = authToken.getPrincipal();
            String provider = authToken.getAuthorizedClientRegistrationId().toUpperCase();

            // ─── Extract identity attributes safely ──────────────────────────
            String email = oauth2User.getAttribute("email");
            String name  = oauth2User.getAttribute("name");

            if (email == null || email.isBlank()) {
                // Google always returns email when scope=email is granted. Empty
                // here means either the user revoked the scope, or we're using a
                // provider whose scope wasn't requested — we do NOT fall back to
                // a username, since that would violate the @Email column constraint.
                log.warn("OAuth2 provider {} returned no email attribute", provider);
                redirectWithError(request, response, "no_email_from_provider");
                return;
            }

            // Fallback display name when the provider returns null (e.g. a GitHub
            // user without a public name). We never let null reach the @NotBlank
            // column on User.fullName.
            if (name == null || name.isBlank()) {
                name = email.contains("@") ? email.substring(0, email.indexOf('@')) : email;
            }

            log.info("OAuth2 success: provider={} email={}", provider, email);

            // ─── Find-or-create user ─────────────────────────────────────────
            User user;
            try {
                user = authService.registerOAuthUser(email, name, provider);
            } catch (Exception ex) {
                log.error("Failed to register/lookup OAuth user (email={}): {}",
                          email, ex.getMessage(), ex);
                redirectWithError(request, response, "user_provisioning_failed");
                return;
            }

            // ─── Block suspended accounts ────────────────────────────────────
            if (!user.isActive()) {
                log.warn("Suspended user attempted OAuth login: {}", email);
                redirectWithError(request, response, "account_suspended");
                return;
            }

            // ─── Issue JWT and redirect to the SPA callback ──────────────────
            String accessToken  = jwtUtil.generateToken(user.getEmail(),
                                                        user.getRole().name(),
                                                        user.getUserId());
            String refreshToken = jwtUtil.generateRefreshToken(user.getEmail());

            String targetUrl = UriComponentsBuilder.fromUriString(frontendUrl + "/oauth2/callback")
                    .queryParam("token",        accessToken)
                    .queryParam("refreshToken", refreshToken)
                    .queryParam("userId",       user.getUserId())
                    .build()
                    .encode(StandardCharsets.UTF_8)
                    .toUriString();

            getRedirectStrategy().sendRedirect(request, response, targetUrl);

        } catch (AccountSuspendedException ex) {
            redirectWithError(request, response, "account_suspended");
        } catch (Exception ex) {
            // Last-resort safety net — never let Spring's Whitelabel page show.
            log.error("Unexpected OAuth2 success-handler failure", ex);
            redirectWithError(request, response, "oauth_internal_error");
        }
    }

    private void redirectWithError(HttpServletRequest request,
                                   HttpServletResponse response,
                                   String errorCode) throws IOException {
        String url = frontendUrl + "/login?error=" +
                     URLEncoder.encode(errorCode, StandardCharsets.UTF_8);
        getRedirectStrategy().sendRedirect(request, response, url);
    }
}
