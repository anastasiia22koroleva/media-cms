package mediacms.content.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.hibernate.validator.constraints.URL;

public record VideoRequest(
        @Schema(example = "Обзор студии")
        @NotBlank(message = "укажите заголовок")
        @Size(max = 200, message = "заголовок не длиннее 200 символов")
        String title,

        @Schema(example = "https://video.example.com/studio.mp4")
        @NotBlank(message = "укажите URL видео")
        @URL(regexp = "^https?://.+", message = "нужна ссылка http:// или https://")
        @Size(max = 500, message = "URL не длиннее 500 символов")
        String url,

        @Schema(description = "Длительность в секундах", example = "754")
        @NotNull(message = "укажите длительность")
        @Positive(message = "длительность больше нуля")
        @Max(value = 86_400, message = "длительность не больше суток")
        Integer durationSeconds) {
}
