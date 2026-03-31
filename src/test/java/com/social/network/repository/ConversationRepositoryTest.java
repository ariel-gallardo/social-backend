package com.social.network.repository;

import com.social.network.domain.model.Conversation;
import com.social.network.domain.model.User;
import com.social.network.domain.repository.ConversationRepository;
import com.social.network.domain.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@ActiveProfiles("test")
public class ConversationRepositoryTest {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ConversationRepository conversationRepository;

    @Test
    void testFindByParticipantId() {
        User u1 = userRepository.save(User.builder().username("u1").password("secret").fullName("User 1").isActive(true).build());
        User u2 = userRepository.save(User.builder().username("u2").password("secret").fullName("User 2").isActive(true).build());

        Conversation conv = Conversation.builder()
                .participants(Set.of(u1, u2))
                .updatedAt(LocalDateTime.now())
                .build();
                
        conversationRepository.save(conv);

        List<Conversation> result = conversationRepository.findByParticipantId(u1.getId());

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getParticipants()).extracting("username").contains("u1", "u2");
    }
}
