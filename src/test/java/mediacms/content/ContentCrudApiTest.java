package mediacms.content;

import com.fasterxml.jackson.databind.JsonNode;
import mediacms.support.IntegrationTest;
import mediacms.user.Role;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

class ContentCrudApiTest extends IntegrationTest {

    private String editor;

    @BeforeEach
    void editor() {
        editor = tokenFor("editor", Role.EDITOR);
    }

    @Test
    void articleCrud() throws Exception {
        var created = perform(post("/api/articles"), editor, Map.of(
                "title", "Звук в подкастах",
                "text", "Про микрофоны",
                "author", "Анна Иванова",
                "publishedAt", "2026-12-01T09:00:00Z"), 201);
        JsonNode article = json(created);
        long id = article.get("id").asLong();
        assertThat(created.getResponse().getHeader("Location")).isEqualTo("/api/articles/" + id);
        assertThat(article.get("type").asText()).isEqualTo("ARTICLE");
        assertThat(article.get("author").asText()).isEqualTo("Анна Иванова");
        assertThat(article.get("publishedAt").asText()).isEqualTo("2026-12-01T09:00:00Z");
        assertThat(article.get("createdBy").asText()).isEqualTo("editor");

        JsonNode read = getJson("/api/articles/" + id, null, 200);
        assertThat(read.get("text").asText()).isEqualTo("Про микрофоны");

        JsonNode updated = putJson("/api/articles/" + id, editor,
                Map.of("title", "Звук в подкастах, часть 2", "text", "Про сведение"), 200);
        assertThat(updated.get("title").asText()).isEqualTo("Звук в подкастах, часть 2");
        assertThat(updated.get("author").asText()).as("автор без изменений").isEqualTo("Анна Иванова");
        assertThat(updated.get("publishedAt").asText()).isEqualTo("2026-12-01T09:00:00Z");
        assertThat(Instant.parse(updated.get("updatedAt").asText()))
                .isAfter(Instant.parse(updated.get("createdAt").asText()));

        deleteAt("/api/articles/" + id, editor, 204);
        getJson("/api/articles/" + id, null, 404);
    }

    @Test
    void articleDefaultsAuthorAndPublicationDate() throws Exception {
        JsonNode article = postJson("/api/articles", editor, Map.of("title", "Без автора", "text", "текст"), 201);

        assertThat(article.get("author").asText()).isEqualTo("editor");
        Instant published = Instant.parse(article.get("publishedAt").asText());
        assertThat(Duration.between(published, Instant.now()).abs()).isLessThan(Duration.ofMinutes(1));
    }

    @Test
    void videoCrud() throws Exception {
        long id = createVideo(editor, "Экскурсия");

        JsonNode video = getJson("/api/videos/" + id, null, 200);
        assertThat(video.get("type").asText()).isEqualTo("VIDEO");
        assertThat(video.get("url").asText()).isEqualTo("https://video.example.com/v.mp4");
        assertThat(video.get("durationSeconds").asInt()).isEqualTo(120);

        JsonNode updated = putJson("/api/videos/" + id, editor, Map.of(
                "title", "Экскурсия 2", "url", "https://video.example.com/v2.mp4", "durationSeconds", 300), 200);
        assertThat(updated.get("durationSeconds").asInt()).isEqualTo(300);

        deleteAt("/api/videos/" + id, editor, 204);
        getJson("/api/videos/" + id, null, 404);
    }

    @Test
    void podcastEpisodesAreNumberedAndReplaced() throws Exception {
        long id = createPodcast(editor, "Разговоры", List.of("Первый", "Второй"));
        assertThat(episodeTitles(getJson("/api/podcasts/" + id, null, 200)))
                .containsExactly("1. Первый", "2. Второй");

        JsonNode grown = putJson("/api/podcasts/" + id, editor, podcast("Разговоры", "Первый*", "Второй", "Третий", "Четвёртый"), 200);
        assertThat(episodeTitles(grown)).containsExactly("1. Первый*", "2. Второй", "3. Третий", "4. Четвёртый");

        JsonNode shrunk = putJson("/api/podcasts/" + id, editor, podcast("Разговоры", "Только один"), 200);
        assertThat(episodeTitles(shrunk)).containsExactly("1. Только один");
        assertThat(jdbc.queryForObject("select count(*) from podcast_episode", Integer.class)).isEqualTo(1);

        JsonNode noEpisodes = putJson("/api/podcasts/" + id, editor,
                Map.of("title", "Разговоры", "audioUrl", "https://audio.example.com/p.mp3"), 200);
        assertThat(noEpisodes.get("episodes")).isEmpty();

        deleteAt("/api/content/" + id, editor, 204);
        getJson("/api/podcasts/" + id, null, 404);
    }

    @Test
    void genericEndpointReturnsAnyTypeButTypedEndpointsCheckType() throws Exception {
        long article = createArticle(editor, "Статья");
        long video = createVideo(editor, "Видео");

        assertThat(getJson("/api/content/" + article, null, 200).get("type").asText()).isEqualTo("ARTICLE");
        assertThat(getJson("/api/content/" + video, null, 200).get("type").asText()).isEqualTo("VIDEO");
        getJson("/api/videos/" + article, null, 404);
        getJson("/api/podcasts/" + video, null, 404);
        putJson("/api/videos/" + article, editor, Map.of(
                "title", "x", "url", "https://video.example.com/x.mp4", "durationSeconds", 1), 404);
        deleteAt("/api/videos/" + article, editor, 404);
    }

    @Test
    void listsAreNewestFirstAndPaged() throws Exception {
        createArticle(editor, "Первая");
        createVideo(editor, "Второе");
        createPodcast(editor, "Третий", List.of());

        JsonNode all = getJson("/api/content", null, 200);
        assertThat(all.get("totalElements").asLong()).isEqualTo(3);
        assertThat(all.get("items").findValuesAsText("title")).containsExactly("Третий", "Второе", "Первая");

        JsonNode page = getJson("/api/content?size=1&page=1", null, 200);
        assertThat(page.get("totalPages").asInt()).isEqualTo(3);
        assertThat(page.get("items").get(0).get("title").asText()).isEqualTo("Второе");

        assertThat(getJson("/api/content?type=VIDEO", null, 200).get("items").findValuesAsText("title"))
                .containsExactly("Второе");
        assertThat(getJson("/api/articles", null, 200).get("items").findValuesAsText("title"))
                .containsExactly("Первая");
        assertThat(getJson("/api/videos", null, 200).get("totalElements").asLong()).isEqualTo(1);
        assertThat(getJson("/api/podcasts", null, 200).get("totalElements").asLong()).isEqualTo(1);
    }

    @Test
    void invalidRequestsGiveFieldErrors() throws Exception {
        JsonNode video = postJson("/api/videos", editor,
                Map.of("title", " ", "url", "ftp://example.com/v", "durationSeconds", -1), 400);
        assertThat(video.get("errors").has("title")).isTrue();
        assertThat(video.get("errors").get("url").asText()).contains("http");
        assertThat(video.get("errors").has("durationSeconds")).isTrue();

        JsonNode podcast = postJson("/api/podcasts", editor, Map.of(
                "title", "П", "audioUrl", "https://audio.example.com/p.mp3",
                "episodes", List.of(Map.of("title", "", "durationSeconds", 10))), 400);
        assertThat(podcast.get("errors").has("episodes[0].title")).isTrue();

        JsonNode notJson = postJson("/api/articles", editor, "{not json", 400);
        assertThat(notJson.get("detail").asText()).contains("JSON");
        assertThat(getJson("/api/content/abc", null, 400).get("detail").asText())
                .contains("«id»").contains("целое число");
        assertThat(getJson("/api/content?type=AUDIOBOOK", null, 400).get("detail").asText())
                .contains("ARTICLE, VIDEO, PODCAST");
    }

    @Test
    void sortingIsLimitedToSafeFields() throws Exception {
        createArticle(editor, "Б");
        createArticle(editor, "А");
        createArticle(editor, "В");

        assertThat(getJson("/api/content?sort=title,asc", null, 200).get("items").findValuesAsText("title"))
                .containsExactly("А", "Б", "В");
        for (String sort : List.of("type", "createdBy.passwordHash", "text", "password")) {
            JsonNode problem = getJson("/api/content?sort=" + sort, null, 400);
            assertThat(problem.get("detail").asText()).as(sort).contains("createdAt");
        }
    }

    @Test
    void missingContentIsNotFound() throws Exception {
        getJson("/api/content/999", null, 404);
        putJson("/api/articles/999", editor, Map.of("title", "x", "text", "y"), 404);
        deleteAt("/api/content/999", editor, 404);
    }

    private static Map<String, Object> podcast(String title, String... episodes) {
        return Map.of("title", title, "audioUrl", "https://audio.example.com/p.mp3",
                "episodes", Arrays.stream(episodes).map(e -> Map.of("title", e, "durationSeconds", 60)).toList());
    }

    private static List<String> episodeTitles(JsonNode podcast) {
        List<String> result = new ArrayList<>();
        podcast.get("episodes").forEach(e -> result.add(e.get("number").asInt() + ". " + e.get("title").asText()));
        return result;
    }
}
