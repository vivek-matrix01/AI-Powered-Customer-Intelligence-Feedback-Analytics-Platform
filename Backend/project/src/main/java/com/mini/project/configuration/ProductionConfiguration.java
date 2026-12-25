package com.mini.project.configuration;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

@Component
@Profile("prod")
@RequiredArgsConstructor
public class ProductionConfiguration {
    private final Environment environment;

    @PostConstruct
    void validate() {
        requireSecret("jwt.secret", "JWT_SECRET");
        requireSecret("ai.service.token", "AI_SERVICE_TOKEN");
        requireAiEndpoint("ai.service.url");
        requireAiEndpoint("ai.service.chat-url");

        String frontend = environment.getRequiredProperty("app.frontend-url").trim();
        String origins = environment.getRequiredProperty("cors.allowed-origins");
        if (!isHttpsOrigin(frontend) || Arrays.stream(origins.split(",", -1))
                .map(String::trim).anyMatch(origin -> !isHttpsOrigin(origin))
                || Arrays.stream(origins.split(",")).map(String::trim).noneMatch(frontend::equals)) {
            throw new IllegalStateException("FRONTEND_URL must be an HTTPS origin listed in CORS_ALLOWED_ORIGINS.");
        }
    }

    private void requireSecret(String property, String variable) {
        String value = environment.getRequiredProperty(property);
        if (value.getBytes(StandardCharsets.UTF_8).length < 32 || value.chars().anyMatch(Character::isWhitespace)) {
            throw new IllegalStateException(variable + " must contain at least 32 bytes and no whitespace.");
        }
    }

    private void requireAiEndpoint(String property) {
        URI uri = URI.create(environment.getRequiredProperty(property));
        String host = uri.getHost();
        if (host == null || !("http".equals(uri.getScheme()) || "https".equals(uri.getScheme()))
                || uri.getUserInfo() != null || "localhost".equalsIgnoreCase(host)
                || "127.0.0.1".equals(host) || "[::1]".equals(host)) {
            throw new IllegalStateException("Set AI_SERVICE_ADDRESS or the AI endpoint overrides to the deployed Python service.");
        }
    }

    private static boolean isHttpsOrigin(String value) {
        try {
            URI uri = URI.create(value);
            return "https".equals(uri.getScheme()) && uri.getHost() != null && uri.getUserInfo() == null
                    && uri.getPath().isEmpty() && uri.getQuery() == null && uri.getFragment() == null;
        } catch (IllegalArgumentException error) {
            return false;
        }
    }
}
