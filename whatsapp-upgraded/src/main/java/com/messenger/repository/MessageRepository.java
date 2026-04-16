package com.messenger.repository;

import com.messenger.entity.Message;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface MessageRepository extends JpaRepository<Message, Long> {

    // ── Private Chat ─────────────────────────────────────────────────────────

    @Query("""
        SELECT m FROM Message m
        WHERE m.isDeleted = false
          AND ((m.sender.id = :userId1 AND m.receiver.id = :userId2)
            OR (m.sender.id = :userId2 AND m.receiver.id = :userId1))
        ORDER BY m.sentAt DESC
        """)
    Page<Message> findConversation(
        @Param("userId1") Long userId1,
        @Param("userId2") Long userId2,
        Pageable pageable
    );

    @Query("""
        SELECT COUNT(m) FROM Message m
        WHERE m.receiver.id = :receiverId
          AND m.sender.id   = :senderId
          AND m.status     <> 'SEEN'
          AND m.isDeleted   = false
        """)
    long countUnreadMessages(
        @Param("receiverId") Long receiverId,
        @Param("senderId")   Long senderId
    );

    @Modifying
    @Query("""
        UPDATE Message m SET m.status = 'SEEN', m.seenAt = :seenAt
        WHERE m.receiver.id = :receiverId
          AND m.sender.id   = :senderId
          AND m.status     <> 'SEEN'
        """)
    int markMessagesAsSeen(
        @Param("receiverId") Long receiverId,
        @Param("senderId")   Long senderId,
        @Param("seenAt")     LocalDateTime seenAt
    );

    @Modifying
    @Query("""
        UPDATE Message m SET m.status = 'DELIVERED', m.deliveredAt = :deliveredAt
        WHERE m.id = :messageId AND m.status = 'SENT'
        """)
    int markDelivered(
        @Param("messageId")    Long messageId,
        @Param("deliveredAt")  LocalDateTime deliveredAt
    );

    // ── Group Chat ────────────────────────────────────────────────────────────

    @Query("""
        SELECT m FROM Message m
        WHERE m.group.id  = :groupId
          AND m.isDeleted = false
        ORDER BY m.sentAt DESC
        """)
    Page<Message> findGroupMessages(
        @Param("groupId") Long groupId,
        Pageable pageable
    );

    // ── Inbox (last message per conversation) ────────────────────────────────

    @Query(value = """
        SELECT DISTINCT
            CASE WHEN m.sender_id = :userId THEN m.receiver_id ELSE m.sender_id END AS contact_id
        FROM messages m
        WHERE (m.sender_id = :userId OR m.receiver_id = :userId)
          AND m.is_deleted = false
        ORDER BY contact_id
        """, nativeQuery = true)
    List<Long> findConversationPartnerIds(@Param("userId") Long userId);

    @Query("""
        SELECT m FROM Message m
        WHERE m.isDeleted = false
          AND ((m.sender.id = :userId1 AND m.receiver.id = :userId2)
            OR (m.sender.id = :userId2 AND m.receiver.id = :userId1))
        ORDER BY m.sentAt DESC
        """)
    List<Message> findLastMessage(
        @Param("userId1") Long userId1,
        @Param("userId2") Long userId2,
        Pageable pageable
    );
}
