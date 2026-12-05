package mediacms.content.model;

import mediacms.user.Role;
import mediacms.user.User;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PodcastTest {

    private final User owner = new User("owner", "hash", Role.EDITOR);

    @Test
    void episodesAreNumberedInOrder() {
        Podcast podcast = new Podcast("П", owner, "https://a.example.com/p.mp3",
                List.of(new EpisodeDraft("Первый", 60), new EpisodeDraft("Второй", 90)));

        assertThat(podcast.getEpisodes()).extracting(Episode::getNumber).containsExactly(1, 2);
        assertThat(podcast.getEpisodes()).extracting(Episode::getTitle).containsExactly("Первый", "Второй");
        assertThat(podcast.getType()).isEqualTo(ContentType.PODCAST);
    }

    @Test
    void updateKeepsExistingEpisodeObjects() {
        Podcast podcast = new Podcast("П", owner, "https://a.example.com/p.mp3",
                List.of(new EpisodeDraft("Первый", 60), new EpisodeDraft("Второй", 90)));
        Episode first = podcast.getEpisodes().get(0);

        podcast.update("П2", "https://a.example.com/p2.mp3",
                List.of(new EpisodeDraft("Первый, исправленный", 61), new EpisodeDraft("Второй", 90),
                        new EpisodeDraft("Третий", 120)));

        assertThat(podcast.getEpisodes().get(0)).isSameAs(first);
        assertThat(first.getTitle()).isEqualTo("Первый, исправленный");
        assertThat(first.getDurationSeconds()).isEqualTo(61);
        assertThat(podcast.getEpisodes()).extracting(Episode::getNumber).containsExactly(1, 2, 3);
        assertThat(podcast.getTitle()).isEqualTo("П2");
        assertThat(podcast.getAudioUrl()).isEqualTo("https://a.example.com/p2.mp3");
    }

    @Test
    void shorterListRemovesEpisodesFromTheEnd() {
        Podcast podcast = new Podcast("П", owner, "https://a.example.com/p.mp3",
                List.of(new EpisodeDraft("1", 1), new EpisodeDraft("2", 2), new EpisodeDraft("3", 3)));

        podcast.update("П", "https://a.example.com/p.mp3", List.of(new EpisodeDraft("1", 1)));

        assertThat(podcast.getEpisodes()).extracting(Episode::getTitle).containsExactly("1");
    }

    @Test
    void episodesAreReadOnlyFromOutside() {
        Podcast podcast = new Podcast("П", owner, "https://a.example.com/p.mp3", List.of());

        assertThatThrownBy(() -> podcast.getEpisodes().clear()).isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void contentTypeKnowsEntityClass() {
        assertThat(ContentType.ARTICLE.entityClass()).isEqualTo(Article.class);
        assertThat(ContentType.VIDEO.entityClass()).isEqualTo(Video.class);
        assertThat(ContentType.PODCAST.entityClass()).isEqualTo(Podcast.class);
    }
}
