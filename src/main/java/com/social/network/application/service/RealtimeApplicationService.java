package com.social.network.application.service;

import com.social.network.domain.model.Conversation;
import com.social.network.domain.model.Message;
import com.social.network.domain.model.User;
import com.social.network.domain.repository.ConversationRepository;
import com.social.network.domain.repository.MessageRepository;
import com.social.network.domain.repository.UserRepository;
import com.social.network.presentation.dto.chat.TypingInboundPayload;
import com.social.network.presentation.dto.chat.WsConversationPayload;
import com.social.network.presentation.dto.chat.WsMessagePayload;
import com.social.network.presentation.dto.chat.WsReadPayload;
import com.social.network.presentation.dto.chat.WsTypingPayload;
import com.social.network.presentation.dto.chat.WsUserPayload;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.security.Principal;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class RealtimeApplicationService implements RealtimeUseCase {

    private final UserRepository userRepository;
    private final ConversationRepository conversationRepository;
    private final MessageRepository messageRepository;
    private final SimpMessagingTemplate messagingTemplate;

    public void broadcastMessage(Conversation conversation, Message message) {
        WsMessagePayload payload = toWsMessagePayload(message);
        messagingTemplate.convertAndSend("/topic/conversations/" + conversation.getId(), payload);
    }

    public void broadcastConversationRefresh(Conversation conversation) {
        WsConversationPayload payload = toWsConversationPayload(conversation);
        conversation.getParticipants().forEach(participant ->
                messagingTemplate.convertAndSend("/topic/users/" + participant.getId() + "/conversations", payload)
        );
    }

    public void typing(Long conversationId, TypingInboundPayload payload, Principal principal) {
        if (principal == null || principal.getName() == null) {
            return;
        }

        User sender = userRepository.findByUsername(principal.getName()).orElse(null);
        if (sender == null) {
            return;
        }

        Conversation conversation = conversationRepository.findById(conversationId).orElse(null);
        if (conversation == null || !isParticipantOrParticipantsUnavailable(conversation, sender)) {
            return;
        }

        WsTypingPayload wsTypingPayload = new WsTypingPayload(
                String.valueOf(conversationId),
                String.valueOf(sender.getId()),
                sender.getFullName(),
                payload != null && payload.isTyping(),
                LocalDateTime.now().toString()
        );

        messagingTemplate.convertAndSend("/topic/conversations/" + conversationId + "/typing", wsTypingPayload);
    }

    public void read(Long conversationId, Principal principal) {
        if (principal == null || principal.getName() == null) {
            return;
        }

        User reader = userRepository.findByUsername(principal.getName()).orElse(null);
        if (reader == null) {
            return;
        }

        Conversation conversation = conversationRepository.findById(conversationId).orElse(null);
        if (conversation == null || !isParticipantOrParticipantsUnavailable(conversation, reader)) {
            return;
        }

        WsReadPayload payload = new WsReadPayload(
                String.valueOf(conversationId),
                String.valueOf(reader.getId()),
                reader.getFullName(),
                LocalDateTime.now().toString()
        );

        messagingTemplate.convertAndSend("/topic/conversations/" + conversationId + "/read", payload);
    }

    private WsConversationPayload toWsConversationPayload(Conversation conversation) {
        Message lastMessage = messageRepository.findTopByConversationIdOrderByTimestampDescIdDesc(conversation.getId()).orElse(null);
        List<WsUserPayload> participants = conversation.getParticipants().stream().map(this::toWsUserPayload).toList();

        return new WsConversationPayload(
                String.valueOf(conversation.getId()),
                conversation.getUpdatedAt() != null ? conversation.getUpdatedAt().toString() : LocalDateTime.now().toString(),
                participants,
                lastMessage != null ? toWsMessagePayload(lastMessage) : null
        );
    }

    private WsMessagePayload toWsMessagePayload(Message message) {
        return new WsMessagePayload(
                String.valueOf(message.getId()),
                String.valueOf(message.getConversation().getId()),
                message.getContent(),
                message.getImageUrl(),
                message.getTimestamp() != null ? message.getTimestamp().toString() : LocalDateTime.now().toString(),
                toWsUserPayload(message.getSender())
        );
    }

    private WsUserPayload toWsUserPayload(User user) {
        return new WsUserPayload(
                String.valueOf(user.getId()),
                user.getUsername(),
                user.getFullName(),
                user.getAvatarUrl(),
                user.isActive()
        );
    }

    private boolean isParticipantOrParticipantsUnavailable(Conversation conversation, User user) {
        if (conversation.getParticipants() == null || conversation.getParticipants().isEmpty()) {
            return true;
        }
        return conversation.getParticipants().stream().anyMatch(p -> p.getId().equals(user.getId()));
    }
}
