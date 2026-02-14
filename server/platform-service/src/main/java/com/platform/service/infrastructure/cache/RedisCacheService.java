package com.platform.service.infrastructure.cache;

import com.fasterxml.jackson.annotation.JsonTypeInfo;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.jsontype.impl.LaissezFaireSubTypeValidator;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.platform.security.ratelimit.RateLimitDecision;
import com.platform.security.ratelimit.RateLimitProvider;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.connection.RedisStandaloneConfiguration;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.StringRedisSerializer;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.concurrent.TimeUnit;

/**
 * Redis implementation of CacheService and RateLimitProvider
 * Supports Redis (on-premise), AWS ElastiCache, GCP Memorystore, Azure Cache (all use Redis protocol)
 *
 * Configuration keys:
 * - host: Redis server host (default: localhost)
 * - port: Redis server port (default: 6379)
 * - password: Redis password (optional)
 * - database: Redis database index (default: 0)
 */
@Slf4j
public class RedisCacheService implements CacheService, RateLimitProvider {

    private final RedisTemplate<String, Object> redisTemplate;
    private final LettuceConnectionFactory connectionFactory;
    private final String providerType;

    private static final String TOKEN_BUCKET_SCRIPT = """
        local key = KEYS[1]
        local capacity = tonumber(ARGV[1])
        local refillRate = tonumber(ARGV[2])
        local now = tonumber(ARGV[3])
        local ttl = math.ceil(capacity / refillRate) + 1

        local bucket = redis.call('hmget', key, 'tokens', 'last_refill')
        local tokens = tonumber(bucket[1])
        local lastRefill = tonumber(bucket[2])

        if tokens == nil then
            tokens = capacity
            lastRefill = now
        end

        local elapsed = (now - lastRefill) / 1000.0
        local newTokens = math.min(capacity, tokens + (elapsed * refillRate))

        local allowed = 0
        if newTokens >= 1 then
            newTokens = newTokens - 1
            allowed = 1
        end

        redis.call('hmset', key, 'tokens', newTokens, 'last_refill', now)
        redis.call('expire', key, ttl)

        return {allowed, math.floor(newTokens), ttl}
        """;

    public RedisCacheService(Map<String, Object> providerConfig) {
        this.providerType = determineProviderType(providerConfig);
        this.connectionFactory = createConnectionFactory(providerConfig);
        this.redisTemplate = createRedisTemplate(connectionFactory);
        log.info("Initialized RedisCacheService for provider: {}", providerType);
    }

    @Override
    public void put(String cacheName, String key, Object value, Duration ttl) {
        try {
            String fullKey = buildKey(cacheName, key);
            redisTemplate.opsForValue().set(fullKey, value, ttl.toMillis(), TimeUnit.MILLISECONDS);
            log.debug("Cache put: {} (TTL: {})", fullKey, ttl);
        } catch (Exception e) {
            log.error("Failed to put cache entry: {}:{}", cacheName, key, e);
            throw new RuntimeException("Cache put failed", e);
        }
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T> T get(String cacheName, String key, Class<T> type) {
        try {
            String fullKey = buildKey(cacheName, key);
            Object value = redisTemplate.opsForValue().get(fullKey);
            if (value == null) {
                log.debug("Cache miss: {}", fullKey);
                return null;
            }
            log.debug("Cache hit: {}", fullKey);
            return (T) value;
        } catch (Exception e) {
            log.error("Failed to get cache entry: {}:{}", cacheName, key, e);
            return null; // Fail-open for cache reads
        }
    }

    @Override
    public void evict(String cacheName, String key) {
        try {
            String fullKey = buildKey(cacheName, key);
            Boolean deleted = redisTemplate.delete(fullKey);
            log.debug("Cache evict: {} (deleted: {})", fullKey, deleted);
        } catch (Exception e) {
            log.error("Failed to evict cache entry: {}:{}", cacheName, key, e);
        }
    }

    @Override
    public void evictCache(String cacheName) {
        try {
            String pattern = cacheName + "::*";
            Set<String> keys = redisTemplate.keys(pattern);
            if (keys != null && !keys.isEmpty()) {
                Long deleted = redisTemplate.delete(keys);
                log.info("Evicted cache {}: {} keys deleted", cacheName, deleted);
            }
        } catch (Exception e) {
            log.error("Failed to evict cache: {}", cacheName, e);
        }
    }

    @Override
    public void evictAll() {
        try {
            connectionFactory.getConnection().serverCommands().flushDb();
            log.info("Evicted all caches (FLUSHDB)");
        } catch (Exception e) {
            log.error("Failed to evict all caches", e);
        }
    }

    @Override
    public CacheStatistics getStatistics(String cacheName) {
        try {
            String pattern = cacheName + "::*";
            Set<String> keys = redisTemplate.keys(pattern);
            long size = keys != null ? keys.size() : 0;

            // Get Redis memory info
            Properties info = connectionFactory.getConnection().serverCommands().info("memory");
            String memoryUsed = info != null ? info.getProperty("used_memory") : "0";
            long memoryBytes = Long.parseLong(memoryUsed);

            return CacheStatistics.builderWithRatio()
                    .hits(0) // Redis doesn't track hits/misses per cache
                    .misses(0)
                    .size(size)
                    .memoryUsedBytes(memoryBytes)
                    .providerInfo(providerType + " (Redis protocol)")
                    .build();
        } catch (Exception e) {
            log.error("Failed to get cache statistics for: {}", cacheName, e);
            return CacheStatistics.builderWithRatio()
                    .hits(0)
                    .misses(0)
                    .size(0)
                    .providerInfo(providerType + " (error: " + e.getMessage() + ")")
                    .build();
        }
    }

    @Override
    public String getProviderType() {
        return providerType;
    }

    @Override
    public RateLimitDecision checkLimit(String key, int capacity, double refillRate) {
        try {
            DefaultRedisScript<List> script = new DefaultRedisScript<>(TOKEN_BUCKET_SCRIPT, List.class);
            @SuppressWarnings("unchecked")
            List<Long> result = redisTemplate.execute(script,
                    List.of(key),
                    String.valueOf(capacity),
                    String.valueOf(refillRate),
                    String.valueOf(System.currentTimeMillis()));

            if (result == null || result.size() < 3) {
                log.warn("Invalid Lua script result, allowing request");
                return RateLimitDecision.allowed(capacity, capacity);
            }

            int allowed = result.get(0).intValue();
            int remaining = result.get(1).intValue();
            long retryAfterSeconds = result.get(2);

            if (allowed == 1) {
                return RateLimitDecision.allowed(remaining, capacity);
            } else {
                return RateLimitDecision.denied(capacity, retryAfterSeconds);
            }

        } catch (Exception e) {
            // Fail-open: if Redis is down, allow the request
            log.warn("Rate limit check failed (allowing request): {}", e.getMessage());
            return RateLimitDecision.allowed(capacity, capacity);
        }
    }

    /**
     * Build full cache key: {cacheName}::{key}
     * Matches Spring Cache naming convention
     */
    private String buildKey(String cacheName, String key) {
        return cacheName + "::" + key;
    }

    /**
     * Determine provider type from config
     */
    private String determineProviderType(Map<String, Object> config) {
        String type = (String) config.getOrDefault("type", "REDIS");
        return type.toUpperCase();
    }

    /**
     * Create Lettuce connection factory from provider config
     */
    private LettuceConnectionFactory createConnectionFactory(Map<String, Object> config) {
        String host = (String) config.getOrDefault("host", "localhost");
        int port = (int) config.getOrDefault("port", 6379);
        String password = (String) config.get("password");
        int database = (int) config.getOrDefault("database", 0);

        RedisStandaloneConfiguration redisConfig = new RedisStandaloneConfiguration(host, port);
        if (password != null && !password.isEmpty()) {
            redisConfig.setPassword(password);
        }
        redisConfig.setDatabase(database);

        LettuceConnectionFactory factory = new LettuceConnectionFactory(redisConfig);
        factory.afterPropertiesSet();
        return factory;
    }

    /**
     * Create RedisTemplate with proper serialization
     * Matches RedisConfig.java configuration
     */
    private RedisTemplate<String, Object> createRedisTemplate(LettuceConnectionFactory factory) {
        RedisTemplate<String, Object> template = new RedisTemplate<>();
        template.setConnectionFactory(factory);
        template.setKeySerializer(new StringRedisSerializer());
        template.setValueSerializer(new GenericJackson2JsonRedisSerializer(createObjectMapper()));
        template.setHashKeySerializer(new StringRedisSerializer());
        template.setHashValueSerializer(new GenericJackson2JsonRedisSerializer(createObjectMapper()));
        template.afterPropertiesSet();
        return template;
    }

    /**
     * Create ObjectMapper for Redis serialization
     * Matches RedisConfig.cacheObjectMapper()
     */
    private ObjectMapper createObjectMapper() {
        ObjectMapper om = new ObjectMapper();
        om.registerModule(new JavaTimeModule());
        om.activateDefaultTyping(
                LaissezFaireSubTypeValidator.instance,
                ObjectMapper.DefaultTyping.NON_FINAL,
                JsonTypeInfo.As.PROPERTY);
        return om;
    }
}
