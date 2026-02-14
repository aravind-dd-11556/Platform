package com.platform.security.ratelimit;

import lombok.Builder;
import lombok.Data;

/**
 * Result of a rate limit check
 * Contains information about whether the request is allowed and rate limit status
 */
@Data
@Builder
public class RateLimitDecision {

    /**
     * Whether the request is allowed (true) or should be rate limited (false)
     */
    private boolean allowed;

    /**
     * Number of tokens remaining in the bucket
     */
    private int remaining;

    /**
     * Maximum capacity of the token bucket
     */
    private int limit;

    /**
     * Seconds until the next token will be added (for Retry-After header)
     * Only meaningful when allowed = false
     */
    private long retryAfterSeconds;

    /**
     * Current timestamp when the decision was made (milliseconds since epoch)
     */
    private long timestamp;

    /**
     * Create an "allowed" decision
     */
    public static RateLimitDecision allowed(int remaining, int limit) {
        return RateLimitDecision.builder()
                .allowed(true)
                .remaining(remaining)
                .limit(limit)
                .retryAfterSeconds(0)
                .timestamp(System.currentTimeMillis())
                .build();
    }

    /**
     * Create a "denied" decision
     */
    public static RateLimitDecision denied(int limit, long retryAfterSeconds) {
        return RateLimitDecision.builder()
                .allowed(false)
                .remaining(0)
                .limit(limit)
                .retryAfterSeconds(retryAfterSeconds)
                .timestamp(System.currentTimeMillis())
                .build();
    }
}
