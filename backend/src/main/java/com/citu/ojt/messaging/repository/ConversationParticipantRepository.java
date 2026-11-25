package com.citu.ojt.messaging.repository;

import com.citu.ojt.messaging.domain.ConversationParticipant;
import com.citu.ojt.messaging.domain.ConversationParticipantId;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ConversationParticipantRepository
        extends JpaRepository<ConversationParticipant, ConversationParticipantId> {

    Optional<ConversationParticipant> findByConversation_IdAndUser_Id(Long conversationId, Long userId);

    List<ConversationParticipant> findByConversation_Id(Long conversationId);
}
