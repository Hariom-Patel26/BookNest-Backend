package com.booknest.cart.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * Springdoc / OpenAPI configuration.
 * Swagger UI:  http://localhost:8083/swagger-ui.html
 * OpenAPI Spec: http://localhost:8083/v3/api-docs
 */
@Configuration
public class OpenApiConfig {

    private static final String BEARER_KEY = "bearerAuth";

    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI()
            .info(new Info()
                .title("BookNest – Cart Service API")
                .version("1.0.0")
                .description("Shopping-cart endpoints: add / update / remove items, fetch cart by user, clear cart.")
                .contact(new Contact().name("BookNest Team").email("support@booknest.com"))
                .license(new License().name("Apache 2.0").url("https://www.apache.org/licenses/LICENSE-2.0")))
            .servers(List.of(
                new Server().url("http://localhost:8080").description("API Gateway"),
                new Server().url("http://localhost:8083").description("Direct service port")
            ))
            .addSecurityItem(new SecurityRequirement().addList(BEARER_KEY))
            .components(new Components().addSecuritySchemes(BEARER_KEY,
                new SecurityScheme()
                    .type(SecurityScheme.Type.HTTP)
                    .scheme("bearer")
                    .bearerFormat("JWT")
                    .description("Paste the JWT obtained from /api/v1/auth/login")));
    }
}
