package com.booknest.auth.config;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.authentication.SimpleUrlAuthenticationFailureHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/**
 * Counterpart to {@link CustomOAuth2SuccessHandler}. Handles the cases where
 * OAuth2 authentication fails BEFORE we ever get a successful login —
 * for example:
 *
 * <ul>
 *   <li>The user clicks "Cancel" on the Google consent screen.</li>
 *   <li>State / nonce mismatch (CSRF protection from Spring Security).</li>
 *   <li>Token exchange with the provider fails.</li>
 * </ul>
 *
 * <p>Without this handler, Spring's default behaviour redirects to
 * <code>/login?error</code>, which is not a real page on the auth-service →
 * Whitelabel error. We instead redirect to the frontend's <code>/login</code>
 * with a query-string error code that the SPA can show as a toast.</p>
 */
@Component
@Slf4j
public class CustomOAuth2FailureHandler extends SimpleUrlAuthenticationFailureHandler {

    @Value("${app.frontend-url:http://localhost:3000}")
    private String frontendUrl;

    @Override
    public void onAuthenticationFailure(HttpServletRequest request,
                                        HttpServletResponse response,
                                        AuthenticationException exception)
            throws IOException, ServletException {

        log.warn("OAuth2 authentication failed: {}", exception.getMessage());

        String code = mapErrorCode(exception);
        String url  = frontendUrl + "/login?error=" +
                      URLEncoder.encode(code, StandardCharsets.UTF_8);

        getRedirectStrategy().sendRedirect(request, response, url);
    }

    /** Map Spring's verbose exception messages to short codes the frontend can switch on. */
    private String mapErrorCode(AuthenticationException ex) {
        String msg = ex.getMessage() == null ? "" : ex.getMessage().toLowerCase();
        if (msg.contains("user_cancelled") || msg.contains("access_denied")) return "user_cancelled";
        if (msg.contains("invalid_state") || msg.contains("invalid_nonce"))  return "invalid_state";
        if (msg.contains("invalid_token"))                                    return "invalid_token";
        return "oauth_failed";
    }
}
