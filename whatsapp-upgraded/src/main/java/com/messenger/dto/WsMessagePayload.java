package com.messenger.dto;

import com.messenger.entity.Message;
import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class WsMessagePayload {

    private Long id;
    private Long senderId;
    private String senderUsername;
    private Long receiverId;      // null for group messages
    private Long groupId;         // null for private messages
    private String content;
    private Message.MessageType messageType;
    private String mediaUrl;
    private Message.MessageStatus status;
    private LocalDateTime sentAt;
}
