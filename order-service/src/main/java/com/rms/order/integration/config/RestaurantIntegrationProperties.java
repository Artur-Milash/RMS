package com.rms.order.integration.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;

@Validated
@ConfigurationProperties(prefix = "app.restaurant")
public record RestaurantIntegrationProperties(
        IntegrationAdapter adapter,
        @NotBlank String baseUrl,
        @NotBlank String grpcHost,
        @Positive int grpcPort,
        @Positive long deadlineMs,
        @Positive int connectTimeoutMs,
        @Positive int readTimeoutMs
) {
    public enum IntegrationAdapter {
        HTTP,
        GRPC
    }
}
