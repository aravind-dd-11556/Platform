package com.platform.service.monitoring;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.actuate.health.AbstractHealthIndicator;
import org.springframework.boot.actuate.health.Health;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

@Component("platformRedisHealth")
@RequiredArgsConstructor
@Slf4j
public class RedisHealthIndicator extends AbstractHealthIndicator {

    private final StringRedisTemplate redisTemplate;

    @Override
    protected void doHealthCheck(Health.Builder builder) {
        try {
            long start = System.currentTimeMillis();
            String result = redisTemplate.getConnectionFactory().getConnection().ping();
            long duration = System.currentTimeMillis() - start;

            if ("PONG".equals(result)) {
                builder.up()
                        .withDetail("responseTime", duration + "ms")
                        .build();
            } else {
                builder.down().withDetail("ping", result).build();
            }
        } catch (Exception e) {
            builder.down(e).build();
        }
    }
}
