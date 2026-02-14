package com.platform.service.meta;

import com.platform.common.constants.StatusConstants;
import com.platform.common.context.TenantContext;
import com.platform.common.exception.DuplicateEntityException;
import com.platform.common.exception.EntityNotFoundException;
import com.platform.model.dto.meta.ValidationRuleCreateRequest;
import com.platform.model.dto.meta.ValidationRuleResponse;
import com.platform.model.dto.meta.ValidationRuleUpdateRequest;
import com.platform.model.entity.MetaValidationRule;
import com.platform.model.mapper.ValidationRuleMapper;
import com.platform.dbfirewall.cache.CacheNames;
import com.platform.repository.meta.MetaEntityDefinitionRepository;
import com.platform.repository.meta.MetaValidationRuleRepository;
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

import java.util.List;

@Service
@Transactional
@RequiredArgsConstructor
@Slf4j
public class MetaValidationRuleService {

    private final MetaValidationRuleRepository repository;
    private final MetaEntityDefinitionRepository entityRepository;
    private final ValidationRuleMapper mapper;

    @CacheEvict(value = CacheNames.VALIDATION_RULES, allEntries = true)
    public ValidationRuleResponse create(ValidationRuleCreateRequest request) {
        Long tenantId = TenantContext.getTenantIdOrDefault();

        // Validate parent entity exists
        entityRepository.findByIdAndTenantIdAndStatusNot(request.getEntityDefinitionId(), tenantId, StatusConstants.DELETED)
                .orElseThrow(() -> new EntityNotFoundException("EntityDefinition", request.getEntityDefinitionId()));

        // Check duplicate rule name within entity
        if (repository.existsByTenantIdAndBigint01AndText01AndStatusNot(
                tenantId, request.getEntityDefinitionId(), request.getName(), StatusConstants.DELETED)) {
            throw new DuplicateEntityException("ValidationRule", "name", request.getName());
        }

        MetaValidationRule entity = mapper.toEntity(request);
        entity.setTenantId(tenantId);
        entity.setEntityType("VALIDATION_RULE");
        entity.setStatus(StatusConstants.ACTIVE);
        if (entity.getIsActive() == null) {
            entity.setIsActive(true);
        }

        MetaValidationRule saved = repository.save(entity);
        log.info("Created validation rule: id={}, name={}", saved.getId(), saved.getName());
        return mapper.toResponse(saved);
    }

    @Transactional(readOnly = true)
    public Page<ValidationRuleResponse> findAll(int page, int size, String sortBy, String sortDir) {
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
    public ValidationRuleResponse findById(Long id) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        MetaValidationRule entity = repository.findByIdAndTenantIdAndStatusNot(id, tenantId, StatusConstants.DELETED)
                .orElseThrow(() -> new EntityNotFoundException("ValidationRule", id));
        return mapper.toResponse(entity);
    }

    @CacheEvict(value = CacheNames.VALIDATION_RULES, allEntries = true)
    public ValidationRuleResponse update(Long id, ValidationRuleUpdateRequest request) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        MetaValidationRule entity = repository.findByIdAndTenantIdAndStatusNot(id, tenantId, StatusConstants.DELETED)
                .orElseThrow(() -> new EntityNotFoundException("ValidationRule", id));

        if (request.getName() != null && request.getEntityDefinitionId() != null) {
            if (repository.existsByTenantIdAndBigint01AndText01AndIdNotAndStatusNot(
                    tenantId, request.getEntityDefinitionId(), request.getName(), id, StatusConstants.DELETED)) {
                throw new DuplicateEntityException("ValidationRule", "name", request.getName());
            }
        } else if (request.getName() != null) {
            if (repository.existsByTenantIdAndBigint01AndText01AndIdNotAndStatusNot(
                    tenantId, entity.getEntityDefinitionId(), request.getName(), id, StatusConstants.DELETED)) {
                throw new DuplicateEntityException("ValidationRule", "name", request.getName());
            }
        }

        mapper.updateEntity(request, entity);
        MetaValidationRule saved = repository.save(entity);
        log.info("Updated validation rule: id={}", saved.getId());
        return mapper.toResponse(saved);
    }

    @CacheEvict(value = CacheNames.VALIDATION_RULES, allEntries = true)
    public void delete(Long id) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        MetaValidationRule entity = repository.findByIdAndTenantIdAndStatusNot(id, tenantId, StatusConstants.DELETED)
                .orElseThrow(() -> new EntityNotFoundException("ValidationRule", id));
        entity.setStatus(StatusConstants.DELETED);
        repository.save(entity);
        log.info("Soft-deleted validation rule: id={}", id);
    }

    @Cacheable(value = CacheNames.VALIDATION_RULES,
               key = "T(com.platform.common.context.TenantContext).getTenantIdOrDefault() + ':' + #entityId")
    @Transactional(readOnly = true)
    public List<MetaValidationRule> getCachedValidationRules(Long entityId) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        return repository.findAllByTenantIdAndBigint01AndBigint04AndStatusNot(
                tenantId, entityId, 1L, StatusConstants.DELETED);
    }

    private String translateSortField(String domainField) {
        return switch (domainField) {
            case "name" -> "text01";
            case "label" -> "text02";
            case "ruleType" -> "text03";
            case "sortOrder" -> "bigint03";
            case "createdAt" -> "createdAt";
            case "updatedAt" -> "updatedAt";
            default -> "id";
        };
    }
}
