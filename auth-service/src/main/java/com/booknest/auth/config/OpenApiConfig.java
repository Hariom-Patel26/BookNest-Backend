package com.booknest.auth.config;

import java.util.List;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.servers.Server;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;

@Configuration
public class OpenApiConfig {

    private static final String BEARER_KEY = "bearerAuth";

    @Bean
    OpenAPI authServiceOpenAPI() {
        return new OpenAPI()
            .info(new Info()
                .title("BookNest – Auth Service API")
                .version("1.0.0")
                .description("""
                    Authentication & user-management endpoints for the BookNest platform.
                    Covers registration, login, JWT issue/refresh, profile updates and admin
                    user operations (suspend / activate / delete).
                    """)
                .contact(new Contact()
                    .name("BookNest Team")
                    .email("support@booknest.com"))
                .license(new License()
                    .name("Apache 2.0")
                    .url("https://www.apache.org/licenses/LICENSE-2.0"))
            )
            .servers(List.of(
                new Server().url("http://localhost:8080").description("API Gateway"),
                new Server().url("http://localhost:8081").description("Direct (Auth Service)")
            ))
            .addSecurityItem(new SecurityRequirement().addList(BEARER_KEY))
            .components(new Components().addSecuritySchemes(BEARER_KEY,
                new SecurityScheme()
                    .type(SecurityScheme.Type.HTTP)
                    .scheme("bearer")
                    .bearerFormat("JWT")
                    .description("Paste the JWT obtained from /api/v1/auth/login")
            ));
    }
}