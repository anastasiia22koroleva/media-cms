package mediacms.security;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

/**
 * Отзыв токенов в Redis.
 * <ul>
 *   <li>auth:revoked:{jti} - токен, отозванный при выходе; ключ живёт ровно до истечения токена;</li>
 *   <li>auth:token-version:{userId} - версия токенов пользователя: токен хранит версию на момент выдачи,
 *   смена роли увеличивает её (INCR), и все прежние токены пользователя сразу перестают приниматься.</li>
 * </ul>
 */
@Component
public class RevokedTokenStore {

    private static final String PREFIX = "auth:revoked:";
    private static final String VERSION_PREFIX = "auth:token-version:";

    private final StringRedisTemplate redis;
    private final Clock clock;

    public RevokedTokenStore(StringRedisTemplate redis, Clock clock) {
        this.redis = redis;
        this.clock = clock;
    }

    public void revoke(String tokenId, Instant expiresAt) {
        Duration left = Duration.between(clock.instant(), expiresAt);
        if (tokenId == null || left.isNegative() || left.isZero()) {
            return;
        }
        redis.opsForValue().set(PREFIX + tokenId, "1", left);
    }

    public boolean isRevoked(String tokenId) {
        return tokenId != null && Boolean.TRUE.equals(redis.hasKey(PREFIX + tokenId));
    }

    public long currentVersion(long userId) {
        String value = redis.opsForValue().get(VERSION_PREFIX + userId);
        return value == null ? 0 : Long.parseLong(value);
    }

    public void revokeAllForUser(long userId) {
        redis.opsForValue().increment(VERSION_PREFIX + userId);
    }
}
