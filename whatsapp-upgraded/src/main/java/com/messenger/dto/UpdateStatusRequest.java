package com.messenger.dto;

import com.messenger.entity.Message;
import jakarta.validation.constraints.NotNull;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UpdateStatusRequest {

    @NotNull(message = "Message ID is required")
    private Long messageId;

    @NotNull(message = "Status is required")
    private Message.MessageStatus status;
}
