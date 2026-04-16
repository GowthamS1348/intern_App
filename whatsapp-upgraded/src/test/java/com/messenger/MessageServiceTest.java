package com.messenger;

import com.messenger.dto.*;
import com.messenger.entity.*;
import com.messenger.exception.MessageException;
import com.messenger.repository.*;
import com.messenger.service.MessageService;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.*;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MessageServiceTest {

    @Mock private MessageRepository messageRepository;
    @Mock private UserRepository    userRepository;
    @Mock private GroupRepository   groupRepository;

    @InjectMocks private MessageService messageService;

    private User sender, receiver;

    @BeforeEach
    void setUp() {
        sender   = User.builder().id(1L).username("alice").build();
        receiver = User.builder().id(2L).username("bob").build();
    }

    // ── Send Message ──────────────────────────────────────────────────────────

    @Test
    @DisplayName("sendMessage: saves and returns MessageResponse")
    void sendMessage_success() {
        SendMessageRequest req = new SendMessageRequest(1L, 2L, null, "Hello Bob",
                Message.MessageType.TEXT, null);

        when(userRepository.findById(1L)).thenReturn(Optional.of(sender));
        when(userRepository.findById(2L)).thenReturn(Optional.of(receiver));

        Message saved = Message.builder().id(10L).sender(sender).receiver(receiver)
                .content("Hello Bob").status(Message.MessageStatus.SENT).build();
        when(messageRepository.save(any(Message.class))).thenReturn(saved);

        MessageResponse response = messageService.sendMessage(req);

        assertThat(response.getId()).isEqualTo(10L);
        assertThat(response.getContent()).isEqualTo("Hello Bob");
        assertThat(response.getStatus()).isEqualTo(Message.MessageStatus.SENT);
    }

    @Test
    @DisplayName("sendMessage: no receiverId and no groupId throws MessageException")
    void sendMessage_noTarget_throws() {
        SendMessageRequest req = new SendMessageRequest(1L, null, null, "Hello",
                Message.MessageType.TEXT, null);

        assertThatThrownBy(() -> messageService.sendMessage(req))
                .isInstanceOf(MessageException.class)
                .hasMessageContaining("receiverId or groupId");
    }

    @Test
    @DisplayName("sendMessage: sender == receiver throws MessageException")
    void sendMessage_selfMessage_throws() {
        SendMessageRequest req = new SendMessageRequest(1L, 1L, null, "Hi me",
                Message.MessageType.TEXT, null);
        when(userRepository.findById(1L)).thenReturn(Optional.of(sender));

        assertThatThrownBy(() -> messageService.sendMessage(req))
                .isInstanceOf(MessageException.class)
                .hasMessageContaining("yourself");
    }

    // ── Get Chat History ──────────────────────────────────────────────────────

    @Test
    @DisplayName("getChatHistory: returns paginated result and marks messages SEEN")
    void getChatHistory_success() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(sender));
        when(userRepository.findById(2L)).thenReturn(Optional.of(receiver));

        Message msg = Message.builder().id(5L).sender(sender).receiver(receiver)
                .content("Hey").status(Message.MessageStatus.DELIVERED).build();
        Page<Message> page = new PageImpl<>(List.of(msg));

        when(messageRepository.findConversation(eq(1L), eq(2L), any(Pageable.class)))
                .thenReturn(page);
        when(messageRepository.countUnreadMessages(1L, 2L)).thenReturn(1L);

        ChatHistoryResponse history = messageService.getChatHistory(1L, 2L, 0, 20);

        assertThat(history.getMessages()).hasSize(1);
        assertThat(history.getUnreadCount()).isEqualTo(1L);
        verify(messageRepository).markMessagesAsSeen(eq(1L), eq(2L), any());
    }

    // ── Status Update ─────────────────────────────────────────────────────────

    @Test
    @DisplayName("updateMessageStatus: SENT → DELIVERED")
    void updateStatus_sentToDelivered() {
        Message msg = Message.builder().id(1L).sender(sender).receiver(receiver)
                .content("Hi").status(Message.MessageStatus.SENT).build();
        when(messageRepository.findById(1L)).thenReturn(Optional.of(msg));
        when(messageRepository.save(any())).thenReturn(msg);

        MessageResponse response = messageService.updateMessageStatus(1L, Message.MessageStatus.DELIVERED);
        assertThat(response.getStatus()).isEqualTo(Message.MessageStatus.DELIVERED);
    }

    @Test
    @DisplayName("updateMessageStatus: message not found throws MessageException")
    void updateStatus_notFound_throws() {
        when(messageRepository.findById(999L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> messageService.updateMessageStatus(999L, Message.MessageStatus.SEEN))
                .isInstanceOf(MessageException.class);
    }
}
