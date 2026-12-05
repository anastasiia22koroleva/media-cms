package mediacms.content.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.hibernate.validator.constraints.URL;

import java.util.List;

public record PodcastRequest(
        @Schema(example = "Разговоры о медиа")
        @NotBlank(message = "укажите заголовок")
        @Size(max = 200, message = "заголовок не длиннее 200 символов")
        String title,

        @Schema(example = "https://audio.example.com/media-talks.mp3")
        @NotBlank(message = "укажите URL аудиофайла")
        @URL(regexp = "^https?://.+", message = "нужна ссылка http:// или https://")
        @Size(max = 500, message = "URL не длиннее 500 символов")
        String audioUrl,

        @Schema(description = "Эпизоды по порядку: номер назначается по позиции в списке. "
                + "При обновлении список заменяется целиком")
        @Size(max = 500, message = "не больше 500 эпизодов")
        List<@Valid EpisodeRequest> episodes) {

    public List<EpisodeRequest> episodesOrEmpty() {
        return episodes == null ? List.of() : episodes;
    }
}
