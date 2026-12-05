package mediacms.analytics;

import mediacms.common.NotFoundException;
import mediacms.content.model.Content;
import mediacms.content.model.ContentType;
import mediacms.content.repository.ContentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Рекомендации по популярности: рейтинг из Redis, заголовки и авторы - из Postgres одним запросом. */
@Service
public class PopularContentService {

    private final ViewAnalytics analytics;
    private final ContentRepository contents;

    public PopularContentService(ViewAnalytics analytics, ContentRepository contents) {
        this.analytics = analytics;
        this.contents = contents;
    }

    @Transactional(readOnly = true)
    public List<PopularContent> popular(ContentType type, PopularityPeriod period, int limit) {
        List<ViewScore> top = analytics.top(type, period, limit);
        if (top.isEmpty()) {
            return List.of();
        }
        Map<Long, Content> found = contents.findAllByIdIn(top.stream().map(ViewScore::contentId).toList())
                .stream()
                .collect(Collectors.toMap(Content::getId, Function.identity()));
        List<PopularContent> result = new ArrayList<>(top.size());
        for (ViewScore score : top) {
            Content content = found.get(score.contentId());
            if (content != null) {
                result.add(new PopularContent(result.size() + 1, content.getId(), content.getType(),
                        content.getTitle(), content.getCreatedBy().getUsername(), score.views()));
            }
        }
        return result;
    }

    @Transactional(readOnly = true)
    public ContentStats stats(long contentId) {
        if (!contents.existsById(contentId)) {
            throw NotFoundException.content(contentId);
        }
        return new ContentStats(contentId, analytics.totalViews(contentId), analytics.viewsLastHour(contentId));
    }
}
