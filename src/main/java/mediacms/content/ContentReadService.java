package mediacms.content;

import mediacms.common.NotFoundException;
import mediacms.content.dto.ContentResponse;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

/**
 * Чтение карточки «для читателя»: берёт её через кэш ContentService и отмечает просмотр.
 * Отдельный бин, чтобы вызов getById шёл через прокси и @Cacheable срабатывал.
 */
@Service
public class ContentReadService {

    private final ContentService contentService;
    private final ApplicationEventPublisher events;

    public ContentReadService(ContentService contentService, ApplicationEventPublisher events) {
        this.contentService = contentService;
        this.events = events;
    }

    public <T extends ContentResponse> T read(long id, Class<T> kind) {
        ContentResponse content = contentService.getById(id);
        if (!kind.isInstance(content)) {
            throw NotFoundException.content(id);
        }
        events.publishEvent(new ContentViewedEvent(content.id(), content.type()));
        return kind.cast(content);
    }
}
