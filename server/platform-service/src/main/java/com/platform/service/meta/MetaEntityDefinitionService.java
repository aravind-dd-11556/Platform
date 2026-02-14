package com.platform.service.meta;

import com.platform.common.constants.StatusConstants;
import com.platform.common.context.TenantContext;
import com.platform.common.exception.DuplicateEntityException;
import com.platform.common.exception.EntityNotFoundException;
import com.platform.model.dto.meta.EntityDefinitionCreateRequest;
import com.platform.model.dto.meta.EntityDefinitionResponse;
import com.platform.model.dto.meta.EntityDefinitionUpdateRequest;
import com.platform.model.entity.MetaEntityDefinition;
import com.platform.model.mapper.EntityDefinitionMapper;
import com.platform.dbfirewall.cache.CacheNames;
import com.platform.model.enums.EventType;
import com.platform.repository.meta.MetaEntityDefinitionRepository;
import com.platform.service.event.EventPublisherService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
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
public class MetaEntityDefinitionService {

    private final MetaEntityDefinitionRepository repository;
    private final EntityDefinitionMapper mapper;
    private final EventPublisherService eventPublisher;

    public EntityDefinitionResponse create(EntityDefinitionCreateRequest request) {
        Long tenantId = TenantContext.getTenantIdOrDefault();

        if (repository.existsByTenantIdAndText01AndStatusNot(tenantId, request.getName(), StatusConstants.DELETED)) {
            throw new DuplicateEntityException("EntityDefinition", "name", request.getName());
        }

        MetaEntityDefinition entity = mapper.toEntity(request);
        entity.setTenantId(tenantId);
        entity.setEntityType("ENTITY_DEFINITION");
        entity.setStatus(StatusConstants.ACTIVE);

        if (entity.getTableName() == null) {
            entity.setTableName("data_entity");
        }
        if (entity.getApiPath() == null) {
            entity.setApiPath("/api/v1/data/" + toKebabCase(request.getName()));
        }

        MetaEntityDefinition saved = repository.save(entity);
        log.info("Created entity definition: id={}, name={}", saved.getId(), saved.getName());
        eventPublisher.publishEntitySchemaEvent(EventType.ENTITY_CREATED, tenantId,
                TenantContext.getUserId(), saved.getId(), null,
                java.util.Map.of("entityName", saved.getName()));
        return mapper.toResponse(saved);
    }

    @Transactional(readOnly = true)
    public Page<EntityDefinitionResponse> findAll(int page, int size, String sortBy, String sortDir) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        String physicalSort = translateSortField(sortBy);
        Sort sort = sortDir.equalsIgnoreCase("desc")
                ? Sort.by(physicalSort).descending()
                : Sort.by(physicalSort).ascending();
        Pageable pageable = PageRequest.of(page, size, sort);
        return repository.findByTenantIdAndStatusNot(tenantId, StatusConstants.DELETED, pageable)
                .map(mapper::toResponse);
    }

    @Cacheable(value = CacheNames.ENTITY_BY_ID,
               key = "T(com.platform.common.context.TenantContext).getTenantIdOrDefault() + ':' + #id")
    @Transactional(readOnly = true)
    public EntityDefinitionResponse findById(Long id) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        MetaEntityDefinition entity = repository.findByIdAndTenantIdAndStatusNot(id, tenantId, StatusConstants.DELETED)
                .orElseThrow(() -> new EntityNotFoundException("EntityDefinition", id));
        return mapper.toResponse(entity);
    }

    @CacheEvict(value = CacheNames.ENTITY_BY_ID,
                key = "T(com.platform.common.context.TenantContext).getTenantIdOrDefault() + ':' + #id")
    public EntityDefinitionResponse update(Long id, EntityDefinitionUpdateRequest request) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        MetaEntityDefinition entity = repository.findByIdAndTenantIdAndStatusNot(id, tenantId, StatusConstants.DELETED)
                .orElseThrow(() -> new EntityNotFoundException("EntityDefinition", id));

        if (request.getName() != null &&
                repository.existsByTenantIdAndText01AndIdNotAndStatusNot(tenantId, request.getName(), id, StatusConstants.DELETED)) {
            throw new DuplicateEntityException("EntityDefinition", "name", request.getName());
        }

        mapper.updateEntity(request, entity);
        MetaEntityDefinition saved = repository.save(entity);
        log.info("Updated entity definition: id={}", saved.getId());
        eventPublisher.publishEntitySchemaEvent(EventType.ENTITY_UPDATED, tenantId,
                TenantContext.getUserId(), id, null,
                java.util.Map.of("entityId", id));
        return mapper.toResponse(saved);
    }

    @CacheEvict(value = CacheNames.ENTITY_BY_ID,
                key = "T(com.platform.common.context.TenantContext).getTenantIdOrDefault() + ':' + #id")
    public void delete(Long id) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        MetaEntityDefinition entity = repository.findByIdAndTenantIdAndStatusNot(id, tenantId, StatusConstants.DELETED)
                .orElseThrow(() -> new EntityNotFoundException("EntityDefinition", id));
        entity.setStatus(StatusConstants.DELETED);
        repository.save(entity);
        log.info("Soft-deleted entity definition: id={}", id);
        eventPublisher.publishEntitySchemaEvent(EventType.ENTITY_DELETED, tenantId,
                TenantContext.getUserId(), id, null,
                java.util.Map.of("entityId", id));
    }

    private String translateSortField(String domainField) {
        return switch (domainField) {
            case "name" -> "text01";
            case "label" -> "text02";
            case "module" -> "text06";
            case "sortOrder" -> "bigint01";
            case "createdAt" -> "createdAt";
            case "updatedAt" -> "updatedAt";
            default -> "id";
        };
    }

    private String toKebabCase(String name) {
        return name.replaceAll("([a-z])([A-Z])", "$1-$2")
                .replaceAll("_", "-")
                .toLowerCase();
    }
}
