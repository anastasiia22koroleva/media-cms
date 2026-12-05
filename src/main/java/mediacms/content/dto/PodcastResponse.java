package mediacms.content.dto;

import mediacms.content.model.ContentType;

import java.time.Instant;
import java.util.List;

public record PodcastResponse(long id, ContentType type, String title, String audioUrl,
                              List<EpisodeResponse> episodes, String createdBy, Instant createdAt,
                              Instant updatedAt)
        implements ContentResponse {
}
