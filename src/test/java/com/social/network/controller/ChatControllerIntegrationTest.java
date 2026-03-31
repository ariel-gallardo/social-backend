package com.social.network.controller;

import com.social.network.domain.model.Conversation;
import com.social.network.domain.model.FriendRequest;
import com.social.network.domain.model.Message;
import com.social.network.domain.model.User;
import com.social.network.domain.repository.ConversationRepository;
import com.social.network.domain.repository.FriendRequestRepository;
import com.social.network.domain.repository.MessageRepository;
import com.social.network.domain.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.graphql.tester.AutoConfigureGraphQlTester;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.graphql.test.tester.GraphQlTester;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.test.context.support.WithMockUser;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;

@SpringBootTest
@AutoConfigureGraphQlTester
@ActiveProfiles("test")
@Transactional
@WithMockUser(username = "me")
public class ChatControllerIntegrationTest {

    @Autowired
    private GraphQlTester graphQlTester;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ConversationRepository conversationRepository;

    @Autowired
    private MessageRepository messageRepository;

    @Autowired
    private FriendRequestRepository friendRequestRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void shouldGetMe() {
        String document = """
            query {
                me {
                    id
                    username
                    fullName
                }
            }
            """;

        graphQlTester.document(document)
                .execute()
                .path("me.username")
                .entity(String.class)
                .isEqualTo("me"); // Due to DataInitializer setup in dev/test, ID=1 is 'me' Wait, DataInitializer isn't guaranteed to run ID 1 as 'me'. Let's verify.
    }

    @Test
    void shouldGetConversations() {
        String document = """
            query {
                getConversations {
                    id
                    updatedAt
                    participants {
                        username
                    }
                }
            }
            """;

        graphQlTester.document(document)
                .execute()
                .path("getConversations")
                .entityList(Object.class)
                .hasSizeGreaterThan(0);
    }

    @Test
    void shouldCancelPendingFriendRequestAndResetStatus() {
        User target = userRepository.save(User.builder()
                .username("pending_" + System.nanoTime())
                .password(passwordEncoder.encode("password"))
                .fullName("Pending Target")
                .avatarUrl("https://avatar/pending.png")
                .isActive(true)
                .build());

        String sendRequestMutation = """
            mutation($receiverId: ID!) {
                sendFriendRequest(receiverId: $receiverId) {
                    id
                    status
                }
            }
            """;

        graphQlTester.document(sendRequestMutation)
                .variable("receiverId", target.getId().toString())
                .execute()
                .path("sendFriendRequest.status")
                .entity(String.class)
                .isEqualTo("PENDING");

        String pendingStatusQuery = """
            query($userId: ID!) {
                getFriendStatus(userId: $userId) {
                    status
                    hasPendingRequest
                }
            }
            """;

        graphQlTester.document(pendingStatusQuery)
                .variable("userId", target.getId().toString())
                .execute()
                .path("getFriendStatus.status")
                .entity(String.class)
                .isEqualTo("PENDING");

        graphQlTester.document(pendingStatusQuery)
                .variable("userId", target.getId().toString())
                .execute()
                .path("getFriendStatus.hasPendingRequest")
                .entity(Boolean.class)
                .isEqualTo(true);

        String cancelMutation = """
            mutation($receiverId: ID!) {
                cancelFriendRequest(receiverId: $receiverId)
            }
            """;

        graphQlTester.document(cancelMutation)
                .variable("receiverId", target.getId().toString())
                .execute()
                .path("cancelFriendRequest")
                .entity(Boolean.class)
                .isEqualTo(true);

        graphQlTester.document(pendingStatusQuery)
                .variable("userId", target.getId().toString())
                .execute()
                .path("getFriendStatus.status")
                .entity(String.class)
                .isEqualTo("NONE");

        graphQlTester.document(pendingStatusQuery)
                .variable("userId", target.getId().toString())
                .execute()
                .path("getFriendStatus.hasPendingRequest")
                .entity(Boolean.class)
                .isEqualTo(false);
    }

            @Test
            void shouldNotReturnConversationsWithBlockedUsers() {
            User me = userRepository.findByUsername("me")
                .orElseGet(() -> userRepository.save(User.builder()
                    .username("me")
                    .password(passwordEncoder.encode("password"))
                    .fullName("Me")
                    .avatarUrl("https://avatar/me.png")
                    .isActive(true)
                    .build()));

            User blockedUser = userRepository.save(User.builder()
                .username("blocked_" + System.nanoTime())
                .password(passwordEncoder.encode("password"))
                .fullName("Blocked User")
                .avatarUrl("https://avatar/blocked.png")
                .isActive(true)
                .build());

            Conversation blockedConversation = conversationRepository.save(Conversation.builder()
                .participants(Set.of(me, blockedUser))
                .updatedAt(LocalDateTime.now())
                .build());

            friendRequestRepository.save(FriendRequest.builder()
                .requester(me)
                .receiver(blockedUser)
                .status(FriendRequest.FriendRequestStatus.BLOCKED)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build());

            String document = """
                query {
                getConversations {
                    id
                }
                }
                """;

            List<String> conversationIds = graphQlTester.document(document)
                .execute()
                .path("getConversations[*].id")
                .entityList(String.class)
                .get();

            assertFalse(conversationIds.contains(blockedConversation.getId().toString()));
            }

    @Test
    void shouldPaginateConversationMessagesByFive() {
        Conversation conversation = createConversationWithMessages(12);

        String document = """
            query($conversationId: ID!, $page: Int!, $size: Int!) {
                getConversationMessagesPage(conversationId: $conversationId, page: $page, size: $size) {
                    items {
                        content
                    }
                    hasMore
                    page
                    size
                }
            }
            """;

        graphQlTester.document(document)
                .variable("conversationId", conversation.getId().toString())
                .variable("page", 1)
                .variable("size", 5)
                .execute()
                .path("getConversationMessagesPage.items[*].content")
                .entityList(String.class)
                .containsExactly("message-8", "message-9", "message-10", "message-11", "message-12");

        graphQlTester.document(document)
                .variable("conversationId", conversation.getId().toString())
                .variable("page", 1)
                .variable("size", 5)
                .execute()
                .path("getConversationMessagesPage.hasMore")
                .entity(Boolean.class)
                .isEqualTo(true);
    }

    @Test
    void shouldReturnLastPartialPageWithoutMoreResults() {
        Conversation conversation = createConversationWithMessages(12);

        String document = """
            query($conversationId: ID!, $page: Int!, $size: Int!) {
                getConversationMessagesPage(conversationId: $conversationId, page: $page, size: $size) {
                    items {
                        content
                    }
                    hasMore
                    page
                    size
                }
            }
            """;

        graphQlTester.document(document)
                .variable("conversationId", conversation.getId().toString())
                .variable("page", 3)
                .variable("size", 5)
                .execute()
                .path("getConversationMessagesPage.items[*].content")
                .entityList(String.class)
                .containsExactly("message-1", "message-2");

        graphQlTester.document(document)
                .variable("conversationId", conversation.getId().toString())
                .variable("page", 3)
                .variable("size", 5)
                .execute()
                .path("getConversationMessagesPage.hasMore")
                .entity(Boolean.class)
                .isEqualTo(false);
    }

    private Conversation createConversationWithMessages(int totalMessages) {
        User me = userRepository.findByUsername("me")
                .orElseGet(() -> userRepository.save(User.builder()
                        .username("me")
                        .password(passwordEncoder.encode("password"))
                        .fullName("Me")
                        .avatarUrl("https://avatar/me.png")
                        .isActive(true)
                        .build()));

        User other = userRepository.save(User.builder()
                .username("pagination_" + System.nanoTime())
                .password(passwordEncoder.encode("password"))
                .fullName("Pagination Friend")
                .avatarUrl("https://avatar/friend.png")
                .isActive(true)
                .build());

        LocalDateTime start = LocalDateTime.of(2026, 3, 12, 10, 0);
        Conversation conversation = conversationRepository.save(Conversation.builder()
                .participants(Set.of(me, other))
                .updatedAt(start.plusMinutes(totalMessages))
                .build());

        for (int index = 1; index <= totalMessages; index++) {
            messageRepository.save(Message.builder()
                    .conversation(conversation)
                    .sender(index % 2 == 0 ? me : other)
                    .content("message-" + index)
                    .timestamp(start.plusMinutes(index))
                    .build());
        }

        return conversation;
    }
}
