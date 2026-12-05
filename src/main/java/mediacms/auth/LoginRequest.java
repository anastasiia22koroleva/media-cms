package mediacms.auth;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

public record LoginRequest(
        @Schema(example = "anna") @NotBlank(message = "укажите имя пользователя") String username,
        @Schema(example = "secret-pass-1") @NotBlank(message = "укажите пароль") String password) {
}
