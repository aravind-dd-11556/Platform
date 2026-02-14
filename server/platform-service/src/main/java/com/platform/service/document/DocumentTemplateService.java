package com.platform.service.document;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.platform.common.constants.StatusConstants;
import com.platform.common.context.TenantContext;
import com.platform.common.exception.DuplicateEntityException;
import com.platform.common.exception.EntityNotFoundException;
import com.platform.common.exception.ValidationException;
import com.platform.model.dto.document.DocumentTemplateRequest;
import com.platform.model.dto.document.DocumentTemplateResponse;
import com.platform.model.dto.document.TemplateFillRequest;
import com.platform.model.dto.document.TemplateFillResponse;
import com.platform.model.entity.DocumentTemplate;
import com.platform.model.mapper.DocumentTemplateMapper;
import com.platform.repository.document.DocumentTemplateRepository;
import com.platform.security.SecurityUtils;
import com.platform.service.data.RecordService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
@Transactional
@RequiredArgsConstructor
@Slf4j
public class DocumentTemplateService {

    private final DocumentTemplateRepository repository;
    private final DocumentTemplateMapper mapper;
    private final ObjectMapper objectMapper;
    private final RecordService recordService;

    private static final Pattern PLACEHOLDER_PATTERN = Pattern.compile("\\{\\{(\\w+)}}");

    public DocumentTemplateResponse create(DocumentTemplateRequest request) {
        Long tenantId = TenantContext.getTenantIdOrDefault();

        if (repository.existsByTenantIdAndNameAndStatusNot(tenantId, request.getName(), StatusConstants.DELETED)) {
            throw new DuplicateEntityException("DocumentTemplate", "name", request.getName());
        }

        DocumentTemplate entity = mapper.toEntity(request);
        entity.setTenantId(tenantId);
        entity.setStatus(StatusConstants.ACTIVE);
        entity.setCreatedBy(SecurityUtils.getCurrentUserId());
        entity.setUpdatedBy(SecurityUtils.getCurrentUserId());

        // Auto-extract placeholders if not provided
        if (request.getPlaceholders() == null || request.getPlaceholders().isEmpty()) {
            entity.setPlaceholders(serializeJson(extractPlaceholders(request.getContent())));
        } else {
            entity.setPlaceholders(serializeJson(request.getPlaceholders()));
        }

        DocumentTemplate saved = repository.save(entity);
        log.info("Created document template: id={}, name={}", saved.getId(), saved.getName());
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<DocumentTemplateResponse> findAll() {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        return repository.findAllByTenantIdAndStatusNot(tenantId, StatusConstants.DELETED)
                .stream().map(this::toResponse).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public DocumentTemplateResponse findById(Long id) {
        return toResponse(findEntity(id));
    }

    public DocumentTemplateResponse update(Long id, DocumentTemplateRequest request) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        DocumentTemplate entity = findEntity(id);

        if (request.getName() != null &&
                repository.existsByTenantIdAndNameAndIdNotAndStatusNot(tenantId, request.getName(), id, StatusConstants.DELETED)) {
            throw new DuplicateEntityException("DocumentTemplate", "name", request.getName());
        }

        mapper.updateEntity(request, entity);
        entity.setUpdatedBy(SecurityUtils.getCurrentUserId());

        if (request.getPlaceholders() != null) {
            entity.setPlaceholders(serializeJson(request.getPlaceholders()));
        } else if (request.getContent() != null) {
            entity.setPlaceholders(serializeJson(extractPlaceholders(request.getContent())));
        }

        DocumentTemplate saved = repository.save(entity);
        log.info("Updated document template: id={}", saved.getId());
        return toResponse(saved);
    }

    public void delete(Long id) {
        DocumentTemplate entity = findEntity(id);
        entity.setStatus(StatusConstants.DELETED);
        repository.save(entity);
        log.info("Soft-deleted document template: id={}", id);
    }

    /**
     * Fill template with record data and additional values.
     */
    @Transactional(readOnly = true)
    public TemplateFillResponse fillTemplate(Long id, TemplateFillRequest request) {
        DocumentTemplate template = findEntity(id);

        // Build values map
        Map<String, String> values = new HashMap<>();

        // Fetch record data if recordId and entityId are provided
        if (request.getRecordId() != null && template.getEntityId() != null) {
            Map<String, Object> recordData = recordService.findById(template.getEntityId(), request.getRecordId());
            if (recordData != null) {
                recordData.forEach((key, val) -> {
                    if (val != null) {
                        values.put(key, String.valueOf(val));
                    }
                });
            }
        }

        // Override/add with additional values
        if (request.getAdditionalValues() != null) {
            values.putAll(request.getAdditionalValues());
        }

        // Replace placeholders
        String content = template.getContent();
        List<String> unresolved = new ArrayList<>();
        Matcher matcher = PLACEHOLDER_PATTERN.matcher(content);
        StringBuilder result = new StringBuilder();

        while (matcher.find()) {
            String placeholder = matcher.group(1);
            String replacement = values.get(placeholder);
            if (replacement != null) {
                matcher.appendReplacement(result, Matcher.quoteReplacement(replacement));
            } else {
                unresolved.add(placeholder);
                matcher.appendReplacement(result, Matcher.quoteReplacement(matcher.group(0)));
            }
        }
        matcher.appendTail(result);

        return TemplateFillResponse.builder()
                .filledContent(result.toString())
                .unresolvedPlaceholders(unresolved)
                .build();
    }

    /**
     * Extract placeholders from content.
     */
    public List<String> extractPlaceholders(String content) {
        if (content == null) return List.of();
        List<String> placeholders = new ArrayList<>();
        Matcher matcher = PLACEHOLDER_PATTERN.matcher(content);
        while (matcher.find()) {
            String ph = matcher.group(1);
            if (!placeholders.contains(ph)) {
                placeholders.add(ph);
            }
        }
        return placeholders;
    }

    // --- Private helpers ---

    private DocumentTemplate findEntity(Long id) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        return repository.findByIdAndTenantIdAndStatusNot(id, tenantId, StatusConstants.DELETED)
                .orElseThrow(() -> new EntityNotFoundException("DocumentTemplate", id));
    }

    private DocumentTemplateResponse toResponse(DocumentTemplate entity) {
        DocumentTemplateResponse response = mapper.toResponse(entity);
        response.setPlaceholders(deserializeJson(entity.getPlaceholders()));
        return response;
    }

    private String serializeJson(Object obj) {
        if (obj == null) return null;
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (JsonProcessingException e) {
            throw new ValidationException("Failed to serialize JSON");
        }
    }

    private List<String> deserializeJson(String json) {
        if (json == null || json.isBlank()) return null;
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (JsonProcessingException e) {
            return null;
        }
    }
}
