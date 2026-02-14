package com.platform.api.controller.admin;

import com.platform.common.context.TenantContext;
import com.platform.common.exception.PlatformException;
import com.platform.common.response.ApiResponse;
import com.platform.model.dto.event.EventResponse;
import com.platform.model.entity.PlatformEvent;
import com.platform.service.event.EventLogService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Tag(name = "Event Log", description = "Platform event log and audit trail")
@RestController
@RequestMapping("/api/v1/admin/events")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class EventLogController {

    private final EventLogService eventLogService;

    @GetMapping
    public ApiResponse<List<EventResponse>> listEvents(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String eventType,
            @RequestParam(required = false) Long entityId,
            @RequestParam(required = false) String eventStatus,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir) {

        Long tenantId = TenantContext.getTenantIdOrDefault();

        Instant start = startDate != null ? Instant.parse(startDate) : null;
        Instant end = endDate != null ? Instant.parse(endDate) : null;

        Sort sort = sortDir.equalsIgnoreCase("desc")
                ? Sort.by(sortBy).descending()
                : Sort.by(sortBy).ascending();
        Pageable pageable = PageRequest.of(page, size, sort);

        Page<PlatformEvent> result = eventLogService.findEvents(
                tenantId, eventType, entityId, eventStatus, start, end, pageable);

        List<EventResponse> responses = result.getContent().stream()
                .map(this::mapToResponse)
                .toList();

        return ApiResponse.success(responses,
                new ApiResponse.PaginationInfo(page, size, result.getTotalElements(), result.hasNext()));
    }

    @GetMapping("/{eventId}")
    public ApiResponse<EventResponse> getEvent(@PathVariable UUID eventId) {
        PlatformEvent event = eventLogService.findById(eventId)
                .orElseThrow(() -> new PlatformException("Event not found: " + eventId));
        return ApiResponse.success(mapToResponse(event));
    }

    @GetMapping("/summary")
    public ApiResponse<Map<String, Long>> getEventSummary() {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        return ApiResponse.success(eventLogService.getEventCounts(tenantId));
    }

    private EventResponse mapToResponse(PlatformEvent event) {
        return EventResponse.builder()
                .id(event.getId().toString())
                .tenantId(event.getTenantId())
                .userId(event.getUserId())
                .eventType(event.getEventType())
                .eventStatus(event.getEventStatus())
                .source(event.getSource())
                .entityId(event.getEntityId())
                .recordId(event.getRecordId())
                .payload(event.getPayload())
                .metadata(event.getMetadata())
                .correlationId(event.getCorrelationId() != null
                        ? event.getCorrelationId().toString() : null)
                .errorMessage(event.getErrorMessage())
                .retryCount(event.getRetryCount())
                .createdAt(event.getCreatedAt() != null
                        ? event.getCreatedAt().toString() : null)
                .publishedAt(event.getPublishedAt() != null
                        ? event.getPublishedAt().toString() : null)
                .build();
    }
}
