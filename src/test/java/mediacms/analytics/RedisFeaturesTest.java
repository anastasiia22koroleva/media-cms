package mediacms.analytics;

import com.fasterxml.jackson.databind.JsonNode;
import mediacms.content.model.ContentType;
import mediacms.support.IntegrationTest;
import mediacms.user.Role;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import static org.assertj.core.api.Assertions.assertThat;

class RedisFeaturesTest extends IntegrationTest {

    @Autowired
    private ViewAnalytics analytics;

    private String editor;

    @BeforeEach
    void editor() {
        editor = tokenFor("editor", Role.EDITOR);
    }

    @Test
    void cardViewsAreCountedListsAreNot() throws Exception {
        long id = createArticle(editor, "Статья");
        getJson("/api/content", null, 200);
        getJson("/api/articles", null, 200);

        view("/api/articles/" + id, 2);
        view("/api/content/" + id, 1);

        JsonNode stats = getJson("/api/content/" + id + "/stats", null, 200);
        assertThat(stats.get("totalViews").asLong()).isEqualTo(3);
        assertThat(stats.get("viewsLastHour").asLong()).isEqualTo(3);
        assertThat(redis.opsForValue().get("views:total:" + id)).isEqualTo("3");
    }

    @Test
    void topTenRanksByViewsAndFiltersByType() throws Exception {
        long article = createArticle(editor, "Статья");
        long video = createVideo(editor, "Видео");
        long podcast = createPodcast(editor, "Подкаст", List.of("Эпизод"));
        view("/api/articles/" + article, 5);
        view("/api/videos/" + video, 3);
        view("/api/podcasts/" + podcast, 1);

        JsonNode hour = getJson("/api/content/popular", null, 200);
        assertThat(hour.findValuesAsText("title")).containsExactly("Статья", "Видео", "Подкаст");
        assertThat(hour.findValuesAsText("rank")).containsExactly("1", "2", "3");
        assertThat(hour.get(0).get("views").asLong()).isEqualTo(5);

        assertThat(getJson("/api/content/popular?limit=2", null, 200)).hasSize(2);
        assertThat(getJson("/api/content/popular?type=VIDEO", null, 200).findValuesAsText("title"))
                .containsExactly("Видео");
        assertThat(getJson("/api/content/popular?period=ALL_TIME", null, 200).findValuesAsText("title"))
                .containsExactly("Статья", "Видео", "Подкаст");
        JsonNode tooMany = getJson("/api/content/popular?limit=51", null, 400);
        assertThat(tooMany.get("errors").get("limit").asText()).isEqualTo("не больше 50");
        assertThat(getJson("/api/content/popular?period=WEEK", null, 400).get("detail").asText())
                .contains("LAST_HOUR, ALL_TIME");
    }

    @Test
    void emptyTopIsEmptyList() throws Exception {
        assertThat(getJson("/api/content/popular", null, 200)).isEmpty();
        assertThat(getJson("/api/content/popular?period=ALL_TIME&type=PODCAST", null, 200)).isEmpty();
    }

    @Test
    void deletedContentLeavesTopAndCounters() throws Exception {
        long article = createArticle(editor, "Статья");
        long video = createVideo(editor, "Видео");
        view("/api/articles/" + article, 2);
        view("/api/videos/" + video, 1);

        deleteAt("/api/articles/" + article, editor, 204);

        assertThat(getJson("/api/content/popular", null, 200).findValuesAsText("title")).containsExactly("Видео");
        assertThat(getJson("/api/content/popular?period=ALL_TIME", null, 200).findValuesAsText("title"))
                .containsExactly("Видео");
        assertThat(redis.hasKey("views:total:" + article)).isFalse();
        getJson("/api/content/" + article + "/stats", null, 404);
    }

    @Test
    void cardIsServedFromRedisCacheAndRefreshedOnUpdate() throws Exception {
        long id = createArticle(editor, "Исходный заголовок");
        getJson("/api/articles/" + id, null, 200);
        assertThat(redis.hasKey("cms:content::" + id)).isTrue();

        // меняем строку в Postgres в обход API: ответ всё равно из кэша
        jdbc.update("update content set title = 'Изменено в базе' where id = ?", id);
        assertThat(getJson("/api/articles/" + id, null, 200).get("title").asText()).isEqualTo("Исходный заголовок");

        putJson("/api/articles/" + id, editor, Map.of("title", "Через API", "text", "текст"), 200);
        assertThat(getJson("/api/articles/" + id, null, 200).get("title").asText()).isEqualTo("Через API");

        deleteAt("/api/articles/" + id, editor, 204);
        assertThat(redis.hasKey("cms:content::" + id)).isFalse();
    }

    @Test
    void cachedPolymorphicCardKeepsItsType() throws Exception {
        long podcast = createPodcast(editor, "Подкаст", List.of("Один", "Два"));
        getJson("/api/podcasts/" + podcast, null, 200);

        JsonNode cached = getJson("/api/podcasts/" + podcast, null, 200);
        assertThat(cached.get("type").asText()).isEqualTo("PODCAST");
        assertThat(cached.get("episodes")).hasSize(2);
        getJson("/api/videos/" + podcast, null, 404);
    }

    @Test
    void parallelViewsAreCountedAtomically() throws Exception {
        long id = createVideo(editor, "Видео");
        ExecutorService pool = Executors.newFixedThreadPool(8);
        try {
            List<Callable<Void>> tasks = new ArrayList<>();
            for (int i = 0; i < 200; i++) {
                tasks.add(() -> {
                    analytics.recordView(id, ContentType.VIDEO);
                    return null;
                });
            }
            for (var future : pool.invokeAll(tasks)) {
                future.get();
            }
        } finally {
            pool.shutdown();
        }

        assertThat(analytics.totalViews(id)).isEqualTo(200);
        assertThat(analytics.viewsLastHour(id)).isEqualTo(200);
    }

    @Test
    void dailyViewsCountTodayAndFillGaps() throws Exception {
        long id = createArticle(editor, "Статья");
        view("/api/articles/" + id, 4);

        JsonNode daily = getJson("/api/analytics/views/daily?days=3", editor, 200);

        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        assertThat(daily).hasSize(3);
        assertThat(daily.get(0).get("date").asText()).isEqualTo(today.toString());
        assertThat(daily.get(0).get("views").asLong()).isEqualTo(4);
        assertThat(daily.get(1).get("date").asText()).isEqualTo(today.minusDays(1).toString());
        assertThat(daily.get(1).get("views").asLong()).isZero();
        assertThat(redis.getExpire("views:day:" + today)).isPositive();
    }
}
