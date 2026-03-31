package com.social.network.domain.repository;

import com.social.network.domain.model.Message;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface MessageRepository extends JpaRepository<Message, Long> {
    List<Message> findByConversationIdOrderByTimestampAsc(Long conversationId);

    Page<Message> findByConversationId(Long conversationId, Pageable pageable);

    Optional<Message> findTopByConversationIdOrderByTimestampDescIdDesc(Long conversationId);
}
