package com.messenger.dto;

import com.messenger.entity.Message;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class WsStatusUpdate {
    private Long messageId;
    private Long originalSenderId;
    private Message.MessageStatus status;
}
