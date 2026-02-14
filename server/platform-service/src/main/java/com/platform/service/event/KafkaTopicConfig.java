package com.platform.service.event;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
@ConditionalOnProperty(name = "platform.messaging.kafka.enabled", havingValue = "true", matchIfMissing = true)
public class KafkaTopicConfig {

    @Bean
    public NewTopic recordEventsTopic() {
        return TopicBuilder.name("platform.record.events")
                .partitions(3)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic entityEventsTopic() {
        return TopicBuilder.name("platform.entity.events")
                .partitions(3)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic authEventsTopic() {
        return TopicBuilder.name("platform.auth.events")
                .partitions(3)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic systemEventsTopic() {
        return TopicBuilder.name("platform.system.events")
                .partitions(3)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic deadLetterTopic() {
        return TopicBuilder.name("platform.dlq")
                .partitions(1)
                .replicas(1)
                .build();
    }
}
