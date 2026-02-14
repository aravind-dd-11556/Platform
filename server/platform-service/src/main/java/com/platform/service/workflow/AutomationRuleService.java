package com.platform.service.workflow;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.platform.common.constants.StatusConstants;
import com.platform.common.context.TenantContext;
import com.platform.common.exception.DuplicateEntityException;
import com.platform.common.exception.EntityNotFoundException;
import com.platform.common.exception.ValidationException;
import com.platform.model.dto.workflow.RuleAction;
import com.platform.model.dto.workflow.RuleCondition;
import com.platform.model.dto.workflow.RuleCreateRequest;
import com.platform.model.dto.workflow.RuleExecutionResponse;
import com.platform.model.dto.workflow.RuleResponse;
import com.platform.model.dto.workflow.RuleUpdateRequest;
import com.platform.model.entity.DataWorkflowInstance;
import com.platform.model.entity.MetaWorkflowRule;
import com.platform.model.enums.TriggerType;
import com.platform.repository.meta.MetaEntityDefinitionRepository;
import com.platform.repository.workflow.DataWorkflowInstanceRepository;
import com.platform.repository.workflow.MetaWorkflowRuleRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.Map;

@Service
@Transactional
@RequiredArgsConstructor
@Slf4j
public class AutomationRuleService {

    private final MetaWorkflowRuleRepository ruleRepository;
    private final MetaEntityDefinitionRepository entityDefRepository;
    private final DataWorkflowInstanceRepository instanceRepository;
    private final RuleEngineService ruleEngineService;
    private final ObjectMapper objectMapper;

    private static final String ENTITY_TYPE = "WORKFLOW_RULE";

    public RuleResponse create(RuleCreateRequest request) {
        Long tenantId = TenantContext.getTenantIdOrDefault();

        // Validate entity exists
        entityDefRepository.findByIdAndTenantIdAndStatusNot(
                        request.getEntityDefinitionId(), tenantId, StatusConstants.DELETED)
                .orElseThrow(() -> new EntityNotFoundException("EntityDefinition", request.getEntityDefinitionId()));

        // Validate trigger type
        validateTriggerType(request.getTriggerType());

        // Check duplicate name
        if (ruleRepository.existsByTenantIdAndEntityTypeAndBigint01AndText01AndStatusNot(
                tenantId, ENTITY_TYPE, request.getEntityDefinitionId(), request.getName(), StatusConstants.DELETED)) {
            throw new DuplicateEntityException("AutomationRule", "name", request.getName());
        }

        // Validate FIELD_CHANGED has fieldChangedName
        if ("FIELD_CHANGED".equals(request.getTriggerType()) &&
                (request.getFieldChangedName() == null || request.getFieldChangedName().isBlank())) {
            throw new ValidationException("fieldChangedName is required for FIELD_CHANGED trigger type");
        }

        // Validate SCHEDULED has cronExpression
        if ("SCHEDULED".equals(request.getTriggerType()) &&
                (request.getCronExpression() == null || request.getCronExpression().isBlank())) {
            throw new ValidationException("cronExpression is required for SCHEDULED trigger type");
        }

        MetaWorkflowRule rule = new MetaWorkflowRule();
        rule.setTenantId(tenantId);
        rule.setEntityType(ENTITY_TYPE);
        rule.setName(request.getName());
        rule.setDescription(request.getDescription());
        rule.setEntityDefinitionId(request.getEntityDefinitionId());
        rule.setTriggerType(request.getTriggerType());
        rule.setFieldChangedName(request.getFieldChangedName());
        rule.setCronExpression(request.getCronExpression());
        rule.setConditionLogic(request.getConditionLogic() != null ? request.getConditionLogic() : "AND");
        rule.setErrorHandling(request.getErrorHandling() != null ? request.getErrorHandling() : "CONTINUE");
        rule.setConditionsJson(serializeJson(request.getConditions()));
        rule.setActionsJson(serializeJson(request.getActions()));
        rule.setIsActive(request.getActive() != null && request.getActive());
        rule.setMaxExecutionsPerHour(request.getMaxExecutionsPerHour());
        rule.setExecutionCount(0L);
        rule.setCreatedBy(TenantContext.getUserId());

        MetaWorkflowRule saved = ruleRepository.save(rule);
        log.info("Created automation rule: id={}, name='{}', entity={}", saved.getId(), saved.getName(),
                saved.getEntityDefinitionId());

        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<RuleResponse> findAll() {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        return ruleRepository.findAllByTenantIdAndEntityTypeAndStatusNot(
                        tenantId, ENTITY_TYPE, StatusConstants.DELETED)
                .stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public RuleResponse findById(Long id) {
        return toResponse(loadRule(id));
    }

    public RuleResponse update(Long id, RuleUpdateRequest request) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        MetaWorkflowRule rule = loadRule(id);

        if (request.getName() != null && !request.getName().equals(rule.getName())) {
            if (ruleRepository.existsByTenantIdAndEntityTypeAndBigint01AndText01AndIdNotAndStatusNot(
                    tenantId, ENTITY_TYPE, rule.getEntityDefinitionId(), request.getName(), id, StatusConstants.DELETED)) {
                throw new DuplicateEntityException("AutomationRule", "name", request.getName());
            }
            rule.setName(request.getName());
        }
        if (request.getDescription() != null) rule.setDescription(request.getDescription());
        if (request.getTriggerType() != null) {
            validateTriggerType(request.getTriggerType());
            rule.setTriggerType(request.getTriggerType());
        }
        if (request.getFieldChangedName() != null) rule.setFieldChangedName(request.getFieldChangedName());
        if (request.getCronExpression() != null) rule.setCronExpression(request.getCronExpression());
        if (request.getConditionLogic() != null) rule.setConditionLogic(request.getConditionLogic());
        if (request.getErrorHandling() != null) rule.setErrorHandling(request.getErrorHandling());
        if (request.getConditions() != null) rule.setConditionsJson(serializeJson(request.getConditions()));
        if (request.getActions() != null) rule.setActionsJson(serializeJson(request.getActions()));
        if (request.getMaxExecutionsPerHour() != null) rule.setMaxExecutionsPerHour(request.getMaxExecutionsPerHour());
        rule.setUpdatedBy(TenantContext.getUserId());

        MetaWorkflowRule saved = ruleRepository.save(rule);
        log.info("Updated automation rule: id={}, name='{}'", saved.getId(), saved.getName());
        return toResponse(saved);
    }

    public void delete(Long id) {
        MetaWorkflowRule rule = loadRule(id);
        rule.setStatus(StatusConstants.DELETED);
        ruleRepository.save(rule);
        log.info("Deleted automation rule: id={}, name='{}'", id, rule.getName());
    }

    public RuleResponse activate(Long id) {
        MetaWorkflowRule rule = loadRule(id);
        rule.setIsActive(true);
        ruleRepository.save(rule);
        log.info("Activated automation rule: id={}", id);
        return toResponse(rule);
    }

    public RuleResponse deactivate(Long id) {
        MetaWorkflowRule rule = loadRule(id);
        rule.setIsActive(false);
        ruleRepository.save(rule);
        log.info("Deactivated automation rule: id={}", id);
        return toResponse(rule);
    }

    public RuleExecutionResponse executeManually(Long id, Long recordId) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        Long userId = TenantContext.getUserId();
        MetaWorkflowRule rule = loadRule(id);

        return ruleEngineService.executeManually(rule, tenantId, userId,
                rule.getEntityDefinitionId(), recordId);
    }

    @Transactional(readOnly = true)
    public Page<RuleExecutionResponse> getExecutionHistory(Long ruleId, int page, int size) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        // Verify rule exists
        loadRule(ruleId);

        return instanceRepository.findAllByTenantIdAndBigint01AndStatusNot(
                        tenantId, ruleId, StatusConstants.DELETED,
                        PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt")))
                .map(this::instanceToResponse);
    }

    @Transactional(readOnly = true)
    public List<RuleResponse> findByEntityId(Long entityId) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        return ruleRepository.findAllByTenantIdAndEntityTypeAndBigint01AndStatusNot(
                        tenantId, ENTITY_TYPE, entityId, StatusConstants.DELETED)
                .stream().map(this::toResponse).toList();
    }

    private MetaWorkflowRule loadRule(Long id) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        return ruleRepository.findByIdAndTenantIdAndEntityTypeAndStatusNot(
                        id, tenantId, ENTITY_TYPE, StatusConstants.DELETED)
                .orElseThrow(() -> new EntityNotFoundException("AutomationRule", id));
    }

    private void validateTriggerType(String triggerType) {
        try {
            TriggerType.valueOf(triggerType);
        } catch (IllegalArgumentException e) {
            throw new ValidationException("Invalid trigger type: " + triggerType);
        }
    }

    private String serializeJson(Object obj) {
        if (obj == null) return null;
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (JsonProcessingException e) {
            throw new ValidationException("Failed to serialize JSON: " + e.getMessage());
        }
    }

    private List<RuleCondition> deserializeConditions(String json) {
        if (json == null || json.isBlank()) return Collections.emptyList();
        try {
            return objectMapper.readValue(json, objectMapper.getTypeFactory()
                    .constructCollectionType(List.class, RuleCondition.class));
        } catch (Exception e) {
            log.warn("Failed to deserialize conditions: {}", e.getMessage());
            return Collections.emptyList();
        }
    }

    private List<RuleAction> deserializeActions(String json) {
        if (json == null || json.isBlank()) return Collections.emptyList();
        try {
            return objectMapper.readValue(json, objectMapper.getTypeFactory()
                    .constructCollectionType(List.class, RuleAction.class));
        } catch (Exception e) {
            log.warn("Failed to deserialize actions: {}", e.getMessage());
            return Collections.emptyList();
        }
    }

    private RuleResponse toResponse(MetaWorkflowRule entity) {
        return RuleResponse.builder()
                .id(entity.getId())
                .name(entity.getName())
                .description(entity.getDescription())
                .entityDefinitionId(entity.getEntityDefinitionId())
                .triggerType(entity.getTriggerType())
                .fieldChangedName(entity.getFieldChangedName())
                .cronExpression(entity.getCronExpression())
                .conditionLogic(entity.getConditionLogic())
                .errorHandling(entity.getErrorHandling())
                .conditions(deserializeConditions(entity.getConditionsJson()))
                .actions(deserializeActions(entity.getActionsJson()))
                .active(Boolean.TRUE.equals(entity.getIsActive()))
                .executionCount(entity.getExecutionCount())
                .lastExecutionTime(entity.getLastExecutionTime() != null
                        ? Instant.ofEpochMilli(entity.getLastExecutionTime()).toString() : null)
                .maxExecutionsPerHour(entity.getMaxExecutionsPerHour())
                .workflowId(entity.getWorkflowId())
                .sortOrder(entity.getSortOrder())
                .status(entity.getStatus())
                .createdAt(entity.getCreatedAt() != null ? entity.getCreatedAt().toString() : null)
                .updatedAt(entity.getUpdatedAt() != null ? entity.getUpdatedAt().toString() : null)
                .createdBy(entity.getCreatedBy())
                .build();
    }

    @SuppressWarnings("unchecked")
    private RuleExecutionResponse instanceToResponse(DataWorkflowInstance instance) {
        List<Map<String, Object>> executionLog = Collections.emptyList();
        if (instance.getExecutionLogJson() != null) {
            try {
                executionLog = objectMapper.readValue(instance.getExecutionLogJson(),
                        objectMapper.getTypeFactory().constructCollectionType(List.class, Map.class));
            } catch (Exception ignored) {}
        }

        return RuleExecutionResponse.builder()
                .instanceId(instance.getId())
                .ruleId(instance.getRuleOrWorkflowId())
                .ruleName(instance.getRuleName())
                .entityId(instance.getEntityId())
                .recordId(instance.getRecordId())
                .instanceStatus(instance.getInstanceStatus())
                .errorMessage(instance.getErrorMessage())
                .startedAt(instance.getStartedAtEpoch() != null
                        ? Instant.ofEpochMilli(instance.getStartedAtEpoch()).toString() : null)
                .completedAt(instance.getCompletedAtEpoch() != null
                        ? Instant.ofEpochMilli(instance.getCompletedAtEpoch()).toString() : null)
                .executionLog(executionLog)
                .build();
    }
}
