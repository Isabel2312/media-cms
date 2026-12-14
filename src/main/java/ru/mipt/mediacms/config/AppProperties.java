package ru.mipt.mediacms.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

@Validated
@ConfigurationProperties(prefix = "app")
public record AppProperties(@NotNull Jwt jwt, @NotNull Admin admin) {

    public record Jwt(@NotBlank @Size(min = 32) String secret, @NotNull Duration ttl) {
    }

    public record Admin(@NotBlank String username, @NotBlank String password) {
    }
}
