package com.claimwise.security;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@ConfigurationProperties(prefix = "claimwise.security")
@Validated
public record SecurityProperties(@NotNull Jwt jwt, @NotBlank String allowedOrigins) {

    public List<String> allowedOriginList() {
        return Arrays.stream(allowedOrigins.split(","))
                .map(String::trim)
                .filter(origin -> !origin.isEmpty())
                .toList();
    }

    public record Jwt(
            @NotBlank String secret,
            @NotNull Duration expiration,
            @NotBlank String cookieName,
            boolean cookieSecure
    ) {
    }
}
