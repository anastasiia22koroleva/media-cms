package mediacms.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import mediacms.content.dto.ContentResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.cache.RedisCacheManagerBuilderCustomizer;
import org.springframework.cache.annotation.CachingConfigurer;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.interceptor.CacheErrorHandler;
import org.springframework.cache.interceptor.LoggingCacheErrorHandler;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.serializer.Jackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext.SerializationPair;

import java.time.Duration;

@Configuration(proxyBeanMethods = false)
@EnableCaching
public class CacheConfig implements CachingConfigurer {

    public static final String CONTENT_CACHE = "content";

    /**
     * Кэш карточек контента в Redis: ключ cms:content::{id}, значение - JSON карточки.
     * transactionAware: запись и очистка кэша происходят только после commit транзакции.
     */
    @Bean
    public RedisCacheManagerBuilderCustomizer contentCache(ObjectMapper objectMapper,
                                                          @Value("${app.cache.content-ttl}") Duration ttl) {
        var serializer = new Jackson2JsonRedisSerializer<>(objectMapper.copy(), ContentResponse.class);
        RedisCacheConfiguration config = RedisCacheConfiguration.defaultCacheConfig()
                .prefixCacheNameWith("cms:")
                .entryTtl(ttl)
                .disableCachingNullValues()
                .serializeValuesWith(SerializationPair.fromSerializer(serializer));
        return builder -> builder.withCacheConfiguration(CONTENT_CACHE, config).transactionAware();
    }

    /** Если Redis недоступен, ошибка кэша пишется в лог, а данные читаются из Postgres. */
    @Override
    public CacheErrorHandler errorHandler() {
        return new LoggingCacheErrorHandler();
    }
}
