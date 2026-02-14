package com.platform.service.monitoring;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.admin.AdminClient;
import org.apache.kafka.clients.admin.ListTopicsResult;
import org.springframework.boot.actuate.health.AbstractHealthIndicator;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.core.KafkaAdmin;
import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.concurrent.TimeUnit;

@Component("platformKafkaHealth")
@RequiredArgsConstructor
@Slf4j
@ConditionalOnProperty(name = "platform.events.enabled", havingValue = "true")
public class KafkaHealthIndicator extends AbstractHealthIndicator {

    private final KafkaAdmin kafkaAdmin;

    @Override
    protected void doHealthCheck(Health.Builder builder) {
        try (AdminClient client = AdminClient.create(kafkaAdmin.getConfigurationProperties())) {
            long start = System.currentTimeMillis();
            ListTopicsResult topics = client.listTopics();
            Set<String> topicNames = topics.names().get(5, TimeUnit.SECONDS);
            long duration = System.currentTimeMillis() - start;

            builder.up()
                    .withDetail("responseTime", duration + "ms")
                    .withDetail("topicCount", topicNames.size())
                    .build();
        } catch (Exception e) {
            builder.down(e).build();
        }
    }
}
