package com.fieldops.config;

import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
@Profile("prod")
public class ProdConfigValidator {

    private static final Set<String> DISALLOWED_PLACEHOLDERS = Set.of(
            "fieldops_dev_password",
            "changeme",
            "password",
            "secret"
    );

    private final String datasourceUrl;
    private final String datasourceUsername;
    private final String datasourcePassword;
    private final String allowedOrigins;

    public ProdConfigValidator(
            @Value("${spring.datasource.url:}") String datasourceUrl,
            @Value("${spring.datasource.username:}") String datasourceUsername,
            @Value("${spring.datasource.password:}") String datasourcePassword,
            @Value("${fieldops.cors.allowed-origins:}") String allowedOrigins
    ) {
        this.datasourceUrl = datasourceUrl;
        this.datasourceUsername = datasourceUsername;
        this.datasourcePassword = datasourcePassword;
        this.allowedOrigins = allowedOrigins;
    }

    @PostConstruct
    public void validate() {
        requireNonBlank(datasourceUrl, "SPRING_DATASOURCE_URL");
        requireNonBlank(datasourceUsername, "SPRING_DATASOURCE_USERNAME");
        requireNonBlank(datasourcePassword, "SPRING_DATASOURCE_PASSWORD");
        requireNonBlank(allowedOrigins, "CORS_ALLOWED_ORIGINS");

        if (DISALLOWED_PLACEHOLDERS.contains(datasourcePassword.trim().toLowerCase())) {
            throw new IllegalStateException(
                    "SPRING_DATASOURCE_PASSWORD must not use a development placeholder in prod profile."
            );
        }
        if (datasourcePassword.trim().length() < 12) {
            throw new IllegalStateException(
                    "SPRING_DATASOURCE_PASSWORD must be at least 12 characters in prod profile."
            );
        }
        if (allowedOrigins.contains("*")) {
            throw new IllegalStateException(
                    "CORS_ALLOWED_ORIGINS must not contain wildcard '*' in prod profile."
            );
        }
    }

    private void requireNonBlank(String value, String envName) {
        if (value == null || value.isBlank()) {
            throw new IllegalStateException(
                    "Missing required production configuration: " + envName
            );
        }
    }
}
