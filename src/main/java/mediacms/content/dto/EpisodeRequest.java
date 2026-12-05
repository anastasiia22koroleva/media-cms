package mediacms.content.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record EpisodeRequest(
        @Schema(example = "Выпуск 1. Знакомство")
        @NotBlank(message = "укажите название эпизода")
        @Size(max = 200, message = "название не длиннее 200 символов")
        String title,

        @Schema(description = "Длительность в секундах", example = "1830")
        @NotNull(message = "укажите длительность эпизода")
        @Positive(message = "длительность больше нуля")
        @Max(value = 86_400, message = "длительность не больше суток")
        Integer durationSeconds) {
}
