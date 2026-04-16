package com.messenger.dto;

import com.messenger.entity.GroupMember;
import lombok.*;

import java.time.LocalDateTime;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class GroupResponse {
    private Long id;
    private String name;
    private Long createdById;
    private String createdByUsername;
    private String groupIconUrl;
    private int memberCount;
    private LocalDateTime createdAt;
    private List<GroupMemberResponse> members;

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class GroupMemberResponse {
        private Long userId;
        private String username;
        private String fullName;
        private GroupMember.MemberRole role;
        private LocalDateTime joinedAt;
    }
}
