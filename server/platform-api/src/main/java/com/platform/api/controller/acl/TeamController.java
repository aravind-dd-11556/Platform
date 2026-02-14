package com.platform.api.controller.acl;

import com.platform.common.response.ApiResponse;
import com.platform.model.dto.team.*;
import com.platform.service.acl.TeamService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/teams")
@RequiredArgsConstructor
@Tag(name = "Teams", description = "Team management for group collaboration and access control")
public class TeamController {

    private final TeamService teamService;

    @GetMapping
    @Operation(summary = "List all teams")
    public ApiResponse<List<TeamResponse>> list() {
        return ApiResponse.success(teamService.listAll());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get team by ID")
    public ApiResponse<TeamResponse> get(@PathVariable Long id) {
        return ApiResponse.success(teamService.getById(id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create team")
    public ApiResponse<TeamResponse> create(@Valid @RequestBody TeamRequest request) {
        return ApiResponse.success(teamService.create(request));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update team")
    public ApiResponse<TeamResponse> update(@PathVariable Long id, @Valid @RequestBody TeamRequest request) {
        return ApiResponse.success(teamService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Delete team")
    public void delete(@PathVariable Long id) {
        teamService.delete(id);
    }

    // --- Member management ---

    @GetMapping("/{id}/members")
    @Operation(summary = "List team members")
    public ApiResponse<List<TeamMemberResponse>> getMembers(@PathVariable Long id) {
        return ApiResponse.success(teamService.getMembers(id));
    }

    @PostMapping("/{id}/members")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Add member to team")
    public ApiResponse<TeamMemberResponse> addMember(@PathVariable Long id, @Valid @RequestBody TeamMemberRequest request) {
        return ApiResponse.success(teamService.addMember(id, request));
    }

    @DeleteMapping("/{id}/members/{userId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Remove member from team")
    public void removeMember(@PathVariable Long id, @PathVariable Long userId) {
        teamService.removeMember(id, userId);
    }
}
