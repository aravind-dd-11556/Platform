package com.platform.service.data;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.platform.common.constants.StatusConstants;
import com.platform.common.context.TenantContext;
import com.platform.common.exception.DuplicateEntityException;
import com.platform.common.exception.EntityNotFoundException;
import com.platform.model.dto.data.RecordLinkRequest;
import com.platform.model.dto.data.RelatedRecordResponse;
import com.platform.model.entity.AuxRelationship;
import com.platform.model.entity.DataEntity;
import com.platform.model.entity.MetaEntityDefinition;
import com.platform.model.entity.MetaFieldDefinition;
import com.platform.repository.data.AuxRelationshipRepository;
import com.platform.repository.data.DataEntityRepository;
import com.platform.repository.meta.MetaEntityDefinitionRepository;
import com.platform.repository.meta.MetaFieldDefinitionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanWrapper;
import org.springframework.beans.BeanWrapperImpl;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Service
@Transactional
@RequiredArgsConstructor
@Slf4j
public class RecordRelationshipService {

    private final AuxRelationshipRepository auxRelationshipRepository;
    private final DataEntityRepository dataEntityRepository;
    private final MetaEntityDefinitionRepository entityDefRepository;
    private final MetaFieldDefinitionRepository fieldDefRepository;
    private final ObjectMapper objectMapper;

    public RelatedRecordResponse linkRecords(Long entityId, Long recordId, RecordLinkRequest request) {
        Long tenantId = TenantContext.getTenantIdOrDefault();

        // Validate source record
        dataEntityRepository.findByIdAndTenantIdAndEntityIdAndStatusNot(recordId, tenantId, entityId, StatusConstants.DELETED)
                .orElseThrow(() -> new EntityNotFoundException("Source Record", recordId));

        // Validate target record
        dataEntityRepository.findByIdAndTenantIdAndEntityIdAndStatusNot(
                        request.getTargetRecordId(), tenantId, request.getTargetEntityId(), StatusConstants.DELETED)
                .orElseThrow(() -> new EntityNotFoundException("Target Record", request.getTargetRecordId()));

        // Check for duplicate link
        if (auxRelationshipRepository.findByTenantIdAndSourceEntityIdAndSourceRecordIdAndTargetEntityIdAndTargetRecordId(
                tenantId, entityId, recordId, request.getTargetEntityId(), request.getTargetRecordId()).isPresent()) {
            throw new DuplicateEntityException("Relationship", "link",
                    recordId + " -> " + request.getTargetRecordId());
        }

        // Build and save
        AuxRelationship rel = AuxRelationship.builder()
                .tenantId(tenantId)
                .sourceEntityId(entityId)
                .sourceRecordId(recordId)
                .targetEntityId(request.getTargetEntityId())
                .targetRecordId(request.getTargetRecordId())
                .relationshipType(request.getRelationshipType() != null ? request.getRelationshipType() : "RELATED")
                .metadata(serializeMetadata(request.getMetadata()))
                .build();

        AuxRelationship saved = auxRelationshipRepository.save(rel);
        log.info("Linked records: {}:{} -> {}:{}", entityId, recordId,
                request.getTargetEntityId(), request.getTargetRecordId());

        return toResponse(saved, tenantId);
    }

    @Transactional(readOnly = true)
    public Page<RelatedRecordResponse> getRelatedRecords(Long entityId, Long recordId, int page, int size) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());

        // Get outgoing relationships
        Page<AuxRelationship> relationships = auxRelationshipRepository
                .findByTenantIdAndSourceEntityIdAndSourceRecordId(tenantId, entityId, recordId, pageable);

        return relationships.map(rel -> toResponse(rel, tenantId));
    }

    public void unlinkRecords(Long entityId, Long recordId, Long targetEntityId, Long targetRecordId) {
        Long tenantId = TenantContext.getTenantIdOrDefault();

        AuxRelationship rel = auxRelationshipRepository
                .findByTenantIdAndSourceEntityIdAndSourceRecordIdAndTargetEntityIdAndTargetRecordId(
                        tenantId, entityId, recordId, targetEntityId, targetRecordId)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Relationship link from " + recordId + " to " + targetRecordId));

        auxRelationshipRepository.delete(rel);
        log.info("Unlinked records: {}:{} -> {}:{}", entityId, recordId, targetEntityId, targetRecordId);
    }

    private RelatedRecordResponse toResponse(AuxRelationship rel, Long tenantId) {
        String displayValue = resolveDisplayValue(rel.getTargetEntityId(), rel.getTargetRecordId(), tenantId);

        return RelatedRecordResponse.builder()
                .id(rel.getId())
                .sourceEntityId(rel.getSourceEntityId())
                .sourceRecordId(rel.getSourceRecordId())
                .targetEntityId(rel.getTargetEntityId())
                .targetRecordId(rel.getTargetRecordId())
                .relationshipType(rel.getRelationshipType())
                .displayValue(displayValue)
                .metadata(deserializeMetadata(rel.getMetadata()))
                .createdAt(rel.getCreatedAt() != null ? rel.getCreatedAt().toString() : null)
                .build();
    }

    private String resolveDisplayValue(Long entityId, Long recordId, Long tenantId) {
        try {
            DataEntity record = dataEntityRepository
                    .findByIdAndTenantIdAndEntityIdAndStatusNot(recordId, tenantId, entityId, StatusConstants.DELETED)
                    .orElse(null);
            if (record == null) return null;

            // Find the first text field as display value (typically the "name" field)
            List<MetaFieldDefinition> fieldDefs = fieldDefRepository
                    .findAllByTenantIdAndBigint02AndStatusNot(tenantId, entityId, StatusConstants.DELETED);

            // Prefer field named "name", otherwise use the first text field
            MetaFieldDefinition displayField = null;
            for (MetaFieldDefinition fd : fieldDefs) {
                if ("name".equalsIgnoreCase(fd.getName()) && fd.getColumnName() != null) {
                    displayField = fd;
                    break;
                }
            }
            if (displayField == null) {
                for (MetaFieldDefinition fd : fieldDefs) {
                    if (fd.getColumnName() != null && fd.getColumnName().startsWith("text")) {
                        displayField = fd;
                        break;
                    }
                }
            }
            if (displayField == null) return "Record #" + recordId;

            BeanWrapper wrapper = new BeanWrapperImpl(record);
            Object value = wrapper.getPropertyValue(displayField.getColumnName());
            return value != null ? value.toString() : "Record #" + recordId;
        } catch (Exception e) {
            return "Record #" + recordId;
        }
    }

    private String serializeMetadata(Map<String, Object> metadata) {
        if (metadata == null || metadata.isEmpty()) return null;
        try {
            return objectMapper.writeValueAsString(metadata);
        } catch (JsonProcessingException e) {
            return null;
        }
    }

    private Map<String, Object> deserializeMetadata(String json) {
        if (json == null || json.isBlank()) return null;
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (JsonProcessingException e) {
            return null;
        }
    }
}
