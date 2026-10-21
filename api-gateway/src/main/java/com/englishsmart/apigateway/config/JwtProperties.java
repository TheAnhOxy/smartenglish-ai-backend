package com.englishsmart.apigateway.config;

import jakarta.annotation.PostConstruct;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;

@Component
@ConfigurationProperties(prefix = "jwt")
@Data
public class JwtProperties {

    /**
     * Secret key for verifying JWT signatures (minimum 32 bytes / 256 bits).
     */
    private String secret;

    @PostConstruct
    public void validate() {
        if (secret == null || secret.trim().isEmpty()) {
            throw new IllegalStateException("JWT secret must not be blank in api-gateway");
        }
        if (secret.contains("CHANGE_ME")) {
            throw new IllegalStateException("JWT secret in api-gateway must be changed from placeholder 'CHANGE_ME'");
        }
        if (secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException("JWT secret in api-gateway must be at least 32 bytes (256 bits) for HMAC-SHA");
        }
    }
}
