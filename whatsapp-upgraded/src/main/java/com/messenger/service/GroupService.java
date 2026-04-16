package com.messenger.service;

import com.messenger.dto.*;
import com.messenger.entity.*;
import com.messenger.exception.MessageException;
import com.messenger.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class GroupService {

    private final GroupRepository       groupRepository;
    private final GroupMemberRepository groupMemberRepository;
    private final UserRepository        userRepository;

    // ── Create Group ──────────────────────────────────────────────────────────

    @Transactional
    public GroupResponse createGroup(CreateGroupRequest request) {
        User creator = getUser(request.getCreatedBy());

        Group group = Group.builder()
                .name(request.getName())
                .createdBy(creator)
                .isActive(true)
                .build();

        Group saved = groupRepository.save(group);

        // Add creator as ADMIN
        addMemberInternal(saved, creator, GroupMember.MemberRole.ADMIN);

        // Add optional initial members
        if (request.getMemberIds() != null) {
            for (Long memberId : request.getMemberIds()) {
                if (!memberId.equals(creator.getId())) {
                    User member = getUser(memberId);
                    addMemberInternal(saved, member, GroupMember.MemberRole.MEMBER);
                }
            }
        }

        log.info("Group created: id={}, name='{}', createdBy={}", saved.getId(), saved.getName(), creator.getUsername());
        return toGroupResponse(saved);
    }

    // ── Add Member ────────────────────────────────────────────────────────────

    @Transactional
    public GroupResponse addMember(AddMemberRequest request) {
        Group group    = getGroup(request.getGroupId());
        User requester = getUser(request.getRequesterId());
        User newMember = getUser(request.getUserId());

        // Only ADMIN can add members
        GroupMember requesterMembership = groupMemberRepository
                .findByGroupIdAndUserId(group.getId(), requester.getId())
                .orElseThrow(() -> new MessageException("You are not a member of this group."));

        if (requesterMembership.getRole() != GroupMember.MemberRole.ADMIN) {
            throw new MessageException("Only admins can add members.");
        }

        if (groupMemberRepository.existsByGroupIdAndUserId(group.getId(), newMember.getId())) {
            throw new MessageException("User is already a member of this group.");
        }

        addMemberInternal(group, newMember, GroupMember.MemberRole.MEMBER);
        log.info("Added user={} to group={}", newMember.getUsername(), group.getName());

        return toGroupResponse(groupRepository.findById(group.getId()).orElseThrow());
    }

    // ── Remove Member ─────────────────────────────────────────────────────────

    @Transactional
    public GroupResponse removeMember(AddMemberRequest request) {
        Group group    = getGroup(request.getGroupId());
        User requester = getUser(request.getRequesterId());
        User target    = getUser(request.getUserId());

        GroupMember requesterMembership = groupMemberRepository
                .findByGroupIdAndUserId(group.getId(), requester.getId())
                .orElseThrow(() -> new MessageException("You are not a member of this group."));

        boolean isSelfLeave = requester.getId().equals(target.getId());
        if (!isSelfLeave && requesterMembership.getRole() != GroupMember.MemberRole.ADMIN) {
            throw new MessageException("Only admins can remove other members.");
        }

        if (!groupMemberRepository.existsByGroupIdAndUserId(group.getId(), target.getId())) {
            throw new MessageException("User is not a member of this group.");
        }

        groupMemberRepository.deleteByGroupIdAndUserId(group.getId(), target.getId());
        log.info("Removed user={} from group={}", target.getUsername(), group.getName());

        return toGroupResponse(groupRepository.findById(group.getId()).orElseThrow());
    }

    // ── Get Groups for User ───────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public List<GroupResponse> getGroupsForUser(Long userId) {
        return groupRepository.findGroupsByUserId(userId)
                .stream().map(this::toGroupResponse).collect(Collectors.toList());
    }

    // ── Get Group By ID ───────────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public GroupResponse getGroupById(Long groupId) {
        return toGroupResponse(getGroup(groupId));
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private void addMemberInternal(Group group, User user, GroupMember.MemberRole role) {
        GroupMember member = GroupMember.builder()
                .group(group).user(user).role(role).build();
        groupMemberRepository.save(member);
    }

    private Group getGroup(Long groupId) {
        return groupRepository.findById(groupId)
                .orElseThrow(() -> new MessageException("Group not found: " + groupId));
    }

    private User getUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new com.messenger.exception.UserNotFoundException(userId));
    }

    // ── DTO Mapper ────────────────────────────────────────────────────────────

    public GroupResponse toGroupResponse(Group group) {
        List<GroupMember> members = groupMemberRepository.findByGroupId(group.getId());

        List<GroupResponse.GroupMemberResponse> memberDtos = members.stream()
                .map(gm -> GroupResponse.GroupMemberResponse.builder()
                        .userId(gm.getUser().getId())
                        .username(gm.getUser().getUsername())
                        .fullName(gm.getUser().getFullName())
                        .role(gm.getRole())
                        .joinedAt(gm.getJoinedAt())
                        .build())
                .collect(Collectors.toList());

        return GroupResponse.builder()
                .id(group.getId())
                .name(group.getName())
                .createdById(group.getCreatedBy().getId())
                .createdByUsername(group.getCreatedBy().getUsername())
                .groupIconUrl(group.getGroupIconUrl())
                .memberCount(memberDtos.size())
                .createdAt(group.getCreatedAt())
                .members(memberDtos)
                .build();
    }
}
