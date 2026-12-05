package mediacms.content;

import mediacms.content.model.ContentType;

/** Контент удалён: публикуется внутри транзакции, слушатели обрабатывают его после commit. */
public record ContentDeletedEvent(long contentId, ContentType type) {
}
