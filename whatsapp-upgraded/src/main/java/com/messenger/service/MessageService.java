package com.messenger.service;

import com.messenger.dto.*;
import com.messenger.entity.*;
import com.messenger.exception.MessageException;
import com.messenger.exception.UserNotFoundException;
import com.messenger.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class MessageService {

    private final MessageRepository messageRepository;
    private final UserRepository    userRepository;
    private final GroupRepository   groupRepository;

    private static final int DEFAULT_PAGE_SIZE = 20;
    private static final int MAX_PAGE_SIZE     = 100;

    // ── REST: Send Private Message ────────────────────────────────────────────

    @Transactional
    public MessageResponse sendMessage(SendMessageRequest request) {
        if (request.getReceiverId() == null && request.getGroupId() == null) {
            throw new MessageException("Either receiverId or groupId must be provided.");
        }
        if (request.getReceiverId() != null && request.getContent() == null
                && request.getMediaUrl() == null) {
            throw new MessageException("Message must have content or a media URL.");
        }

        User sender = getUser(request.getSenderId());

        if (request.getGroupId() != null) {
            return sendGroupMessage(sender, request);
        }

        if (request.getSenderId().equals(request.getReceiverId())) {
            throw new MessageException("You cannot send a message to yourself.");
        }

        User receiver = getUser(request.getReceiverId());

        Message message = Message.builder()
                .sender(sender)
                .receiver(receiver)
                .content(request.getContent())
                .messageType(request.getMessageType() != null
                        ? request.getMessageType() : Message.MessageType.TEXT)
                .mediaUrl(request.getMediaUrl())
                .status(Message.MessageStatus.SENT)
                .build();

        Message saved = messageRepository.save(message);
        log.info("Private message saved: id={} from={} to={}",
                saved.getId(), sender.getUsername(), receiver.getUsername());

        return toMessageResponse(saved);
    }

    private MessageResponse sendGroupMessage(User sender, SendMessageRequest request) {
        Group group = groupRepository.findById(request.getGroupId())
                .orElseThrow(() -> new MessageException("Group not found: " + request.getGroupId()));

        Message message = Message.builder()
                .sender(sender)
                .group(group)
                .content(request.getContent())
                .messageType(request.getMessageType() != null
                        ? request.getMessageType() : Message.MessageType.TEXT)
                .mediaUrl(request.getMediaUrl())
                .status(Message.MessageStatus.SENT)
                .build();

        Message saved = messageRepository.save(message);
        log.info("Group message saved: id={} from={} group={}",
                saved.getId(), sender.getUsername(), group.getName());

        return toMessageResponse(saved);
    }

    // ── REST: Get Chat History (paginated, marks SEEN) ────────────────────────

    @Transactional
    public ChatHistoryResponse getChatHistory(Long userId1, Long userId2, int page, int size) {
        getUser(userId1);
        getUser(userId2);

        int clampedSize = (size <= 0) ? DEFAULT_PAGE_SIZE : Math.min(size, MAX_PAGE_SIZE);
        Pageable pageable = PageRequest.of(Math.max(page, 0), clampedSize);

        Page<Message> messagePage = messageRepository.findConversation(userId1, userId2, pageable);

        List<MessageResponse> dtos = messagePage.getContent()
                .stream().map(this::toMessageResponse).collect(Collectors.toList());

        long unreadCount = messageRepository.countUnreadMessages(userId1, userId2);
        if (unreadCount > 0) {
            messageRepository.markMessagesAsSeen(userId1, userId2, LocalDateTime.now());
            log.info("Marked {} messages SEEN for user={}", unreadCount, userId1);
        }

        return ChatHistoryResponse.builder()
                .messages(dtos)
                .currentPage(messagePage.getNumber())
                .totalPages(messagePage.getTotalPages())
                .totalMessages(messagePage.getTotalElements())
                .hasNext(messagePage.hasNext())
                .hasPrevious(messagePage.hasPrevious())
                .unreadCount(unreadCount)
                .build();
    }

    // ── REST: Get Group Messages ───────────────────────────────────────────────

    @Transactional(readOnly = true)
    public ChatHistoryResponse getGroupHistory(Long groupId, int page, int size) {
        int clampedSize = (size <= 0) ? DEFAULT_PAGE_SIZE : Math.min(size, MAX_PAGE_SIZE);
        Pageable pageable = PageRequest.of(Math.max(page, 0), clampedSize);
        Page<Message> messagePage = messageRepository.findGroupMessages(groupId, pageable);

        List<MessageResponse> dtos = messagePage.getContent()
                .stream().map(this::toMessageResponse).collect(Collectors.toList());

        return ChatHistoryResponse.builder()
                .messages(dtos)
                .currentPage(messagePage.getNumber())
                .totalPages(messagePage.getTotalPages())
                .totalMessages(messagePage.getTotalElements())
                .hasNext(messagePage.hasNext())
                .hasPrevious(messagePage.hasPrevious())
                .unreadCount(0)
                .build();
    }

    // ── REST: Update Message Status ───────────────────────────────────────────

    @Transactional
    public MessageResponse updateMessageStatus(Long messageId, Message.MessageStatus status) {
        Message message = messageRepository.findById(messageId)
                .orElseThrow(() -> new MessageException("Message not found: " + messageId));

        if (status == Message.MessageStatus.DELIVERED && message.getStatus() == Message.MessageStatus.SENT) {
            message.setStatus(Message.MessageStatus.DELIVERED);
            message.setDeliveredAt(LocalDateTime.now());
        } else if (status == Message.MessageStatus.SEEN
                && message.getStatus() != Message.MessageStatus.SEEN) {
            message.setStatus(Message.MessageStatus.SEEN);
            message.setSeenAt(LocalDateTime.now());
        }

        return toMessageResponse(messageRepository.save(message));
    }

    // ── WebSocket helpers (called from ChatWebSocketController) ───────────────

    @Transactional
    public Message persistWsMessage(WsMessagePayload payload) {
        User sender   = getUser(payload.getSenderId());
        User receiver = getUser(payload.getReceiverId());

        return messageRepository.save(Message.builder()
                .sender(sender)
                .receiver(receiver)
                .content(payload.getContent())
                .messageType(payload.getMessageType() != null
                        ? payload.getMessageType() : Message.MessageType.TEXT)
                .mediaUrl(payload.getMediaUrl())
                .status(Message.MessageStatus.SENT)
                .build());
    }

    @Transactional
    public Message persistWsGroupMessage(WsMessagePayload payload) {
        User sender = getUser(payload.getSenderId());
        Group group = groupRepository.findById(payload.getGroupId())
                .orElseThrow(() -> new MessageException("Group not found: " + payload.getGroupId()));

        return messageRepository.save(Message.builder()
                .sender(sender)
                .group(group)
                .content(payload.getContent())
                .messageType(payload.getMessageType() != null
                        ? payload.getMessageType() : Message.MessageType.TEXT)
                .mediaUrl(payload.getMediaUrl())
                .status(Message.MessageStatus.SENT)
                .build());
    }

    public WsMessagePayload toWsPayload(Message message) {
        return WsMessagePayload.builder()
                .id(message.getId())
                .senderId(message.getSender().getId())
                .senderUsername(message.getSender().getUsername())
                .receiverId(message.getReceiver() != null ? message.getReceiver().getId() : null)
                .groupId(message.getGroup() != null ? message.getGroup().getId() : null)
                .content(message.getContent())
                .messageType(message.getMessageType())
                .mediaUrl(message.getMediaUrl())
                .status(message.getStatus())
                .sentAt(message.getSentAt())
                .build();
    }

    // ── DTO Mapper ────────────────────────────────────────────────────────────

    public MessageResponse toMessageResponse(Message m) {
        return MessageResponse.builder()
                .id(m.getId())
                .senderId(m.getSender().getId())
                .senderUsername(m.getSender().getUsername())
                .receiverId(m.getReceiver() != null ? m.getReceiver().getId() : null)
                .receiverUsername(m.getReceiver() != null ? m.getReceiver().getUsername() : null)
                .groupId(m.getGroup() != null ? m.getGroup().getId() : null)
                .groupName(m.getGroup() != null ? m.getGroup().getName() : null)
                .content(m.getContent())
                .messageType(m.getMessageType())
                .mediaUrl(m.getMediaUrl())
                .status(m.getStatus())
                .sentAt(m.getSentAt())
                .deliveredAt(m.getDeliveredAt())
                .seenAt(m.getSeenAt())
                .build();
    }

    private User getUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new UserNotFoundException(userId));
    }
}
