package com.social.network.application.service;

import com.social.network.domain.model.Conversation;
import com.social.network.domain.model.Message;
import com.social.network.domain.model.User;
import com.social.network.domain.repository.ConversationRepository;
import com.social.network.domain.repository.MessageRepository;
import com.social.network.domain.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class ConversationCommandApplicationService implements ConversationCommandUseCase {

    private final AuthUseCase authApplicationService;
    private final UserRepository userRepository;
    private final ConversationRepository conversationRepository;
    private final MessageRepository messageRepository;
    private final FriendshipPolicy friendshipPolicyService;
    private final RealtimeUseCase realtimeApplicationService;

    public Message sendMessage(Long conversationId, String content, String imageUrl) {
        Conversation conversation = conversationRepository.findById(conversationId).orElseThrow();
        User sender = authApplicationService.getAuthenticatedUser();
        ensureParticipant(conversation, sender);

        boolean isAnyParticipantBlocked = conversation.getParticipants().stream()
                .filter(participant -> !participant.getId().equals(sender.getId()))
            .anyMatch(participant -> friendshipPolicyService.isBlockedInAnyDirection(sender, participant));

        boolean hasNonFriendParticipant = conversation.getParticipants().stream()
                .filter(participant -> !participant.getId().equals(sender.getId()))
                .anyMatch(participant -> !friendshipPolicyService.areFriends(sender, participant));

        if (isAnyParticipantBlocked) {
            throw new RuntimeException("Cannot send messages to a blocked user");
        }

        if (hasNonFriendParticipant) {
            throw new RuntimeException("Cannot send messages to users who are not your friends");
        }

        boolean hasText = content != null && !content.trim().isEmpty();
        boolean hasImage = imageUrl != null && !imageUrl.trim().isEmpty();
        if (!hasText && !hasImage) {
            throw new RuntimeException("Message cannot be empty");
        }

        Message message = Message.builder()
                .conversation(conversation)
                .sender(sender)
                .content(hasText ? content.trim() : null)
                .imageUrl(hasImage ? imageUrl.trim() : null)
                .timestamp(LocalDateTime.now())
                .build();

        message = messageRepository.save(message);
        conversation.setUpdatedAt(LocalDateTime.now());
        conversationRepository.save(conversation);

        realtimeApplicationService.broadcastMessage(conversation, message);
        realtimeApplicationService.broadcastConversationRefresh(conversation);
        return message;
    }

    public Conversation startConversation(Long userId) {
        User me = authApplicationService.getAuthenticatedUser();
        if (me.getId().equals(userId)) {
            throw new RuntimeException("Cannot start a conversation with yourself");
        }

        User otherUser = userRepository.findById(userId).orElseThrow(() -> new RuntimeException("User not found"));
        if (!friendshipPolicyService.areFriends(me, otherUser)) {
            throw new RuntimeException("You can only chat with friends");
        }

        Conversation conversation = conversationRepository.findDirectConversationsBetween(me.getId(), otherUser.getId()).stream()
                .findFirst()
                .map(existing -> {
                    existing.setUpdatedAt(LocalDateTime.now());
                    return conversationRepository.save(existing);
                })
                .orElseGet(() -> conversationRepository.save(
                        Conversation.builder()
                                .participants(Set.of(me, otherUser))
                                .updatedAt(LocalDateTime.now())
                                .build()
                ));

        realtimeApplicationService.broadcastConversationRefresh(conversation);
        return conversation;
    }

    private void ensureParticipant(Conversation conversation, User user) {
        if (!isParticipantOrParticipantsUnavailable(conversation, user)) {
            throw new RuntimeException("Forbidden");
        }
    }

    private boolean isParticipantOrParticipantsUnavailable(Conversation conversation, User user) {
        if (conversation.getParticipants() == null || conversation.getParticipants().isEmpty()) {
            return true;
        }
        return conversation.getParticipants().stream().anyMatch(p -> p.getId().equals(user.getId()));
    }
}
