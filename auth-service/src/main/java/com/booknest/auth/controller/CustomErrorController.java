package com.booknest.auth.controller;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.servlet.error.ErrorController;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.view.RedirectView;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/**
 * Replaces Spring Boot's default Whitelabel error page.
 *
 * <p>Behaviour:
 * <ul>
 *   <li>If the client wants HTML (a browser hitting the auth-service directly,
 *       e.g. a mistyped URL or a bad OAuth callback), redirect to
 *       <code>{frontendUrl}/login?error=server_error&status=...</code>.</li>
 *   <li>If the client wants JSON (an API caller), return a JSON error body.</li>
 * </ul>
 *
 * <p>Combined with the OAuth2 success/failure handlers, this means the user
 * NEVER sees Spring's Whitelabel page no matter what goes wrong.</p>
 */
@RestController
@RequestMapping("/error")
@Slf4j
public class CustomErrorController implements ErrorController {

    @Value("${app.frontend-url:http://localhost:3000}")
    private String frontendUrl;

    @GetMapping(produces = MediaType.TEXT_HTML_VALUE)
    public RedirectView handleHtmlError(HttpServletRequest request) {
        Object statusCode = request.getAttribute(RequestDispatcher.ERROR_STATUS_CODE);
        int status = statusCode == null ? 500 : Integer.parseInt(statusCode.toString());
        String code = mapStatus(status);
        log.warn("Auth-service returning custom error page: status={}, redirecting to frontend", status);

        String url = frontendUrl + "/login?error=" +
                URLEncoder.encode(code, StandardCharsets.UTF_8) +
                "&status=" + status;
        return new RedirectView(url);
    }

    @GetMapping
    public ResponseEntity<Map<String, Object>> handleJsonError(HttpServletRequest request) {
        Object statusCode = request.getAttribute(RequestDispatcher.ERROR_STATUS_CODE);
        Object message    = request.getAttribute(RequestDispatcher.ERROR_MESSAGE);
        int status = statusCode == null ? 500 : Integer.parseInt(statusCode.toString());

        return ResponseEntity.status(HttpStatus.valueOf(status)).body(Map.of(
                "status",  status,
                "error",   HttpStatus.valueOf(status).getReasonPhrase(),
                "message", message == null ? "Unexpected server error" : message.toString()
        ));
    }

    private String mapStatus(int status) {
        return switch (status) {
            case 401 -> "unauthorized";
            case 403 -> "forbidden";
            case 404 -> "not_found";
            case 405 -> "method_not_allowed";
            default  -> "server_error";
        };
    }
}
