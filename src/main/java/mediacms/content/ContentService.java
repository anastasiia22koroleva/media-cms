package mediacms.content;

import mediacms.common.NotFoundException;
import mediacms.common.PageResponse;
import mediacms.common.SortGuard;
import mediacms.config.CacheConfig;
import mediacms.content.dto.ArticleRequest;
import mediacms.content.dto.ArticleResponse;
import mediacms.content.dto.ContentResponse;
import mediacms.content.dto.ContentSummary;
import mediacms.content.dto.PodcastRequest;
import mediacms.content.dto.PodcastResponse;
import mediacms.content.dto.VideoRequest;
import mediacms.content.dto.VideoResponse;
import mediacms.content.model.Article;
import mediacms.content.model.Content;
import mediacms.content.model.ContentType;
import mediacms.content.model.Podcast;
import mediacms.content.model.Video;
import mediacms.content.repository.ArticleRepository;
import mediacms.content.repository.ContentRepository;
import mediacms.content.repository.PodcastRepository;
import mediacms.content.repository.VideoRepository;
import mediacms.security.AuthUser;
import mediacms.user.User;
import mediacms.user.UserRepository;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.CachePut;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.Set;

/**
 * CRUD контента. Карточка по id кэшируется в Redis (@Cacheable), после изменения кэш обновляется
 * (@CachePut), после удаления - очищается (@CacheEvict).
 */
@Service
public class ContentService {

    public static final Set<String> SORT_FIELDS = Set.of("id", "title", "createdAt", "updatedAt");

    private final ContentRepository contents;
    private final ArticleRepository articles;
    private final VideoRepository videos;
    private final PodcastRepository podcasts;
    private final UserRepository users;
    private final ContentMapper mapper;
    private final ContentPermissions permissions;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    public ContentService(ContentRepository contents, ArticleRepository articles, VideoRepository videos,
                          PodcastRepository podcasts, UserRepository users, ContentMapper mapper,
                          ContentPermissions permissions, ApplicationEventPublisher events, Clock clock) {
        this.contents = contents;
        this.articles = articles;
        this.videos = videos;
        this.podcasts = podcasts;
        this.users = users;
        this.mapper = mapper;
        this.permissions = permissions;
        this.events = events;
        this.clock = clock;
    }

    @Cacheable(cacheNames = CacheConfig.CONTENT_CACHE, key = "#id")
    @Transactional(readOnly = true)
    public ContentResponse getById(long id) {
        return mapper.toResponse(find(id, Content.class));
    }

    /** Список, новые сверху; type = null - все типы вместе. */
    @Transactional(readOnly = true)
    public PageResponse<ContentSummary> list(ContentType type, Pageable pageable) {
        SortGuard.allowOnly(pageable, SORT_FIELDS);
        Page<? extends Content> page;
        if (type == null) {
            page = contents.findAll(pageable);
        } else {
            page = switch (type) {
                case ARTICLE -> articles.findAll(pageable);
                case VIDEO -> videos.findAll(pageable);
                case PODCAST -> podcasts.findAll(pageable);
            };
        }
        return PageResponse.of(page.map(mapper::toSummary));
    }

    @Transactional
    public ArticleResponse createArticle(ArticleRequest request, AuthUser actor) {
        Article article = new Article(request.title(), creator(actor), request.text(),
                authorOrDefault(request.author(), actor.username()),
                publishedOrDefault(request.publishedAt(), clock.instant()));
        return mapper.toArticle(articles.saveAndFlush(article));
    }

    @Transactional
    public VideoResponse createVideo(VideoRequest request, AuthUser actor) {
        Video video = new Video(request.title(), creator(actor), request.url(), request.durationSeconds());
        return mapper.toVideo(videos.saveAndFlush(video));
    }

    @Transactional
    public PodcastResponse createPodcast(PodcastRequest request, AuthUser actor) {
        Podcast podcast = new Podcast(request.title(), creator(actor), request.audioUrl(),
                mapper.toDrafts(request.episodesOrEmpty()));
        return mapper.toPodcast(podcasts.saveAndFlush(podcast));
    }

    @CachePut(cacheNames = CacheConfig.CONTENT_CACHE, key = "#id")
    @Transactional
    public ArticleResponse updateArticle(long id, ArticleRequest request, AuthUser actor) {
        Article article = findModifiable(id, Article.class, actor);
        article.update(request.title(), request.text(),
                authorOrDefault(request.author(), article.getAuthor()),
                publishedOrDefault(request.publishedAt(), article.getPublishedAt()));
        return mapper.toArticle(articles.saveAndFlush(article));
    }

    @CachePut(cacheNames = CacheConfig.CONTENT_CACHE, key = "#id")
    @Transactional
    public VideoResponse updateVideo(long id, VideoRequest request, AuthUser actor) {
        Video video = findModifiable(id, Video.class, actor);
        video.update(request.title(), request.url(), request.durationSeconds());
        return mapper.toVideo(videos.saveAndFlush(video));
    }

    @CachePut(cacheNames = CacheConfig.CONTENT_CACHE, key = "#id")
    @Transactional
    public PodcastResponse updatePodcast(long id, PodcastRequest request, AuthUser actor) {
        Podcast podcast = findModifiable(id, Podcast.class, actor);
        podcast.update(request.title(), request.audioUrl(), mapper.toDrafts(request.episodesOrEmpty()));
        return mapper.toPodcast(podcasts.saveAndFlush(podcast));
    }

    /** expectedType = null - удалить контент любого типа (DELETE /api/content/{id}). */
    @CacheEvict(cacheNames = CacheConfig.CONTENT_CACHE, key = "#id")
    @Transactional
    public void delete(long id, ContentType expectedType, AuthUser actor) {
        Class<? extends Content> kind = expectedType == null ? Content.class : expectedType.entityClass();
        Content content = findModifiable(id, kind, actor);
        contents.delete(content);
        events.publishEvent(new ContentDeletedEvent(id, content.getType()));
    }

    private <T extends Content> T findModifiable(long id, Class<T> kind, AuthUser actor) {
        T content = find(id, kind);
        permissions.checkCanModify(content, actor);
        return content;
    }

    /** Контент другого типа с тем же id - тоже 404: /api/videos/5 не отдаёт статью 5. */
    private <T extends Content> T find(long id, Class<T> kind) {
        return contents.findById(id)
                .filter(kind::isInstance)
                .map(kind::cast)
                .orElseThrow(() -> NotFoundException.content(id));
    }

    private User creator(AuthUser actor) {
        return users.getReferenceById(actor.id());
    }

    private static String authorOrDefault(String author, String fallback) {
        return author == null || author.isBlank() ? fallback : author.trim();
    }

    private static Instant publishedOrDefault(Instant publishedAt, Instant fallback) {
        return publishedAt == null ? fallback : publishedAt;
    }
}
