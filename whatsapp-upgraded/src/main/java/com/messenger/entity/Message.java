package com.messenger.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(
    name = "messages",
    indexes = {
        @Index(name = "idx_sender_id",       columnList = "sender_id"),
        @Index(name = "idx_receiver_id",     columnList = "receiver_id"),
        @Index(name = "idx_group_id",        columnList = "group_id"),
        @Index(name = "idx_sender_receiver", columnList = "sender_id, receiver_id"),
        @Index(name = "idx_sent_at",         columnList = "sent_at")
    }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Message {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "sender_id", nullable = false)
    private User sender;

    // Nullable for group messages
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "receiver_id")
    private User receiver;

    // Nullable for private messages
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "group_id")
    private Group group;

    @Column(columnDefinition = "TEXT")
    private String content;

    // ✅ MESSAGE TYPE: TEXT, IMAGE, VIDEO
    @Enumerated(EnumType.STRING)
    @Column(name = "message_type", length = 10)
    @Builder.Default
    private MessageType messageType = MessageType.TEXT;

    // ✅ MEDIA URL for images/videos
    @Column(name = "media_url", length = 500)
    private String mediaUrl;

    // ✅ STATUS: SENT → DELIVERED → SEEN
    @Enumerated(EnumType.STRING)
    @Column(name = "status", length = 20)
    @Builder.Default
    private MessageStatus status = MessageStatus.SENT;

    @Column(name = "is_deleted")
    @Builder.Default
    private Boolean isDeleted = false;

    @CreationTimestamp
    @Column(name = "sent_at", updatable = false)
    private LocalDateTime sentAt;

    @Column(name = "delivered_at")
    private LocalDateTime deliveredAt;

    @Column(name = "seen_at")
    private LocalDateTime seenAt;

    public enum MessageStatus {
        SENT, DELIVERED, SEEN
    }

    public enum MessageType {
        TEXT, IMAGE, VIDEO
    }
}
