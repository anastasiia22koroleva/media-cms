package mediacms.content;

import mediacms.content.dto.ArticleResponse;
import mediacms.content.dto.ContentResponse;
import mediacms.content.dto.ContentSummary;
import mediacms.content.dto.EpisodeRequest;
import mediacms.content.dto.EpisodeResponse;
import mediacms.content.dto.PodcastResponse;
import mediacms.content.dto.VideoResponse;
import mediacms.content.model.Article;
import mediacms.content.model.Content;
import mediacms.content.model.ContentType;
import mediacms.content.model.EpisodeDraft;
import mediacms.content.model.Podcast;
import mediacms.content.model.Video;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class ContentMapper {

    public ContentResponse toResponse(Content content) {
        if (content instanceof Article article) {
            return toArticle(article);
        }
        if (content instanceof Video video) {
            return toVideo(video);
        }
        if (content instanceof Podcast podcast) {
            return toPodcast(podcast);
        }
        throw new IllegalArgumentException("Неизвестный тип контента: " + content.getClass().getName());
    }

    public ArticleResponse toArticle(Article a) {
        return new ArticleResponse(a.getId(), ContentType.ARTICLE, a.getTitle(), a.getText(), a.getAuthor(),
                a.getPublishedAt(), a.getCreatedBy().getUsername(), a.getCreatedAt(), a.getUpdatedAt());
    }

    public VideoResponse toVideo(Video v) {
        return new VideoResponse(v.getId(), ContentType.VIDEO, v.getTitle(), v.getUrl(), v.getDurationSeconds(),
                v.getCreatedBy().getUsername(), v.getCreatedAt(), v.getUpdatedAt());
    }

    public PodcastResponse toPodcast(Podcast p) {
        List<EpisodeResponse> episodes = p.getEpisodes().stream()
                .map(e -> new EpisodeResponse(e.getNumber(), e.getTitle(), e.getDurationSeconds()))
                .toList();
        return new PodcastResponse(p.getId(), ContentType.PODCAST, p.getTitle(), p.getAudioUrl(), episodes,
                p.getCreatedBy().getUsername(), p.getCreatedAt(), p.getUpdatedAt());
    }

    public ContentSummary toSummary(Content c) {
        return new ContentSummary(c.getId(), c.getType(), c.getTitle(), c.getCreatedBy().getUsername(),
                c.getCreatedAt());
    }

    public List<EpisodeDraft> toDrafts(List<EpisodeRequest> episodes) {
        return episodes.stream().map(e -> new EpisodeDraft(e.title(), e.durationSeconds())).toList();
    }
}
