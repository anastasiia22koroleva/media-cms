package mediacms.auth;

import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.nio.charset.StandardCharsets;

public record RegisterRequest(
        @Schema(example = "anna")
        @NotBlank(message = "укажите имя пользователя")
        @Pattern(regexp = "[A-Za-z0-9_.-]{3,32}", message = "имя: 3-32 символа, латиница, цифры, _ . -")
        String username,
        @Schema(example = "secret-pass-1")
        @NotBlank(message = "укажите пароль")
        @Size(min = 8, message = "пароль не короче 8 символов")
        String password) {

    /** BCrypt учитывает только первые 72 байта пароля. */
    @JsonIgnore
    @AssertTrue(message = "пароль не длиннее 72 байт (около 36 букв кириллицы)")
    public boolean isPasswordWithinLimit() {
        return password == null || password.getBytes(StandardCharsets.UTF_8).length <= 72;
    }
}
