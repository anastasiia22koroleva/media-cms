package mediacms.content.dto;

import mediacms.content.model.ContentType;

import java.time.Instant;

public record ArticleResponse(long id, ContentType type, String title, String text, String author,
                              Instant publishedAt, String createdBy, Instant createdAt, Instant updatedAt)
        implements ContentResponse {
}
