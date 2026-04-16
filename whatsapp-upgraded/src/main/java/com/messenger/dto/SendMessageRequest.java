package com.messenger.dto;

import com.messenger.entity.Message;
import jakarta.validation.constraints.NotNull;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SendMessageRequest {

    @NotNull(message = "Sender ID is required")
    private Long senderId;

    // One of receiverId OR groupId must be provided
    private Long receiverId;
    private Long groupId;

    private String content;

    @Builder.Default
    private Message.MessageType messageType = Message.MessageType.TEXT;

    private String mediaUrl;
}
