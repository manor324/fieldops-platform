package com.fieldops.config;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ProdConfigValidatorTest {

    @Test
    void acceptsValidProductionConfiguration() {
        ProdConfigValidator validator = new ProdConfigValidator(
                "jdbc:postgresql://postgres:5432/fieldops",
                "fieldops_prod",
                "Str0ngPr0dP@ssw0rd!",
                "https://ops.example.com"
        );
        assertThatCode(validator::validate).doesNotThrowAnyException();
    }

    @Test
    void rejectsMissingOrDevPlaceholderSecrets() {
        ProdConfigValidator missingPassword = new ProdConfigValidator(
                "jdbc:postgresql://postgres:5432/fieldops",
                "fieldops_prod",
                "",
                "https://ops.example.com"
        );
        assertThatThrownBy(missingPassword::validate)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("SPRING_DATASOURCE_PASSWORD");

        ProdConfigValidator devPlaceholder = new ProdConfigValidator(
                "jdbc:postgresql://postgres:5432/fieldops",
                "fieldops_prod",
                "fieldops_dev_password",
                "https://ops.example.com"
        );
        assertThatThrownBy(devPlaceholder::validate)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("placeholder");

        ProdConfigValidator wildcardCors = new ProdConfigValidator(
                "jdbc:postgresql://postgres:5432/fieldops",
                "fieldops_prod",
                "Str0ngPr0dP@ssw0rd!",
                "*"
        );
        assertThatThrownBy(wildcardCors::validate)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("CORS_ALLOWED_ORIGINS");
    }
}
