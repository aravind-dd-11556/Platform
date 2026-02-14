package com.platform.dbfirewall.config;

import com.platform.security.ratelimit.RateLimitProvider;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;

/**
 * Configuration for default cache and rate limit providers
 * Provides a default RateLimitProvider bean based on Redis
 */
@Configuration
@RequiredArgsConstructor
@Slf4j
public class CacheProviderConfig {

    private final RedisTemplate<String, Object> redisTemplate;

    /**
     * Default rate limit provider using Redis
     * Wraps existing RedisTemplate for backward compatibility
     */
    @Bean
    @ConditionalOnProperty(name = "platform.cache.provider", havingValue = "redis", matchIfMissing = true)
    public RateLimitProvider redisRateLimitProvider() {
        log.info("Configuring default Redis rate limit provider");
        return new RedisRateLimitProviderAdapter(redisTemplate);
    }
}
