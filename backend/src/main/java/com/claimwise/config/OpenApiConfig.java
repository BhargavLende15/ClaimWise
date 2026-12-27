package com.claimwise.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    OpenAPI claimWiseOpenApi() {
        return new OpenAPI().info(new Info()
                .title("ClaimWise API")
                .version("v1")
                .description("Identity and access API for the ClaimWise insurance platform. Sessions use an HttpOnly cookie."));
    }
}
