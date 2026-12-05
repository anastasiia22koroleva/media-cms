package mediacms.analytics;

import mediacms.content.model.ContentType;

public record PopularContent(int rank, long id, ContentType type, String title, String createdBy, long views) {
}
