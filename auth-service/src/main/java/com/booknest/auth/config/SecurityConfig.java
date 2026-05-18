package com.booknest.auth.config;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final CustomOAuth2SuccessHandler oauth2SuccessHandler;
    private final CustomOAuth2FailureHandler oauth2FailureHandler;


    @Bean
    SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .csrf(csrf -> csrf.disable())
            // OAuth2 needs a session to hold the authorization-request between the
            // redirect-out and redirect-back. Use IF_REQUIRED rather than STATELESS,
            // otherwise Spring Security can't validate the OAuth state parameter
            // and you'll get InvalidStateException → Whitelabel.
            .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(
                    "/api/v1/auth/register",
                    "/api/v1/auth/login",
                    "/api/v1/auth/refresh",
                    "/api/v1/auth/validate",
                    "/api/v1/auth/oauth/**",
                    // Spring Security OAuth2 endpoints — must be public so the
                    // browser can hit them without an existing JWT.
                    "/oauth2/**",
                    "/login/oauth2/**",
                    "/login",
                    "/error",
                    "/actuator/**",
                    // Swagger / OpenAPI endpoints
                    "/v3/api-docs/**",
                    "/swagger-ui/**",
                    "/swagger-ui.html",
                    "/swagger-resources/**",
                    "/webjars/**"
                ).permitAll()
                .anyRequest().permitAll()  // Gateway handles auth, service is internal
            )
            .oauth2Login(oauth2 -> oauth2
                .successHandler(oauth2SuccessHandler)
                .failureHandler(oauth2FailureHandler)
            );
        return http.build();
    }
}
