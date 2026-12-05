package mediacms.security;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

@Validated
@ConfigurationProperties(prefix = "app.jwt")
public record JwtProperties(
        @NotBlank(message = "задайте секрет подписи токенов в переменной JWT_SECRET")
        @Size(min = 32, message = "JWT_SECRET должен быть не короче 32 символов (HS256)")
        String secret,
        @NotBlank String issuer,
        @NotNull Duration ttl) {
}
