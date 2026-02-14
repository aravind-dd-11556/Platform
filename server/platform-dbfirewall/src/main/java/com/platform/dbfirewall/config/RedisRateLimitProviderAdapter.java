package com.platform.dbfirewall.config;

import com.platform.security.ratelimit.RateLimitDecision;
import com.platform.security.ratelimit.RateLimitProvider;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;

import java.util.List;

/**
 * Adapter that wraps existing RedisTemplate to implement RateLimitProvider
 * Provides backward compatibility for the existing rate limiting implementation
 */
@RequiredArgsConstructor
@Slf4j
public class RedisRateLimitProviderAdapter implements RateLimitProvider {

    private final RedisTemplate<String, Object> redisTemplate;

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

    @Override
    public String getProviderType() {
        return "REDIS";
    }
}
