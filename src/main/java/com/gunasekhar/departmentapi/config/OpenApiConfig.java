package com.gunasekhar.departmentapi.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI departmentManagementOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Department Management API")
                        .version("1.0.0")
                        .description("""
                                CRUD API for departments secured with stateless JWTs.
                                USER may list and fetch departments. ADMIN may create, update, and delete them.
                                Register always creates a USER. An ADMIN is created at startup only when
                                APP_ADMIN_USERNAME and APP_ADMIN_PASSWORD are set."""))
                .addSecurityItem(new SecurityRequirement().addList("bearerAuth"))
                .components(new Components().addSecuritySchemes("bearerAuth",
                        new SecurityScheme()
                                .name("bearerAuth")
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")
                                .description("Paste the JWT only. Swagger adds the Bearer prefix.")));
    }
}
