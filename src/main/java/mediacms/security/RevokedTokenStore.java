package mediacms.security;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

/**
 * Отозванные при выходе токены: ключ auth:revoked:{jti} живёт в Redis ровно до истечения токена,
 * потом Redis удаляет его сам.
 */
@Component
public class RevokedTokenStore {

    private static final String PREFIX = "auth:revoked:";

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
}
