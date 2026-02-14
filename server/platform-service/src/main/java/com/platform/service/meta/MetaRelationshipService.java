package com.platform.service.meta;

import com.platform.common.constants.StatusConstants;
import com.platform.common.context.TenantContext;
import com.platform.common.exception.DuplicateEntityException;
import com.platform.common.exception.EntityNotFoundException;
import com.platform.model.dto.meta.RelationshipCreateRequest;
import com.platform.model.dto.meta.RelationshipResponse;
import com.platform.model.dto.meta.RelationshipUpdateRequest;
import com.platform.model.entity.MetaRelationship;
import com.platform.model.mapper.RelationshipMapper;
import com.platform.repository.meta.MetaRelationshipRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@RequiredArgsConstructor
@Slf4j
public class MetaRelationshipService {

    private final MetaRelationshipRepository repository;
    private final RelationshipMapper mapper;

    public RelationshipResponse create(RelationshipCreateRequest request) {
        Long tenantId = TenantContext.getTenantIdOrDefault();

        if (repository.existsByTenantIdAndText01AndStatusNot(tenantId, request.getName(), StatusConstants.DELETED)) {
            throw new DuplicateEntityException("Relationship", "name", request.getName());
        }

        MetaRelationship entity = mapper.toEntity(request);
        entity.setTenantId(tenantId);
        entity.setEntityType("RELATIONSHIP");
        entity.setStatus(StatusConstants.ACTIVE);

        MetaRelationship saved = repository.save(entity);
        log.info("Created relationship: id={}, name={}", saved.getId(), saved.getName());
        return mapper.toResponse(saved);
    }

    @Transactional(readOnly = true)
    public Page<RelationshipResponse> findAll(int page, int size, String sortBy, String sortDir) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        String physicalSort = translateSortField(sortBy);
        Sort sort = sortDir.equalsIgnoreCase("desc")
                ? Sort.by(physicalSort).descending()
                : Sort.by(physicalSort).ascending();
        Pageable pageable = PageRequest.of(page, size, sort);
        return repository.findByTenantIdAndStatusNot(tenantId, StatusConstants.DELETED, pageable)
                .map(mapper::toResponse);
    }

    @Transactional(readOnly = true)
    public RelationshipResponse findById(Long id) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        MetaRelationship entity = repository.findByIdAndTenantIdAndStatusNot(id, tenantId, StatusConstants.DELETED)
                .orElseThrow(() -> new EntityNotFoundException("Relationship", id));
        return mapper.toResponse(entity);
    }

    public RelationshipResponse update(Long id, RelationshipUpdateRequest request) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        MetaRelationship entity = repository.findByIdAndTenantIdAndStatusNot(id, tenantId, StatusConstants.DELETED)
                .orElseThrow(() -> new EntityNotFoundException("Relationship", id));

        if (request.getName() != null &&
                repository.existsByTenantIdAndText01AndIdNotAndStatusNot(tenantId, request.getName(), id, StatusConstants.DELETED)) {
            throw new DuplicateEntityException("Relationship", "name", request.getName());
        }

        mapper.updateEntity(request, entity);
        MetaRelationship saved = repository.save(entity);
        log.info("Updated relationship: id={}", saved.getId());
        return mapper.toResponse(saved);
    }

    public void delete(Long id) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        MetaRelationship entity = repository.findByIdAndTenantIdAndStatusNot(id, tenantId, StatusConstants.DELETED)
                .orElseThrow(() -> new EntityNotFoundException("Relationship", id));
        entity.setStatus(StatusConstants.DELETED);
        repository.save(entity);
        log.info("Soft-deleted relationship: id={}", id);
    }

    private String translateSortField(String domainField) {
        return switch (domainField) {
            case "name" -> "text01";
            case "label" -> "text02";
            case "relationshipType" -> "text03";
            case "sortOrder" -> "bigint03";
            case "createdAt" -> "createdAt";
            case "updatedAt" -> "updatedAt";
            default -> "id";
        };
    }
}
