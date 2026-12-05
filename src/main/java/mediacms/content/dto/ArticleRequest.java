package mediacms.content.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public record ArticleRequest(
        @Schema(example = "Как устроен звук в подкастах")
        @NotBlank(message = "укажите заголовок")
        @Size(max = 200, message = "заголовок не длиннее 200 символов")
        String title,

        @Schema(example = "Текст статьи...")
        @NotBlank(message = "укажите текст статьи")
        @Size(max = 100_000, message = "текст не длиннее 100 000 символов")
        String text,

        @Schema(description = "Автор статьи. Не указан: при создании - имя создателя, при изменении - прежний автор", example = "Анна Иванова")
        @Size(max = 100, message = "автор не длиннее 100 символов")
        String author,

        @Schema(description = "Дата публикации. Не указана: при создании - текущий момент, при изменении - прежняя дата", example = "2026-12-01T09:00:00Z")
        Instant publishedAt) {
}
