package com.platform.service.event;

import com.platform.model.entity.PlatformEvent;
import com.platform.repository.event.PlatformEventRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class EventPersistenceService {

    private final PlatformEventRepository eventRepository;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public PlatformEvent saveEvent(PlatformEvent event) {
        PlatformEvent saved = eventRepository.save(event);
        log.debug("Persisted event: id={}, type={}", saved.getId(), saved.getEventType());
        return saved;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markEventPublished(UUID eventId) {
        eventRepository.findById(eventId).ifPresent(e -> {
            e.setEventStatus("PUBLISHED");
            e.setPublishedAt(Instant.now());
            eventRepository.save(e);
        });
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markEventFailed(UUID eventId, String errorMessage) {
        eventRepository.findById(eventId).ifPresent(e -> {
            e.setEventStatus("FAILED");
            e.setErrorMessage(errorMessage);
            e.setRetryCount(e.getRetryCount() + 1);
            eventRepository.save(e);
        });
    }
}
