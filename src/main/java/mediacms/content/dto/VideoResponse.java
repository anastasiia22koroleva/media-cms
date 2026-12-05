package mediacms.content.dto;

import mediacms.content.model.ContentType;

import java.time.Instant;

public record VideoResponse(long id, ContentType type, String title, String url, int durationSeconds,
                            String createdBy, Instant createdAt, Instant updatedAt)
        implements ContentResponse {
}
