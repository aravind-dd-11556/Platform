package com.platform.service.graphql;

import com.platform.model.enums.EventType;
import com.platform.service.event.RecordEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Sinks;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Bridges Spring domain events to Reactor Sinks for GraphQL subscriptions.
 * Listens for RecordEvent and pushes to per-entity/event-type sinks.
 */
@Component
@Slf4j
public class GraphQLEventBridge {

    // Key: "entityId:eventType" → Sink for that combination
    private final Map<String, Sinks.Many<Map<String, Object>>> sinks = new ConcurrentHashMap<>();

    @EventListener
    public void onRecordEvent(RecordEvent event) {
        EventType eventType = event.getEventType();
        if (eventType != EventType.RECORD_CREATED
                && eventType != EventType.RECORD_UPDATED
                && eventType != EventType.RECORD_DELETED) {
            return;
        }

        String key = event.getEntityId() + ":" + eventType.name();
        Sinks.Many<Map<String, Object>> sink = sinks.get(key);
        if (sink == null) {
            return; // No active subscribers for this entity/event
        }

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("eventType", eventType.name());
        data.put("entityId", event.getEntityId());
        data.put("recordId", event.getRecordId());
        data.put("tenantId", event.getTenantId());
        data.put("userId", event.getUserId());
        if (event.getPayload() != null) {
            data.putAll(event.getPayload());
        }

        Sinks.EmitResult result = sink.tryEmitNext(data);
        if (result.isFailure()) {
            log.warn("Failed to emit GraphQL subscription event: {} for key {}", result, key);
        }
    }

    /**
     * Returns a Flux that emits events for the given entity and event type.
     * Creates a new Sink if one doesn't exist yet.
     */
    public Flux<Map<String, Object>> getEventStream(Long entityId, EventType eventType) {
        String key = entityId + ":" + eventType.name();
        Sinks.Many<Map<String, Object>> sink = sinks.computeIfAbsent(key,
                k -> Sinks.many().multicast().onBackpressureBuffer(256));
        return sink.asFlux();
    }
}
