package com.platform.api.controller.meta;

import com.platform.common.response.ApiResponse;
import com.platform.model.dto.workflow.RuleResponse;
import com.platform.service.workflow.AutomationRuleService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/meta/entities/{entityId}/rules")
@RequiredArgsConstructor
@Tag(name = "Meta - Entity Rules", description = "Get automation rules for a specific entity")
public class EntityRulesController {

    private final AutomationRuleService service;

    @GetMapping
    @Operation(summary = "Get all automation rules for an entity")
    public ApiResponse<List<RuleResponse>> getRulesForEntity(@PathVariable Long entityId) {
        return ApiResponse.success(service.findByEntityId(entityId));
    }
}
