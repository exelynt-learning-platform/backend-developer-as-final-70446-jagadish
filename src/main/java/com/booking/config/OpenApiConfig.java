package com.booking.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    private static final String SECURITY_SCHEME_NAME = "Bearer Authentication";

    @Bean
    public OpenAPI openAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Resource Booking System API")
                        .description("""
                                RESTful Resource Booking System with JWT-based authentication and role-based access control.

                                ## Roles
                                - **ADMIN**: Full CRUD access to resources and reservations.
                                - **USER**: Read-only access to resources, can create reservations and view only their own.

                                ## Authentication
                                Login via `POST /api/auth/login` to obtain a JWT. Include it as:
                                `Authorization: Bearer <token>`
                                """)
                        .version("1.0.0")
                        .contact(new Contact().name("Resource Booking System")))
                .addSecurityItem(new SecurityRequirement().addList(SECURITY_SCHEME_NAME))
                .components(new Components()
                        .addSecuritySchemes(SECURITY_SCHEME_NAME,
                                new SecurityScheme()
                                        .name(SECURITY_SCHEME_NAME)
                                        .type(SecurityScheme.Type.HTTP)
                                        .scheme("bearer")
                                        .bearerFormat("JWT")));
    }
}
