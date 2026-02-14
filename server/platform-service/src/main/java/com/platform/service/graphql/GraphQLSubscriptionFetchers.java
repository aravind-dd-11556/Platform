package com.platform.service.graphql;

import com.platform.model.enums.EventType;
import graphql.schema.DataFetcher;
import lombok.RequiredArgsConstructor;
import org.reactivestreams.Publisher;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Provides DataFetcher instances for GraphQL Subscription fields.
 * Each fetcher returns a Publisher that emits record events via the GraphQLEventBridge.
 */
@Component
@RequiredArgsConstructor
public class GraphQLSubscriptionFetchers {

    private final GraphQLEventBridge eventBridge;

    public DataFetcher<Publisher<Map<String, Object>>> onRecordCreated(Long entityId) {
        return env -> eventBridge.getEventStream(entityId, EventType.RECORD_CREATED);
    }

    public DataFetcher<Publisher<Map<String, Object>>> onRecordUpdated(Long entityId) {
        return env -> eventBridge.getEventStream(entityId, EventType.RECORD_UPDATED);
    }

    public DataFetcher<Publisher<Map<String, Object>>> onRecordDeleted(Long entityId) {
        return env -> eventBridge.getEventStream(entityId, EventType.RECORD_DELETED);
    }
}
