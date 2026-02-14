package com.platform.service.event;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.platform.model.entity.PlatformEvent;
import com.platform.repository.event.PlatformEventRepository;
import com.platform.service.infrastructure.messaging.MessagePublisher;
import com.platform.service.infrastructure.messaging.MessagingServiceFactory;
import com.platform.service.infrastructure.messaging.PublishResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@Component
@RequiredArgsConstructor
@Slf4j
@ConditionalOnProperty(name = "platform.events.outbox-retry.enabled", havingValue = "true", matchIfMissing = true)
public class OutboxRetryScheduler {

    private final PlatformEventRepository eventRepository;
    private final MessagingServiceFactory messagingServiceFactory;
    private final ObjectMapper objectMapper;

    private static final int MAX_RETRIES = 5;

    @Scheduled(fixedDelayString = "${platform.events.outbox-retry.interval-ms:30000}")
    @Transactional
    public void retryPendingEvents() {
        List<PlatformEvent> pending = eventRepository
                .findByEventStatusInAndRetryCountLessThanOrderByCreatedAtAsc(
                        List.of("PENDING", "FAILED"), MAX_RETRIES);

        if (pending.isEmpty()) return;

        log.info("Retrying {} pending/failed events", pending.size());

        for (PlatformEvent event : pending) {
            try {
                Map<String, Object> msg = KafkaEventPublisher.buildKafkaMessage(event);
                String value = objectMapper.writeValueAsString(msg);

                // Use MessagingServiceFactory to route to the correct provider per tenant
                MessagePublisher publisher = messagingServiceFactory.getMessagePublisher(event.getTenantId());
                PublishResult result = publisher.publish(
                        event.getKafkaTopic(),
                        String.valueOf(event.getTenantId()),
                        value);

                if (result.isSuccess()) {
                    event.setEventStatus("PUBLISHED");
                    event.setPublishedAt(Instant.now());
                    event.setErrorMessage(null);
                    eventRepository.save(event);
                    log.debug("Retry succeeded for event {} via {}", event.getId(), publisher.getProviderType());
                } else {
                    throw new RuntimeException(result.getErrorMessage());
                }

            } catch (Exception e) {
                log.warn("Retry failed for event {}: {}", event.getId(), e.getMessage());
                event.setRetryCount(event.getRetryCount() + 1);
                event.setErrorMessage(e.getMessage());
                if (event.getRetryCount() >= MAX_RETRIES) {
                    event.setEventStatus("DEAD_LETTER");
                    log.error("Event {} moved to dead letter after {} retries",
                            event.getId(), MAX_RETRIES);
                }
                eventRepository.save(event);
            }
        }
    }
}
