package mediacms.content;

import mediacms.content.model.ContentType;

/** Кто-то открыл карточку контента. Слушатель - аналитика просмотров. */
public record ContentViewedEvent(long contentId, ContentType type) {
}
