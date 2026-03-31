package com.social.network.controller;

import com.social.network.application.service.AuthUseCase;
import com.social.network.application.service.ConversationCommandApplicationService;
import com.social.network.application.service.ConversationQueryApplicationService;
import com.social.network.application.service.FriendshipPolicy;
import com.social.network.application.service.RealtimeUseCase;
import com.social.network.presentation.dto.chat.MessagePagePayload;
import com.social.network.domain.model.Conversation;
import com.social.network.domain.model.Message;
import com.social.network.domain.model.User;
import com.social.network.domain.repository.ConversationRepository;
import com.social.network.domain.repository.FriendRequestRepository;
import com.social.network.domain.repository.MessageRepository;
import com.social.network.domain.repository.UserRepository;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class ChatControllerUnitTest {

    @Mock
    private AuthUseCase authApplicationService;

    @Mock
    private UserRepository userRepository;

    @Mock
    private ConversationRepository conversationRepository;

    @Mock
    private MessageRepository messageRepository;

    @Mock
    private FriendRequestRepository friendRequestRepository;

    @Mock
    private FriendshipPolicy friendshipPolicyService;

    @Mock
    private RealtimeUseCase realtimeApplicationService;

    @InjectMocks
    private ConversationQueryApplicationService conversationQueryApplicationService;

    @InjectMocks
    private ConversationCommandApplicationService conversationCommandApplicationService;

    private User testUser;
    private Conversation testConversation;

    @BeforeEach
    void setUp() {
        testUser = User.builder().id(1L).username("testuser").fullName("Test User").build();
        testConversation = Conversation.builder()
                .id(100L)
                .participants(Set.of(testUser))
                .updatedAt(LocalDateTime.now())
                .build();
    }

    @Test
    void testMe() {
        when(authApplicationService.getAuthenticatedUser()).thenReturn(testUser);

        User result = conversationQueryApplicationService.me();
        
        assertNotNull(result);
        assertEquals("testuser", result.getUsername());
    }

    @Test
    void testGetConversations() {
        when(authApplicationService.getAuthenticatedUser()).thenReturn(testUser);
        when(conversationRepository.findByParticipantId(1L)).thenReturn(List.of(testConversation));

        List<Conversation> result = conversationQueryApplicationService.getConversations();
        
        assertEquals(1, result.size());
        assertEquals(100L, result.get(0).getId());
    }

    @Test
    void testSendMessage() {
        String content = "Hello World!";
        when(authApplicationService.getAuthenticatedUser()).thenReturn(testUser);
        when(conversationRepository.findById(100L)).thenReturn(Optional.of(testConversation));
        when(messageRepository.save(any(Message.class))).thenAnswer(i -> {
            Message m = i.getArgument(0);
            m.setId(500L);
            return m;
        });

        Message result = conversationCommandApplicationService.sendMessage(100L, content, null);

        assertNotNull(result);
        assertEquals(500L, result.getId());
        assertEquals(content, result.getContent());
        assertEquals(testUser, result.getSender());
        assertEquals(testConversation, result.getConversation());
    }

    @Test
    void testSendMessageWithImageUrl() {
        String imageUrl = "https://bucket.s3.us-east-1.amazonaws.com/chat/2026/03/12/image.png";
        when(authApplicationService.getAuthenticatedUser()).thenReturn(testUser);
        when(conversationRepository.findById(100L)).thenReturn(Optional.of(testConversation));
        when(messageRepository.save(any(Message.class))).thenAnswer(invocation -> {
            Message message = invocation.getArgument(0);
            message.setId(700L);
            return message;
        });

        Message result = conversationCommandApplicationService.sendMessage(100L, null, imageUrl);

        assertNotNull(result);
        assertEquals(imageUrl, result.getImageUrl());
        verify(messageRepository).save(any(Message.class));
    }

        @Test
        void testGetConversationMessagesPageDefaultsToFiveItems() {
        when(authApplicationService.getAuthenticatedUser()).thenReturn(testUser);
        when(conversationRepository.findById(100L)).thenReturn(Optional.of(testConversation));
        when(messageRepository.findByConversationId(eq(100L), any(Pageable.class))).thenReturn(new PageImpl<>(List.of()));

        MessagePagePayload result = conversationQueryApplicationService.getConversationMessagesPage(100L, 1, null);

        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
        verify(messageRepository).findByConversationId(eq(100L), pageableCaptor.capture());
        assertEquals(5, pageableCaptor.getValue().getPageSize());
        assertEquals(1, result.getPage());
        assertEquals(5, result.getSize());
        }

        @Test
        void testGetConversationMessagesPageSortsMessagesForChatOrder() {
        Message newer = Message.builder()
            .id(12L)
            .conversation(testConversation)
            .sender(testUser)
            .content("message-12")
            .timestamp(LocalDateTime.of(2026, 3, 12, 10, 12))
            .build();
        Message older = Message.builder()
            .id(11L)
            .conversation(testConversation)
            .sender(testUser)
            .content("message-11")
            .timestamp(LocalDateTime.of(2026, 3, 12, 10, 11))
            .build();

        when(authApplicationService.getAuthenticatedUser()).thenReturn(testUser);
        when(conversationRepository.findById(100L)).thenReturn(Optional.of(testConversation));
        when(messageRepository.findByConversationId(eq(100L), any(Pageable.class)))
            .thenReturn(new PageImpl<>(List.of(newer, older)));

        MessagePagePayload result = conversationQueryApplicationService.getConversationMessagesPage(100L, 1, 5);

        assertEquals(List.of("message-11", "message-12"), result.getItems().stream().map(Message::getContent).toList());
        assertEquals(5, result.getSize());
        }

        @Test
        void testLastMessageReturnsMostRecentMessage() {
        Message latest = Message.builder()
            .id(900L)
            .conversation(testConversation)
            .sender(testUser)
            .content("latest")
            .timestamp(LocalDateTime.now())
            .build();

        when(authApplicationService.getAuthenticatedUser()).thenReturn(testUser);
        when(messageRepository.findTopByConversationIdOrderByTimestampDescIdDesc(100L)).thenReturn(Optional.of(latest));

        Message result = conversationQueryApplicationService.lastMessage(testConversation);

        assertNotNull(result);
        assertEquals("latest", result.getContent());
        }

}
