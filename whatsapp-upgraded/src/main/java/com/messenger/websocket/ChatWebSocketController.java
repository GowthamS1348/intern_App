package com.messenger.websocket;

import com.messenger.dto.WsMessagePayload;
import com.messenger.dto.WsStatusUpdate;
import com.messenger.entity.Message;
import com.messenger.service.MessageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.handler.annotation.*;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;

@Controller
@RequiredArgsConstructor
@Slf4j
public class ChatWebSocketController {

    private final SimpMessagingTemplate messagingTemplate;
    private final MessageService messageService;

    /**
     * Private message: /app/chat.private
     * Saved to DB, then pushed to /user/{receiver}/queue/messages
     */
    @MessageMapping("/chat.private")
    public void sendPrivateMessage(@Payload WsMessagePayload payload) {
        log.info("WS private: {} → {}", payload.getSenderId(), payload.getReceiverId());

        Message saved = messageService.persistWsMessage(payload);
        WsMessagePayload response = messageService.toWsPayload(saved);

        // Push to receiver
        messagingTemplate.convertAndSendToUser(
                payload.getReceiverId().toString(),
                "/queue/messages",
                response
        );

        // Echo back to sender (confirmation)
        messagingTemplate.convertAndSendToUser(
                payload.getSenderId().toString(),
                "/queue/messages",
                response
        );
    }

    /**
     * Group message: /app/chat.group
     * Broadcast to all group members on /topic/group/{groupId}
     */
    @MessageMapping("/chat.group")
    public void sendGroupMessage(@Payload WsMessagePayload payload) {
        log.info("WS group: senderId={} groupId={}", payload.getSenderId(), payload.getGroupId());

        Message saved = messageService.persistWsGroupMessage(payload);
        WsMessagePayload response = messageService.toWsPayload(saved);

        messagingTemplate.convertAndSend(
                "/topic/group/" + payload.getGroupId(),
                response
        );
    }

    /**
     * Status update: /app/chat.status
     * Broadcasts DELIVERED / SEEN events to the original sender
     */
    @MessageMapping("/chat.status")
    public void updateMessageStatus(@Payload WsStatusUpdate update) {
        log.info("WS status update: msgId={} → {}", update.getMessageId(), update.getStatus());

        messageService.updateMessageStatus(update.getMessageId(), update.getStatus());

        // Notify the original sender of the new status
        messagingTemplate.convertAndSendToUser(
                update.getOriginalSenderId().toString(),
                "/queue/status",
                update
        );
    }
}
