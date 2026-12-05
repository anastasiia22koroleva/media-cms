package mediacms.content.dto;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import io.swagger.v3.oas.annotations.media.DiscriminatorMapping;
import io.swagger.v3.oas.annotations.media.Schema;
import mediacms.content.model.ContentType;

import java.time.Instant;

/**
 * Карточка контента любого типа. Поле type определяет конкретный формат:
 * по нему же Jackson восстанавливает нужный класс, когда карточка читается из кэша Redis.
 */
@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, include = JsonTypeInfo.As.EXISTING_PROPERTY,
        property = "type", visible = true)
@JsonSubTypes({
        @JsonSubTypes.Type(value = ArticleResponse.class, name = "ARTICLE"),
        @JsonSubTypes.Type(value = VideoResponse.class, name = "VIDEO"),
        @JsonSubTypes.Type(value = PodcastResponse.class, name = "PODCAST")
})
@Schema(oneOf = {ArticleResponse.class, VideoResponse.class, PodcastResponse.class},
        discriminatorProperty = "type",
        discriminatorMapping = {
                @DiscriminatorMapping(value = "ARTICLE", schema = ArticleResponse.class),
                @DiscriminatorMapping(value = "VIDEO", schema = VideoResponse.class),
                @DiscriminatorMapping(value = "PODCAST", schema = PodcastResponse.class)
        })
public sealed interface ContentResponse permits ArticleResponse, VideoResponse, PodcastResponse {

    long id();

    ContentType type();

    String title();

    String createdBy();

    Instant createdAt();

    Instant updatedAt();
}
