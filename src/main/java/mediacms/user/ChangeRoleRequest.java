package mediacms.user;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

public record ChangeRoleRequest(
        @Schema(example = "EDITOR")
        @NotNull(message = "укажите роль: READER, EDITOR или ADMIN")
        Role role) {
}
