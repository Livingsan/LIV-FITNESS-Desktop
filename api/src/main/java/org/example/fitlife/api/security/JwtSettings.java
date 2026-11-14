package org.example.fitlife.api.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "fitlife.jwt")
public record JwtSettings(String secret, long lifetimeSeconds) {
    public JwtSettings {
        if (secret == null || secret.getBytes(java.nio.charset.StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException("FITLIFE_JWT_SECRET must contain at least 32 bytes.");
        }
        if (lifetimeSeconds < 60) {
            throw new IllegalStateException("FITLIFE_JWT_LIFETIME_SECONDS must be at least 60.");
        }
    }
}
