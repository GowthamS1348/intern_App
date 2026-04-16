package com.messenger.dto;

import lombok.*;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ChatHistoryResponse {
    private List<MessageResponse> messages;
    private int currentPage;
    private int totalPages;
    private long totalMessages;
    private boolean hasNext;
    private boolean hasPrevious;
    private long unreadCount;
}
