package com.platform.service.workflow;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.platform.common.constants.StatusConstants;
import com.platform.model.dto.workflow.RuleAction;
import com.platform.model.dto.workflow.RuleCondition;
import com.platform.model.dto.workflow.RuleExecutionResponse;
import com.platform.model.entity.DataEntity;
import com.platform.model.entity.DataWorkflowInstance;
import com.platform.model.entity.MetaFieldDefinition;
import com.platform.model.entity.MetaWorkflowRule;
import com.platform.repository.data.DataEntityRepository;
import com.platform.repository.workflow.DataWorkflowInstanceRepository;
import com.platform.repository.workflow.MetaWorkflowRuleRepository;
import com.platform.service.data.DynamicFieldMapper;
import com.platform.service.meta.MetaFieldDefinitionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class RuleEngineService {

    private final MetaWorkflowRuleRepository ruleRepository;
    private final DataWorkflowInstanceRepository instanceRepository;
    private final DataEntityRepository dataEntityRepository;
    private final MetaFieldDefinitionService fieldDefService;
    private final DynamicFieldMapper fieldMapper;
    private final RuleConditionEvaluator conditionEvaluator;
    private final RuleActionExecutor actionExecutor;
    private final ObjectMapper objectMapper;

    private static final String ENTITY_TYPE = "WORKFLOW_RULE";

    @Transactional
    public void evaluateRulesForEvent(Long tenantId, Long userId, Long entityId, Long recordId,
                                      String eventType, Map<String, Object> payload) {
        try {
            // Recursion guard: skip if this event was triggered by a rule action
            if (payload != null && Boolean.TRUE.equals(payload.get("triggeredByRule"))) {
                log.debug("Skipping rule evaluation for rule-triggered event: entityId={}, recordId={}",
                        entityId, recordId);
                return;
            }

            // Find active rules for this entity + trigger type
            List<MetaWorkflowRule> rules = ruleRepository
                    .findAllByTenantIdAndEntityTypeAndBigint01AndText02AndBigint04AndStatusNot(
                            tenantId, ENTITY_TYPE, entityId, eventType, 1L, StatusConstants.DELETED);

            if (rules.isEmpty()) return;

            log.debug("Found {} active rules for entityId={}, trigger={}",
                    rules.size(), entityId, eventType);

            // Load record data (for RECORD_DELETED, use payload since record is gone)
            Map<String, Object> recordData;
            if ("RECORD_DELETED".equals(eventType)) {
                recordData = payload != null ? payload : Collections.emptyMap();
            } else {
                recordData = loadRecordData(tenantId, entityId, recordId);
                if (recordData == null) {
                    log.warn("Record {} not found for rule evaluation", recordId);
                    return;
                }
            }

            // Evaluate each rule independently
            for (MetaWorkflowRule rule : rules) {
                evaluateSingleRule(rule, tenantId, userId, entityId, recordId, recordData, payload);
            }

        } catch (Exception e) {
            log.error("Rule evaluation failed for entityId={}, recordId={}: {}",
                    entityId, recordId, e.getMessage(), e);
        }
    }

    @Transactional
    public RuleExecutionResponse executeManually(MetaWorkflowRule rule, Long tenantId, Long userId,
                                                  Long entityId, Long recordId) {
        Map<String, Object> recordData = loadRecordData(tenantId, entityId, recordId);
        if (recordData == null) {
            return RuleExecutionResponse.builder()
                    .ruleId(rule.getId())
                    .ruleName(rule.getName())
                    .instanceStatus("FAILED")
                    .errorMessage("Record not found: " + recordId)
                    .build();
        }

        DataWorkflowInstance instance = createInstance(rule, tenantId, entityId, recordId, userId);
        List<Map<String, Object>> executionLog = executeActions(rule, entityId, recordId,
                recordData, tenantId, userId);
        completeInstance(instance, executionLog);
        updateRuleStats(rule);

        return buildResponse(instance, rule, entityId, recordId, executionLog);
    }

    private void evaluateSingleRule(MetaWorkflowRule rule, Long tenantId, Long userId,
                                    Long entityId, Long recordId,
                                    Map<String, Object> recordData,
                                    Map<String, Object> eventPayload) {
        try {
            // Parse conditions
            List<RuleCondition> conditions = parseConditions(rule.getConditionsJson());
            String logic = rule.getConditionLogic() != null ? rule.getConditionLogic() : "AND";

            // For FIELD_CHANGED trigger, check the specific field actually changed
            if ("FIELD_CHANGED".equals(rule.getTriggerType())) {
                if (!fieldActuallyChanged(rule.getFieldChangedName(), eventPayload)) {
                    return;
                }
            }

            // Evaluate conditions
            if (!conditionEvaluator.evaluate(conditions, recordData, logic)) {
                log.debug("Rule '{}' conditions not met for record {}", rule.getName(), recordId);
                return;
            }

            log.info("Rule '{}' (id={}) conditions met for record {}, executing actions",
                    rule.getName(), rule.getId(), recordId);

            // Create execution instance
            DataWorkflowInstance instance = createInstance(rule, tenantId, entityId, recordId, userId);

            // Execute actions
            List<Map<String, Object>> executionLog = executeActions(rule, entityId, recordId,
                    recordData, tenantId, userId);

            // Complete instance
            completeInstance(instance, executionLog);

            // Update rule stats
            updateRuleStats(rule);

        } catch (Exception e) {
            log.error("Failed to execute rule '{}' (id={}): {}",
                    rule.getName(), rule.getId(), e.getMessage(), e);
        }
    }

    private List<Map<String, Object>> executeActions(MetaWorkflowRule rule, Long entityId, Long recordId,
                                                     Map<String, Object> recordData,
                                                     Long tenantId, Long userId) {
        List<RuleAction> actions = parseActions(rule.getActionsJson());
        List<Map<String, Object>> executionLog = new ArrayList<>();

        for (RuleAction action : actions) {
            Map<String, Object> logEntry = actionExecutor.execute(
                    action, entityId, recordId, recordData, tenantId, userId);
            executionLog.add(logEntry);

            if ("FAILED".equals(logEntry.get("status"))
                    && "STOP_ON_ERROR".equals(rule.getErrorHandling())) {
                log.warn("Rule '{}' stopped on error at action {}", rule.getName(), action.getType());
                break;
            }
        }

        return executionLog;
    }

    private Map<String, Object> loadRecordData(Long tenantId, Long entityId, Long recordId) {
        DataEntity entity = dataEntityRepository
                .findByIdAndTenantIdAndEntityIdAndStatusNot(recordId, tenantId, entityId, StatusConstants.DELETED)
                .orElse(null);
        if (entity == null) return null;

        List<MetaFieldDefinition> fieldDefs = fieldDefService.getCachedFieldDefinitions(entityId);
        return fieldMapper.mapToResponse(entity, fieldDefs);
    }

    private DataWorkflowInstance createInstance(MetaWorkflowRule rule, Long tenantId,
                                                Long entityId, Long recordId, Long userId) {
        DataWorkflowInstance instance = new DataWorkflowInstance();
        instance.setTenantId(tenantId);
        instance.setEntityId(entityId);
        instance.setInstanceStatus("RUNNING");
        instance.setRuleOrWorkflowId(rule.getId());
        instance.setRecordId(recordId);
        instance.setTriggeredByUserId(userId);
        instance.setRuleName(rule.getName());
        instance.setStartedAtEpoch(Instant.now().toEpochMilli());
        return instanceRepository.save(instance);
    }

    private void completeInstance(DataWorkflowInstance instance, List<Map<String, Object>> executionLog) {
        boolean hasFailure = executionLog.stream()
                .anyMatch(log -> "FAILED".equals(log.get("status")));

        instance.setInstanceStatus(hasFailure ? "FAILED" : "COMPLETED");
        instance.setCompletedAtEpoch(Instant.now().toEpochMilli());

        try {
            instance.setExecutionLogJson(objectMapper.writeValueAsString(executionLog));
        } catch (Exception e) {
            log.warn("Failed to serialize execution log: {}", e.getMessage());
            instance.setExecutionLogJson("[]");
        }

        if (hasFailure) {
            executionLog.stream()
                    .filter(log -> "FAILED".equals(log.get("status")))
                    .findFirst()
                    .ifPresent(log -> instance.setErrorMessage((String) log.get("error")));
        }

        instanceRepository.save(instance);
    }

    private void updateRuleStats(MetaWorkflowRule rule) {
        rule.setExecutionCount((rule.getExecutionCount() != null ? rule.getExecutionCount() : 0L) + 1);
        rule.setLastExecutionTime(Instant.now().toEpochMilli());
        ruleRepository.save(rule);
    }

    private boolean fieldActuallyChanged(String fieldName, Map<String, Object> eventPayload) {
        if (fieldName == null || eventPayload == null) return false;
        Object changedFields = eventPayload.get("changedFields");
        if (changedFields instanceof List<?> list) {
            return list.contains(fieldName);
        }
        return false;
    }

    List<RuleCondition> parseConditions(String json) {
        if (json == null || json.isBlank()) return Collections.emptyList();
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (Exception e) {
            log.warn("Failed to parse conditions JSON: {}", e.getMessage());
            return Collections.emptyList();
        }
    }

    List<RuleAction> parseActions(String json) {
        if (json == null || json.isBlank()) return Collections.emptyList();
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (Exception e) {
            log.warn("Failed to parse actions JSON: {}", e.getMessage());
            return Collections.emptyList();
        }
    }

    private RuleExecutionResponse buildResponse(DataWorkflowInstance instance, MetaWorkflowRule rule,
                                                Long entityId, Long recordId,
                                                List<Map<String, Object>> executionLog) {
        return RuleExecutionResponse.builder()
                .instanceId(instance.getId())
                .ruleId(rule.getId())
                .ruleName(rule.getName())
                .entityId(entityId)
                .recordId(recordId)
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
