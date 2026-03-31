package com.social.network.domain.repository;

import com.social.network.domain.model.Conversation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ConversationRepository extends JpaRepository<Conversation, Long> {
    @Query("SELECT c FROM Conversation c JOIN c.participants p WHERE p.id = :userId ORDER BY c.updatedAt DESC")
    List<Conversation> findByParticipantId(@Param("userId") Long userId);

    @Query("""
            SELECT DISTINCT c FROM Conversation c
            JOIN c.participants p1
            JOIN c.participants p2
            WHERE p1.id = :userA
                AND p2.id = :userB
                AND SIZE(c.participants) = 2
            ORDER BY c.updatedAt DESC, c.id DESC
            """)
    List<Conversation> findDirectConversationsBetween(@Param("userA") Long userA, @Param("userB") Long userB);
}
