package com.messenger.controller;

import com.messenger.dto.*;
import com.messenger.service.GroupService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/groups")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Groups", description = "Create and manage group chats")
@SecurityRequirement(name = "bearerAuth")
public class GroupController {

    private final GroupService groupService;

    // ── POST /api/groups ──────────────────────────────────────────────────────

    @PostMapping
    @Operation(summary = "Create a new group")
    public ResponseEntity<ApiResponse<GroupResponse>> createGroup(
            @Valid @RequestBody CreateGroupRequest request) {

        log.info("POST /api/groups – name='{}', createdBy={}", request.getName(), request.getCreatedBy());
        GroupResponse response = groupService.createGroup(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Group created.", response));
    }

    // ── GET /api/groups/{groupId} ─────────────────────────────────────────────

    @GetMapping("/{groupId}")
    @Operation(summary = "Get group details")
    public ResponseEntity<ApiResponse<GroupResponse>> getGroup(@PathVariable Long groupId) {
        return ResponseEntity.ok(ApiResponse.success("Group retrieved.",
                groupService.getGroupById(groupId)));
    }

    // ── GET /api/groups/user/{userId} ─────────────────────────────────────────

    @GetMapping("/user/{userId}")
    @Operation(summary = "Get all groups for a user")
    public ResponseEntity<ApiResponse<List<GroupResponse>>> getUserGroups(
            @PathVariable Long userId) {

        log.info("GET /api/groups/user/{}", userId);
        List<GroupResponse> groups = groupService.getGroupsForUser(userId);
        return ResponseEntity.ok(ApiResponse.success("Groups retrieved.", groups));
    }

    // ── POST /api/groups/members/add ──────────────────────────────────────────

    @PostMapping("/members/add")
    @Operation(summary = "Add a member to a group (admin only)")
    public ResponseEntity<ApiResponse<GroupResponse>> addMember(
            @Valid @RequestBody AddMemberRequest request) {

        log.info("POST /api/groups/members/add – group={}, user={}", request.getGroupId(), request.getUserId());
        GroupResponse response = groupService.addMember(request);
        return ResponseEntity.ok(ApiResponse.success("Member added.", response));
    }

    // ── POST /api/groups/members/remove ──────────────────────────────────────

    @PostMapping("/members/remove")
    @Operation(summary = "Remove a member from a group (admin only, or self-leave)")
    public ResponseEntity<ApiResponse<GroupResponse>> removeMember(
            @Valid @RequestBody AddMemberRequest request) {

        log.info("POST /api/groups/members/remove – group={}, user={}", request.getGroupId(), request.getUserId());
        GroupResponse response = groupService.removeMember(request);
        return ResponseEntity.ok(ApiResponse.success("Member removed.", response));
    }
}
