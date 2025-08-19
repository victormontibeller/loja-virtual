package com.loja.virtual.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {
    @Bean
    public OpenAPI lojaVirtualOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Loja Virtual API")
                        .description("OpenAPI documentation for Loja Virtual")
                        .version("v1.0.0")
                        .contact(new Contact().name("Loja Virtual").email("victormontibeller@hotmail.com")));
    }
}
