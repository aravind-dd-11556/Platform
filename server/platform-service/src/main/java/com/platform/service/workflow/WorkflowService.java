package com.platform.service.workflow;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.platform.common.constants.StatusConstants;
import com.platform.common.context.TenantContext;
import com.platform.common.exception.DuplicateEntityException;
import com.platform.common.exception.EntityNotFoundException;
import com.platform.common.exception.ValidationException;
import com.platform.model.dto.workflow.RuleCondition;
import com.platform.model.dto.workflow.WorkflowCreateRequest;
import com.platform.model.dto.workflow.WorkflowResponse;
import com.platform.model.dto.workflow.WorkflowUpdateRequest;
import com.platform.model.entity.MetaWorkflow;
import com.platform.model.enums.TriggerType;
import com.platform.repository.meta.MetaEntityDefinitionRepository;
import com.platform.repository.workflow.MetaWorkflowRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.List;

@Service
@Transactional
@RequiredArgsConstructor
@Slf4j
public class WorkflowService {

    private final MetaWorkflowRepository workflowRepository;
    private final MetaEntityDefinitionRepository entityDefRepository;
    private final ObjectMapper objectMapper;

    private static final String ENTITY_TYPE = "WORKFLOW";

    public WorkflowResponse create(WorkflowCreateRequest request) {
        Long tenantId = TenantContext.getTenantIdOrDefault();

        entityDefRepository.findByIdAndTenantIdAndStatusNot(
                        request.getEntityDefinitionId(), tenantId, StatusConstants.DELETED)
                .orElseThrow(() -> new EntityNotFoundException("EntityDefinition", request.getEntityDefinitionId()));

        validateTriggerType(request.getTriggerType());

        if (workflowRepository.existsByTenantIdAndEntityTypeAndText01AndStatusNot(
                tenantId, ENTITY_TYPE, request.getName(), StatusConstants.DELETED)) {
            throw new DuplicateEntityException("Workflow", "name", request.getName());
        }

        MetaWorkflow workflow = new MetaWorkflow();
        workflow.setTenantId(tenantId);
        workflow.setEntityType(ENTITY_TYPE);
        workflow.setName(request.getName());
        workflow.setDescription(request.getDescription());
        workflow.setEntityDefinitionId(request.getEntityDefinitionId());
        workflow.setTriggerType(request.getTriggerType());
        workflow.setFieldChangedName(request.getFieldChangedName());
        workflow.setCronExpression(request.getCronExpression());
        workflow.setConditionLogic(request.getConditionLogic() != null ? request.getConditionLogic() : "AND");
        workflow.setConditionsJson(serializeJson(request.getConditions()));
        workflow.setStepsJson(request.getStepsJson());
        workflow.setIsActive(request.getActive() != null && request.getActive());
        workflow.setTimeoutMinutes(request.getTimeoutMinutes());
        workflow.setExecutionCount(0L);
        workflow.setCreatedBy(TenantContext.getUserId());

        MetaWorkflow saved = workflowRepository.save(workflow);
        log.info("Created workflow: id={}, name='{}'", saved.getId(), saved.getName());
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<WorkflowResponse> findAll() {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        return workflowRepository.findAllByTenantIdAndEntityTypeAndStatusNot(
                        tenantId, ENTITY_TYPE, StatusConstants.DELETED)
                .stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public WorkflowResponse findById(Long id) {
        return toResponse(loadWorkflow(id));
    }

    public WorkflowResponse update(Long id, WorkflowUpdateRequest request) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        MetaWorkflow workflow = loadWorkflow(id);

        if (request.getName() != null && !request.getName().equals(workflow.getName())) {
            if (workflowRepository.existsByTenantIdAndEntityTypeAndText01AndIdNotAndStatusNot(
                    tenantId, ENTITY_TYPE, request.getName(), id, StatusConstants.DELETED)) {
                throw new DuplicateEntityException("Workflow", "name", request.getName());
            }
            workflow.setName(request.getName());
        }
        if (request.getDescription() != null) workflow.setDescription(request.getDescription());
        if (request.getTriggerType() != null) {
            validateTriggerType(request.getTriggerType());
            workflow.setTriggerType(request.getTriggerType());
        }
        if (request.getFieldChangedName() != null) workflow.setFieldChangedName(request.getFieldChangedName());
        if (request.getCronExpression() != null) workflow.setCronExpression(request.getCronExpression());
        if (request.getConditionLogic() != null) workflow.setConditionLogic(request.getConditionLogic());
        if (request.getConditions() != null) workflow.setConditionsJson(serializeJson(request.getConditions()));
        if (request.getStepsJson() != null) workflow.setStepsJson(request.getStepsJson());
        if (request.getTimeoutMinutes() != null) workflow.setTimeoutMinutes(request.getTimeoutMinutes());
        workflow.setUpdatedBy(TenantContext.getUserId());

        MetaWorkflow saved = workflowRepository.save(workflow);
        log.info("Updated workflow: id={}, name='{}'", saved.getId(), saved.getName());
        return toResponse(saved);
    }

    public void delete(Long id) {
        MetaWorkflow workflow = loadWorkflow(id);
        workflow.setStatus(StatusConstants.DELETED);
        workflowRepository.save(workflow);
        log.info("Deleted workflow: id={}", id);
    }

    public WorkflowResponse activate(Long id) {
        MetaWorkflow workflow = loadWorkflow(id);
        workflow.setIsActive(true);
        workflowRepository.save(workflow);
        log.info("Activated workflow: id={}", id);
        return toResponse(workflow);
    }

    public WorkflowResponse deactivate(Long id) {
        MetaWorkflow workflow = loadWorkflow(id);
        workflow.setIsActive(false);
        workflowRepository.save(workflow);
        log.info("Deactivated workflow: id={}", id);
        return toResponse(workflow);
    }

    private MetaWorkflow loadWorkflow(Long id) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        return workflowRepository.findByIdAndTenantIdAndEntityTypeAndStatusNot(
                        id, tenantId, ENTITY_TYPE, StatusConstants.DELETED)
                .orElseThrow(() -> new EntityNotFoundException("Workflow", id));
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
            return Collections.emptyList();
        }
    }

    private WorkflowResponse toResponse(MetaWorkflow entity) {
        return WorkflowResponse.builder()
                .id(entity.getId())
                .name(entity.getName())
                .description(entity.getDescription())
                .entityDefinitionId(entity.getEntityDefinitionId())
                .triggerType(entity.getTriggerType())
                .fieldChangedName(entity.getFieldChangedName())
                .cronExpression(entity.getCronExpression())
                .conditionLogic(entity.getConditionLogic())
                .conditions(deserializeConditions(entity.getConditionsJson()))
                .stepsJson(entity.getStepsJson())
                .active(Boolean.TRUE.equals(entity.getIsActive()))
                .executionCount(entity.getExecutionCount())
                .timeoutMinutes(entity.getTimeoutMinutes())
                .status(entity.getStatus())
                .createdAt(entity.getCreatedAt() != null ? entity.getCreatedAt().toString() : null)
                .updatedAt(entity.getUpdatedAt() != null ? entity.getUpdatedAt().toString() : null)
                .createdBy(entity.getCreatedBy())
                .build();
    }
}
