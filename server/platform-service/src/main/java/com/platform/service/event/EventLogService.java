package com.platform.service.event;

import com.platform.model.entity.PlatformEvent;
import com.platform.repository.event.PlatformEventRepository;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
@Slf4j
public class EventLogService {

    private final PlatformEventRepository eventRepository;

    public Page<PlatformEvent> findEvents(Long tenantId, String eventType,
                                          Long entityId, String eventStatus,
                                          Instant startDate, Instant endDate,
                                          Pageable pageable) {
        Specification<PlatformEvent> spec = buildSpec(tenantId, eventType,
                entityId, eventStatus, startDate, endDate);
        return eventRepository.findAll(spec, pageable);
    }

    public Optional<PlatformEvent> findById(UUID eventId) {
        return eventRepository.findById(eventId);
    }

    public Map<String, Long> getEventCounts(Long tenantId) {
        List<Object[]> counts = eventRepository.countByTenantIdGroupByEventType(tenantId);
        Map<String, Long> result = new LinkedHashMap<>();
        for (Object[] row : counts) {
            result.put((String) row[0], (Long) row[1]);
        }
        return result;
    }

    private Specification<PlatformEvent> buildSpec(Long tenantId, String eventType,
                                                   Long entityId, String eventStatus,
                                                   Instant startDate, Instant endDate) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("tenantId"), tenantId));

            if (eventType != null && !eventType.isEmpty()) {
                predicates.add(cb.equal(root.get("eventType"), eventType));
            }
            if (entityId != null) {
                predicates.add(cb.equal(root.get("entityId"), entityId));
            }
            if (eventStatus != null && !eventStatus.isEmpty()) {
                predicates.add(cb.equal(root.get("eventStatus"), eventStatus));
            }
            if (startDate != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("createdAt"), startDate));
            }
            if (endDate != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("createdAt"), endDate));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
