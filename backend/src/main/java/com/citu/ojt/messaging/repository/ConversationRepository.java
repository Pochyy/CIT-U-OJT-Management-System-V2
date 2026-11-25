package com.citu.ojt.messaging.repository;

import com.citu.ojt.messaging.domain.Conversation;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ConversationRepository extends JpaRepository<Conversation, Long> {

    @EntityGraph(attributePaths = {"participants", "participants.user"})
    @Query("""
            select distinct c from Conversation c
            join c.participants p
            where p.user.id = :userId
            order by c.createdAt desc
            """)
    List<Conversation> findForUser(@Param("userId") Long userId);
}
