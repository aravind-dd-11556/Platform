package com.platform.service.aspect;

import com.platform.common.context.TenantContext;
import com.platform.common.exception.PlatformException;
import com.platform.model.enums.AuditAction;
import com.platform.model.enums.AuditCategory;
import com.platform.service.audit.AuditEntry;
import com.platform.service.audit.AuditService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.AfterReturning;
import org.aspectj.lang.annotation.AfterThrowing;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.util.Map;

@Aspect
@Component
@Slf4j
@RequiredArgsConstructor
@ConditionalOnProperty(name = "platform.audit.enabled", havingValue = "true", matchIfMissing = true)
public class AuditAspect {

    private final AuditService auditService;

    // --- Record CRUD ---

    @AfterReturning(pointcut = "execution(* com.platform.service.data.RecordService.create(..))",
                    returning = "result")
    public void auditRecordCreate(JoinPoint jp, Object result) {
        try {
            Object[] args = jp.getArgs();
            Long entityId = (Long) args[0];
            auditService.log(AuditEntry.builder()
                    .action(AuditAction.RECORD_CREATE.name())
                    .category(AuditCategory.DATA.name())
                    .resourceType("RECORD")
                    .resourceId(extractRecordId(result))
                    .description("Created record in entity " + entityId)
                    .build());
        } catch (Exception e) {
            log.debug("Audit capture failed for record create", e);
        }
    }

    @AfterReturning(pointcut = "execution(* com.platform.service.data.RecordService.update(..))",
                    returning = "result")
    public void auditRecordUpdate(JoinPoint jp, Object result) {
        try {
            Object[] args = jp.getArgs();
            Long entityId = (Long) args[0];
            Long recordId = (Long) args[1];
            auditService.log(AuditEntry.builder()
                    .action(AuditAction.RECORD_UPDATE.name())
                    .category(AuditCategory.DATA.name())
                    .resourceType("RECORD")
                    .resourceId(String.valueOf(recordId))
                    .description("Updated record in entity " + entityId)
                    .build());
        } catch (Exception e) {
            log.debug("Audit capture failed for record update", e);
        }
    }

    @AfterReturning("execution(* com.platform.service.data.RecordService.delete(..))")
    public void auditRecordDelete(JoinPoint jp) {
        try {
            Object[] args = jp.getArgs();
            Long entityId = (Long) args[0];
            Long recordId = (Long) args[1];
            auditService.log(AuditEntry.builder()
                    .action(AuditAction.RECORD_DELETE.name())
                    .category(AuditCategory.DATA.name())
                    .resourceType("RECORD")
                    .resourceId(String.valueOf(recordId))
                    .description("Deleted record in entity " + entityId)
                    .build());
        } catch (Exception e) {
            log.debug("Audit capture failed for record delete", e);
        }
    }

    // --- ACL Changes ---

    @AfterReturning("execution(* com.platform.service.acl.EntityAccessService.create*(..)) || " +
                    "execution(* com.platform.service.acl.EntityAccessService.update*(..)) || " +
                    "execution(* com.platform.service.acl.EntityAccessService.delete*(..))")
    public void auditAclChange(JoinPoint jp) {
        try {
            String method = jp.getSignature().getName();
            AuditAction action = method.startsWith("create") ? AuditAction.ENTITY_ACCESS_CREATE
                    : method.startsWith("update") ? AuditAction.ENTITY_ACCESS_UPDATE
                    : AuditAction.ENTITY_ACCESS_DELETE;
            auditService.log(AuditEntry.builder()
                    .action(action.name())
                    .category(AuditCategory.ACL.name())
                    .resourceType("ENTITY_ACCESS")
                    .description("ACL change: " + method)
                    .build());
        } catch (Exception e) {
            log.debug("Audit capture failed for ACL change", e);
        }
    }

    // --- Security Policy Changes ---

    @AfterReturning("execution(* com.platform.service.acl.SecurityPolicyService.update*(..))")
    public void auditSecurityPolicyChange(JoinPoint jp) {
        try {
            auditService.log(AuditEntry.builder()
                    .action(AuditAction.SECURITY_POLICY_UPDATE.name())
                    .category(AuditCategory.CONFIG.name())
                    .resourceType("SECURITY_POLICY")
                    .description("Security policy updated")
                    .build());
        } catch (Exception e) {
            log.debug("Audit capture failed for security policy change", e);
        }
    }

    // --- Entity Schema Changes ---

    @AfterReturning("execution(* com.platform.service.meta.MetaEntityDefinitionService.create(..)) || " +
                    "execution(* com.platform.service.meta.MetaEntityDefinitionService.update(..))")
    public void auditEntitySchemaChange(JoinPoint jp) {
        try {
            String method = jp.getSignature().getName();
            AuditAction action = method.equals("create") ? AuditAction.ENTITY_CREATE : AuditAction.ENTITY_UPDATE;
            auditService.log(AuditEntry.builder()
                    .action(action.name())
                    .category(AuditCategory.CONFIG.name())
                    .resourceType("ENTITY_DEFINITION")
                    .description("Entity definition " + method)
                    .build());
        } catch (Exception e) {
            log.debug("Audit capture failed for entity schema change", e);
        }
    }

    // --- Field Definition Changes ---

    @AfterReturning("execution(* com.platform.service.meta.MetaFieldDefinitionService.create(..)) || " +
                    "execution(* com.platform.service.meta.MetaFieldDefinitionService.update(..))")
    public void auditFieldSchemaChange(JoinPoint jp) {
        try {
            String method = jp.getSignature().getName();
            AuditAction action = method.equals("create") ? AuditAction.FIELD_CREATE : AuditAction.FIELD_UPDATE;
            auditService.log(AuditEntry.builder()
                    .action(action.name())
                    .category(AuditCategory.CONFIG.name())
                    .resourceType("FIELD_DEFINITION")
                    .description("Field definition " + method)
                    .build());
        } catch (Exception e) {
            log.debug("Audit capture failed for field schema change", e);
        }
    }

    // --- Access Denied Events ---

    @AfterThrowing(pointcut = "within(com.platform.service..*)", throwing = "ex")
    public void auditAccessDenied(JoinPoint jp, PlatformException ex) {
        if (ex.getHttpStatus() == HttpStatus.FORBIDDEN) {
            try {
                auditService.log(AuditEntry.builder()
                        .action("ACCESS_DENIED")
                        .category(AuditCategory.ACL.name())
                        .resourceType(jp.getTarget().getClass().getSimpleName())
                        .description("Access denied: " + ex.getMessage())
                        .status("DENIED")
                        .build());
            } catch (Exception e) {
                log.debug("Audit capture failed for access denied", e);
            }
        }
    }

    @SuppressWarnings("unchecked")
    private String extractRecordId(Object result) {
        if (result instanceof Map) {
            Object id = ((Map<String, Object>) result).get("id");
            return id != null ? String.valueOf(id) : null;
        }
        return null;
    }
}
