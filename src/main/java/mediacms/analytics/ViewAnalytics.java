package mediacms.analytics;

import mediacms.content.ContentDeletedEvent;
import mediacms.content.ContentViewedEvent;
import mediacms.content.model.ContentType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.RedisOperations;
import org.springframework.data.redis.core.SessionCallback;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ZSetOperations.TypedTuple;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionalEventListener;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

/**
 * Просмотры в Redis.
 * <pre>
 * views:total:{id}                 STRING  INCR - всего просмотров карточки
 * views:day:{yyyy-MM-dd}           STRING  INCR - просмотров всего контента за день (UTC)
 * popular:all-time:{scope}         ZSET    ZINCRBY - рейтинг за всё время
 * popular:5m:{scope}:{bucket}      ZSET    ZINCRBY - рейтинг за пятиминутную корзину, живёт чуть больше часа
 * </pre>
 * scope - all или тип контента (article, video, podcast): так топ по типу не нужно фильтровать
 * после выборки и в нём всегда до limit элементов.
 */
@Service
public class ViewAnalytics {

    private static final Logger log = LoggerFactory.getLogger(ViewAnalytics.class);
    static final Duration BUCKET = Duration.ofMinutes(5);
    static final int HOUR_BUCKETS = 12;
    private static final Duration BUCKET_TTL = BUCKET.multipliedBy(HOUR_BUCKETS + 1L);
    private static final Duration DAY_TTL = Duration.ofDays(90);
    private static final String ALL = "all";

    private final StringRedisTemplate redis;
    private final Clock clock;

    public ViewAnalytics(StringRedisTemplate redis, Clock clock) {
        this.redis = redis;
        this.clock = clock;
    }

    /** Сбой Redis не должен мешать читателю получить карточку: просмотр просто не засчитается. */
    @EventListener
    public void onViewed(ContentViewedEvent event) {
        try {
            recordView(event.contentId(), event.type());
        } catch (DataAccessException e) {
            log.warn("Просмотр {} не записан: {}", event.contentId(), e.getMessage());
        }
    }

    /** Чистим после commit: если удаление откатится, статистика останется на месте. */
    @TransactionalEventListener
    public void onDeleted(ContentDeletedEvent event) {
        forget(event.contentId(), event.type());
    }

    /** Все команды одним пакетом (pipeline): один обмен с Redis на просмотр. */
    public void recordView(long contentId, ContentType type) {
        String member = Long.toString(contentId);
        Instant now = clock.instant();
        long bucket = bucketOf(now);
        String dayKey = dayKey(LocalDate.ofInstant(now, ZoneOffset.UTC));
        redis.executePipelined(new SessionCallback<Object>() {
            @Override
            @SuppressWarnings("unchecked")
            public <K, V> Object execute(RedisOperations<K, V> operations) {
                RedisOperations<String, String> ops = (RedisOperations<String, String>) operations;
                ops.opsForValue().increment(totalKey(contentId));
                ops.opsForValue().increment(dayKey);
                ops.expire(dayKey, DAY_TTL);
                for (String scope : List.of(ALL, scope(type))) {
                    ops.opsForZSet().incrementScore(allTimeKey(scope), member, 1);
                    String bucketKey = bucketKey(scope, bucket);
                    ops.opsForZSet().incrementScore(bucketKey, member, 1);
                    ops.expire(bucketKey, BUCKET_TTL);
                }
                return null;
            }
        });
    }

    /**
     * Топ по просмотрам. За последний час - ZUNIONSTORE двенадцати корзин во временный ключ,
     * затем ZREVRANGE: ранжирование делает сам Redis.
     */
    public List<ViewScore> top(ContentType type, PopularityPeriod period, int limit) {
        String scope = type == null ? ALL : scope(type);
        String key = period == PopularityPeriod.ALL_TIME ? allTimeKey(scope) : lastHourUnion(scope);
        Set<TypedTuple<String>> tuples = redis.opsForZSet().reverseRangeWithScores(key, 0, limit - 1L);
        List<ViewScore> result = new ArrayList<>();
        if (tuples != null) {
            for (TypedTuple<String> tuple : tuples) {
                long views = tuple.getScore() == null ? 0 : tuple.getScore().longValue();
                result.add(new ViewScore(Long.parseLong(Objects.requireNonNull(tuple.getValue())), views));
            }
        }
        return result;
    }

    public long totalViews(long contentId) {
        String value = redis.opsForValue().get(totalKey(contentId));
        return value == null ? 0 : Long.parseLong(value);
    }

    /** Сумма ZSCORE по двенадцати корзинам, одним пакетом. */
    public long viewsLastHour(long contentId) {
        String member = Long.toString(contentId);
        List<String> keys = lastHourKeys(ALL);
        List<Object> scores = redis.executePipelined(new SessionCallback<Object>() {
            @Override
            @SuppressWarnings("unchecked")
            public <K, V> Object execute(RedisOperations<K, V> operations) {
                RedisOperations<String, String> ops = (RedisOperations<String, String>) operations;
                for (String key : keys) {
                    ops.opsForZSet().score(key, member);
                }
                return null;
            }
        });
        long sum = 0;
        for (Object score : scores) {
            sum += score == null ? 0 : ((Number) score).longValue();
        }
        return sum;
    }

    /** Просмотры по дням, от сегодняшнего назад; дни без просмотров - с нулём. */
    public List<DailyViews> dailyViews(int days) {
        LocalDate today = LocalDate.ofInstant(clock.instant(), ZoneOffset.UTC);
        List<LocalDate> dates = new ArrayList<>(days);
        List<String> keys = new ArrayList<>(days);
        for (int i = 0; i < days; i++) {
            LocalDate date = today.minusDays(i);
            dates.add(date);
            keys.add(dayKey(date));
        }
        List<String> values = redis.opsForValue().multiGet(keys);
        List<DailyViews> result = new ArrayList<>(days);
        for (int i = 0; i < days; i++) {
            String value = values == null ? null : values.get(i);
            result.add(new DailyViews(dates.get(i), value == null ? 0 : Long.parseLong(value)));
        }
        return result;
    }

    /** Убирает удалённый контент из счётчиков и рейтингов, чтобы он не всплывал в топе. */
    public void forget(long contentId, ContentType type) {
        String member = Long.toString(contentId);
        redis.delete(totalKey(contentId));
        for (String scope : List.of(ALL, scope(type))) {
            redis.opsForZSet().remove(allTimeKey(scope), member);
            for (String key : lastHourKeys(scope)) {
                redis.opsForZSet().remove(key, member);
            }
        }
    }

    private String lastHourUnion(String scope) {
        List<String> keys = lastHourKeys(scope);
        String destination = "popular:last-hour:" + scope + ":" + bucketOf(clock.instant());
        redis.opsForZSet().unionAndStore(keys.get(0), keys.subList(1, keys.size()), destination);
        redis.expire(destination, Duration.ofSeconds(30));
        return destination;
    }

    private List<String> lastHourKeys(String scope) {
        long current = bucketOf(clock.instant());
        List<String> keys = new ArrayList<>(HOUR_BUCKETS);
        for (int i = 0; i < HOUR_BUCKETS; i++) {
            keys.add(bucketKey(scope, current - i));
        }
        return keys;
    }

    static long bucketOf(Instant instant) {
        return instant.getEpochSecond() / BUCKET.toSeconds();
    }

    static String totalKey(long contentId) {
        return "views:total:" + contentId;
    }

    static String dayKey(LocalDate date) {
        return "views:day:" + date;
    }

    static String allTimeKey(String scope) {
        return "popular:all-time:" + scope;
    }

    static String bucketKey(String scope, long bucket) {
        return "popular:5m:" + scope + ":" + bucket;
    }

    static String scope(ContentType type) {
        return type.name().toLowerCase(Locale.ROOT);
    }
}
