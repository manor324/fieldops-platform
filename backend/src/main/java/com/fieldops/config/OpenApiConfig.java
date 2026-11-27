package com.fieldops.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI fieldOpsOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("FieldOps API")
                        .version("0.1.0")
                        .description("Multi-Tenant Business Operations and Work Order Management Platform API"));
    }
}
