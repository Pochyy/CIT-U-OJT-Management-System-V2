package com.citu.ojt.messaging.repository;

import com.citu.ojt.messaging.domain.Message;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Optional;

public interface MessageRepository extends JpaRepository<Message, Long> {

    @EntityGraph(attributePaths = "sender")
    Page<Message> findByConversation_Id(Long conversationId, Pageable pageable);

    @EntityGraph(attributePaths = "sender")
    Optional<Message> findFirstByConversation_IdOrderBySentAtDesc(Long conversationId);

    long countByConversation_IdAndSender_IdNotAndReadAtIsNull(Long conversationId, Long userId);

    @Modifying
    @Query("""
            update Message m set m.readAt = :readAt
            where m.conversation.id = :conversationId
              and m.sender.id <> :userId
              and m.readAt is null
            """)
    int markRead(
            @Param("conversationId") Long conversationId,
            @Param("userId") Long userId,
            @Param("readAt") LocalDateTime readAt
    );
}
