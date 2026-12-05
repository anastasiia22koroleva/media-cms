package mediacms.analytics;

import mediacms.content.model.ContentType;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class ViewAnalyticsKeysTest {

    @Test
    void fiveMinuteBuckets() {
        Instant start = Instant.parse("2026-12-05T12:00:00Z");

        assertThat(ViewAnalytics.bucketOf(start.plusSeconds(299))).isEqualTo(ViewAnalytics.bucketOf(start));
        assertThat(ViewAnalytics.bucketOf(start.plusSeconds(300))).isEqualTo(ViewAnalytics.bucketOf(start) + 1);
        assertThat(ViewAnalytics.HOUR_BUCKETS * ViewAnalytics.BUCKET.toMinutes()).isEqualTo(60);
    }

    @Test
    void keyNames() {
        assertThat(ViewAnalytics.totalKey(5)).isEqualTo("views:total:5");
        assertThat(ViewAnalytics.dayKey(LocalDate.of(2026, 12, 5))).isEqualTo("views:day:2026-12-05");
        assertThat(ViewAnalytics.allTimeKey(ViewAnalytics.scope(ContentType.PODCAST)))
                .isEqualTo("popular:all-time:podcast");
        assertThat(ViewAnalytics.bucketKey("all", 7)).isEqualTo("popular:5m:all:7");
    }
}
