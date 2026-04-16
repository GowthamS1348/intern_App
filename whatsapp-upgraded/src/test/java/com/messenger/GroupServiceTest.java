package com.messenger;

import com.messenger.dto.*;
import com.messenger.entity.*;
import com.messenger.exception.MessageException;
import com.messenger.repository.*;
import com.messenger.service.GroupService;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class GroupServiceTest {

    @Mock private GroupRepository       groupRepository;
    @Mock private GroupMemberRepository groupMemberRepository;
    @Mock private UserRepository        userRepository;

    @InjectMocks private GroupService groupService;

    private User creator, member;
    private Group group;

    @BeforeEach
    void setUp() {
        creator = User.builder().id(1L).username("alice").fullName("Alice").build();
        member  = User.builder().id(2L).username("bob").fullName("Bob").build();
        group   = Group.builder().id(10L).name("Dev Team").createdBy(creator).isActive(true).build();
    }

    // ── Create Group ──────────────────────────────────────────────────────────

    @Test
    @DisplayName("createGroup: creates group, adds creator as ADMIN")
    void createGroup_success() {
        CreateGroupRequest req = new CreateGroupRequest("Dev Team", 1L, List.of(2L));
        when(userRepository.findById(1L)).thenReturn(Optional.of(creator));
        when(userRepository.findById(2L)).thenReturn(Optional.of(member));
        when(groupRepository.save(any(Group.class))).thenReturn(group);
        when(groupMemberRepository.findByGroupId(10L)).thenReturn(List.of(
                GroupMember.builder().user(creator).group(group).role(GroupMember.MemberRole.ADMIN).build(),
                GroupMember.builder().user(member).group(group).role(GroupMember.MemberRole.MEMBER).build()
        ));

        GroupResponse response = groupService.createGroup(req);

        assertThat(response.getName()).isEqualTo("Dev Team");
        assertThat(response.getMemberCount()).isEqualTo(2);
        verify(groupMemberRepository, times(2)).save(any(GroupMember.class));
    }

    @Test
    @DisplayName("createGroup: unknown creator throws UserNotFoundException")
    void createGroup_unknownCreator_throws() {
        CreateGroupRequest req = new CreateGroupRequest("Dev Team", 99L, null);
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> groupService.createGroup(req))
                .isInstanceOf(com.messenger.exception.UserNotFoundException.class);
    }

    // ── Add Member ────────────────────────────────────────────────────────────

    @Test
    @DisplayName("addMember: admin can add a new member")
    void addMember_byAdmin_success() {
        AddMemberRequest req = new AddMemberRequest(10L, 1L, 2L);
        GroupMember adminMembership = GroupMember.builder()
                .user(creator).group(group).role(GroupMember.MemberRole.ADMIN).build();

        when(groupRepository.findById(10L)).thenReturn(Optional.of(group));
        when(userRepository.findById(1L)).thenReturn(Optional.of(creator));
        when(userRepository.findById(2L)).thenReturn(Optional.of(member));
        when(groupMemberRepository.findByGroupIdAndUserId(10L, 1L))
                .thenReturn(Optional.of(adminMembership));
        when(groupMemberRepository.existsByGroupIdAndUserId(10L, 2L)).thenReturn(false);
        when(groupRepository.findById(10L)).thenReturn(Optional.of(group));
        when(groupMemberRepository.findByGroupId(10L)).thenReturn(List.of(adminMembership));

        GroupResponse response = groupService.addMember(req);
        assertThat(response).isNotNull();
        verify(groupMemberRepository).save(any(GroupMember.class));
    }

    @Test
    @DisplayName("addMember: non-admin cannot add members")
    void addMember_nonAdmin_throws() {
        AddMemberRequest req = new AddMemberRequest(10L, 2L, 3L);
        GroupMember regularMember = GroupMember.builder()
                .user(member).group(group).role(GroupMember.MemberRole.MEMBER).build();

        when(groupRepository.findById(10L)).thenReturn(Optional.of(group));
        when(userRepository.findById(2L)).thenReturn(Optional.of(member));
        when(userRepository.findById(3L)).thenReturn(Optional.of(
                User.builder().id(3L).username("carol").build()));
        when(groupMemberRepository.findByGroupIdAndUserId(10L, 2L))
                .thenReturn(Optional.of(regularMember));

        assertThatThrownBy(() -> groupService.addMember(req))
                .isInstanceOf(MessageException.class)
                .hasMessageContaining("admins");
    }

    @Test
    @DisplayName("addMember: already a member throws MessageException")
    void addMember_alreadyMember_throws() {
        AddMemberRequest req = new AddMemberRequest(10L, 1L, 2L);
        GroupMember adminMembership = GroupMember.builder()
                .user(creator).group(group).role(GroupMember.MemberRole.ADMIN).build();

        when(groupRepository.findById(10L)).thenReturn(Optional.of(group));
        when(userRepository.findById(1L)).thenReturn(Optional.of(creator));
        when(userRepository.findById(2L)).thenReturn(Optional.of(member));
        when(groupMemberRepository.findByGroupIdAndUserId(10L, 1L))
                .thenReturn(Optional.of(adminMembership));
        when(groupMemberRepository.existsByGroupIdAndUserId(10L, 2L)).thenReturn(true);

        assertThatThrownBy(() -> groupService.addMember(req))
                .isInstanceOf(MessageException.class)
                .hasMessageContaining("already a member");
    }
}
