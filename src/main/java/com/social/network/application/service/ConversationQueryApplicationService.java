package com.social.network.application.service;

import com.social.network.domain.model.Conversation;
import com.social.network.domain.model.Message;
import com.social.network.domain.model.User;
import com.social.network.domain.repository.ConversationRepository;
import com.social.network.domain.repository.MessageRepository;
import com.social.network.domain.repository.UserRepository;
import com.social.network.presentation.dto.chat.MessagePagePayload;
import com.social.network.presentation.dto.chat.PeoplePagePayload;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ConversationQueryApplicationService implements ConversationQueryUseCase {

    private final AuthUseCase authApplicationService;
    private final UserRepository userRepository;
    private final ConversationRepository conversationRepository;
    private final MessageRepository messageRepository;
    private final FriendshipPolicy friendshipPolicy;

    public User me() {
        return authApplicationService.getAuthenticatedUser();
    }

    public List<Conversation> getConversations() {
        User user = me();
        return conversationRepository.findByParticipantId(user.getId()).stream()
            .filter((conversation) -> conversation.getParticipants() == null
                || conversation.getParticipants().stream()
                .filter((participant) -> !participant.getId().equals(user.getId()))
                .noneMatch((participant) -> friendshipPolicy.isBlockedInAnyDirection(user, participant)))
            .toList();
    }

    public Conversation getConversation(Long id) {
        User user = me();
        Conversation conversation = conversationRepository.findById(id).orElseThrow();
        ensureParticipant(conversation, user);
        return conversation;
    }

    public List<Message> getMessages(Long conversationId) {
        User user = me();
        Conversation conversation = conversationRepository.findById(conversationId).orElseThrow();
        ensureParticipant(conversation, user);
        return messageRepository.findByConversationIdOrderByTimestampAsc(conversationId);
    }

    public Message lastMessage(Conversation conversation) {
        User user = me();
        ensureParticipant(conversation, user);
        return messageRepository.findTopByConversationIdOrderByTimestampDescIdDesc(conversation.getId()).orElse(null);
    }

    public MessagePagePayload getConversationMessagesPage(Long conversationId, Integer page, Integer size) {
        User user = me();
        Conversation conversation = conversationRepository.findById(conversationId).orElseThrow();
        ensureParticipant(conversation, user);

        int safePage = page == null || page < 1 ? 1 : page;
        int safeSize = size == null || size < 1 ? 5 : Math.min(size, 50);

        Pageable pageable = PageRequest.of(
                safePage - 1,
                safeSize,
                Sort.by(Sort.Direction.DESC, "timestamp").and(Sort.by(Sort.Direction.DESC, "id"))
        );

        Page<Message> messagePage = messageRepository.findByConversationId(conversationId, pageable);
        List<Message> orderedForChat = new ArrayList<>(messagePage.getContent());
        orderedForChat.sort(Comparator.comparing(Message::getTimestamp).thenComparing(Message::getId));

        return new MessagePagePayload(orderedForChat, messagePage.hasNext(), safePage, safeSize);
    }

    public List<User> getPeople(String search) {
        User me = me();
        String normalizedSearch = search == null ? "" : search.trim();

        List<User> users = normalizedSearch.isEmpty()
                ? userRepository.findAll()
                : userRepository.searchByNameOrUsername(normalizedSearch);

        return users.stream()
                .filter(user -> !user.getId().equals(me.getId()))
                .sorted(Comparator.comparing(User::getFullName, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    public PeoplePagePayload getPeoplePage(String search, Integer page, Integer size) {
        User me = me();
        String normalizedSearch = search == null ? "" : search.trim();

        int safePage = page == null || page < 1 ? 1 : page;
        int safeSize = size == null || size < 1 ? 12 : Math.min(size, 50);

        Pageable pageable = PageRequest.of(safePage - 1, safeSize, Sort.by(Sort.Direction.ASC, "fullName"));

        Page<User> usersPage = normalizedSearch.isEmpty()
                ? userRepository.findByIdNot(me.getId(), pageable)
                : userRepository.searchByNameOrUsernamePaged(normalizedSearch, me.getId(), pageable);

        return new PeoplePagePayload(
                usersPage.getContent(),
                (int) usersPage.getTotalElements(),
                usersPage.getTotalPages(),
                safePage,
                safeSize
        );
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
