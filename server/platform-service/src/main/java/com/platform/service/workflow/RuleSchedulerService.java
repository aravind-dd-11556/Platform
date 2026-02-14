package com.platform.service.workflow;

import com.platform.common.constants.StatusConstants;
import com.platform.common.context.TenantContext;
import com.platform.model.entity.MetaWorkflowRule;
import com.platform.repository.workflow.MetaWorkflowRuleRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.scheduling.support.CronExpression;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
@ConditionalOnProperty(name = "platform.workflow.scheduler.enabled", havingValue = "true", matchIfMissing = false)
public class RuleSchedulerService {

    private final MetaWorkflowRuleRepository ruleRepository;
    private final RuleEngineService ruleEngineService;

    private static final String ENTITY_TYPE = "WORKFLOW_RULE";

    @Scheduled(fixedDelayString = "${platform.workflow.scheduler.interval-ms:60000}")
    public void checkScheduledRules() {
        List<MetaWorkflowRule> scheduledRules = ruleRepository
                .findAllByEntityTypeAndText02AndBigint04AndStatusNot(
                        ENTITY_TYPE, "SCHEDULED", 1L, StatusConstants.DELETED);

        if (scheduledRules.isEmpty()) return;

        LocalDateTime now = LocalDateTime.now();

        for (MetaWorkflowRule rule : scheduledRules) {
            try {
                if (shouldExecuteNow(rule.getCronExpression(), now)) {
                    log.info("Scheduled rule '{}' (id={}) triggered at {}", rule.getName(), rule.getId(), now);
                    executeScheduledRule(rule);
                }
            } catch (Exception e) {
                log.error("Failed to check/execute scheduled rule '{}' (id={}): {}",
                        rule.getName(), rule.getId(), e.getMessage(), e);
            }
        }
    }

    private boolean shouldExecuteNow(String cronExpression, LocalDateTime now) {
        if (cronExpression == null || cronExpression.isBlank()) return false;
        try {
            CronExpression cron = CronExpression.parse(cronExpression);
            LocalDateTime next = cron.next(now.minusMinutes(1).truncatedTo(ChronoUnit.MINUTES));
            if (next == null) return false;
            // Check if the next execution time falls within the current minute
            return !next.isAfter(now);
        } catch (Exception e) {
            log.warn("Invalid cron expression '{}': {}", cronExpression, e.getMessage());
            return false;
        }
    }

    private void executeScheduledRule(MetaWorkflowRule rule) {
        try {
            TenantContext.setTenantId(rule.getTenantId());
            TenantContext.setSystemExecution(true);

            // Scheduled rules execute without a specific record context.
            // They fire with recordId=null — the rule engine handles this.
            ruleEngineService.evaluateRulesForEvent(
                    rule.getTenantId(), null, rule.getEntityDefinitionId(),
                    null, "SCHEDULED", null);
        } finally {
            TenantContext.clear();
        }
    }
}
