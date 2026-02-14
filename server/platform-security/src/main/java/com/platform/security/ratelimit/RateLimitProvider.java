package com.platform.security.ratelimit;

/**
 * Abstraction layer for rate limiting operations
 * Implements token bucket algorithm across different backends (Redis, in-memory)
 *
 * Enables provider-agnostic rate limiting for API requests
 */
public interface RateLimitProvider {

    /**
     * Check if the request is allowed under rate limits
     *
     * @param key The rate limit key (e.g., "rate_limit:user:1:100", "rate_limit:tenant:1")
     * @param capacity Maximum number of tokens in the bucket
     * @param refillRate Tokens added per second
     * @return Rate limit decision (allowed/denied, remaining tokens, retry-after)
     */
    RateLimitDecision checkLimit(String key, int capacity, double refillRate);

    /**
     * Get the provider type of this rate limiter
     *
     * @return Provider type string (e.g., "REDIS", "IN_MEMORY")
     */
    String getProviderType();
}
