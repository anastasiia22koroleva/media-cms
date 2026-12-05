package mediacms.content.dto;

import mediacms.content.model.ContentType;

import java.time.Instant;

/** Строка списка: без текста статьи и эпизодов, чтобы списки были лёгкими. */
public record ContentSummary(long id, ContentType type, String title, String createdBy, Instant createdAt) {
}
