package com.social.network.presentation.controller;

import com.social.network.application.service.ConversationCommandUseCase;
import com.social.network.application.service.ConversationQueryUseCase;
import com.social.network.application.service.FriendshipCommandUseCase;
import com.social.network.application.service.FriendshipQueryUseCase;
import com.social.network.application.service.RealtimeUseCase;
import com.social.network.presentation.dto.chat.FriendStatusPayload;
import com.social.network.presentation.dto.chat.MessagePagePayload;
import com.social.network.presentation.dto.chat.PeoplePagePayload;
import com.social.network.presentation.dto.chat.TypingInboundPayload;
import com.social.network.domain.model.Conversation;
import com.social.network.domain.model.FriendRequest;
import com.social.network.domain.model.Message;
import com.social.network.domain.model.User;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;

import java.security.Principal;
import java.util.List;

@Controller
public class ChatController {

    private final ConversationQueryUseCase conversationQueryApplicationService;
    private final ConversationCommandUseCase conversationCommandApplicationService;
    private final FriendshipQueryUseCase friendshipQueryApplicationService;
    private final FriendshipCommandUseCase friendshipCommandApplicationService;
    private final RealtimeUseCase realtimeApplicationService;

    public ChatController(
                ConversationQueryUseCase conversationQueryApplicationService,
                ConversationCommandUseCase conversationCommandApplicationService,
                FriendshipQueryUseCase friendshipQueryApplicationService,
                FriendshipCommandUseCase friendshipCommandApplicationService,
                RealtimeUseCase realtimeApplicationService
    ) {
        this.conversationQueryApplicationService = conversationQueryApplicationService;
        this.conversationCommandApplicationService = conversationCommandApplicationService;
        this.friendshipQueryApplicationService = friendshipQueryApplicationService;
        this.friendshipCommandApplicationService = friendshipCommandApplicationService;
        this.realtimeApplicationService = realtimeApplicationService;
    }

    @QueryMapping
    public User me() {
        return conversationQueryApplicationService.me();
    }

    @QueryMapping
    public List<Conversation> getConversations() {
        return conversationQueryApplicationService.getConversations();
    }

    @QueryMapping
    public Conversation getConversation(@Argument Long id) {
        return conversationQueryApplicationService.getConversation(id);
    }

    @QueryMapping
    public List<Message> getMessages(@Argument Long conversationId) {
        return conversationQueryApplicationService.getMessages(conversationId);
    }

    @SchemaMapping(typeName = "Conversation", field = "lastMessage")
    public Message lastMessage(Conversation conversation) {
        return conversationQueryApplicationService.lastMessage(conversation);
    }

    @QueryMapping
    public MessagePagePayload getConversationMessagesPage(@Argument Long conversationId, @Argument Integer page, @Argument Integer size) {
        return conversationQueryApplicationService.getConversationMessagesPage(conversationId, page, size);
    }

    @QueryMapping
    public List<User> getPeople(@Argument String search) {
        return conversationQueryApplicationService.getPeople(search);
    }

    @QueryMapping
    public PeoplePagePayload getPeoplePage(@Argument String search, @Argument Integer page, @Argument Integer size) {
        return conversationQueryApplicationService.getPeoplePage(search, page, size);
    }

    @QueryMapping
    public List<FriendRequest> getFriendRequests() {
        return friendshipQueryApplicationService.getFriendRequests();
    }

    @QueryMapping
    public FriendStatusPayload getFriendStatus(@Argument Long userId) {
        return friendshipQueryApplicationService.getFriendStatus(userId);
    }

    @MutationMapping
    public Message sendMessage(@Argument Long conversationId, @Argument String content, @Argument String imageUrl) {
        return conversationCommandApplicationService.sendMessage(conversationId, content, imageUrl);
    }

    @MutationMapping
    public Conversation startConversation(@Argument Long userId) {
        return conversationCommandApplicationService.startConversation(userId);
    }

    @MutationMapping
    public FriendRequest sendFriendRequest(@Argument Long receiverId) {
        return friendshipCommandApplicationService.sendFriendRequest(receiverId);
    }

    @MutationMapping
    public boolean cancelFriendRequest(@Argument Long receiverId) {
        return friendshipCommandApplicationService.cancelFriendRequest(receiverId);
    }

    @MutationMapping
    public FriendRequest acceptFriendRequest(@Argument Long requestId) {
        return friendshipCommandApplicationService.acceptFriendRequest(requestId);
    }

    @MutationMapping
    public FriendRequest rejectFriendRequest(@Argument Long requestId) {
        return friendshipCommandApplicationService.rejectFriendRequest(requestId);
    }

    @MutationMapping
    public boolean removeFriend(@Argument Long userId) {
        return friendshipCommandApplicationService.removeFriend(userId);
    }

    @MutationMapping
    public boolean blockUser(@Argument Long userId) {
        return friendshipCommandApplicationService.blockUser(userId);
    }

    @MutationMapping
    public boolean unblockUser(@Argument Long userId) {
        return friendshipCommandApplicationService.unblockUser(userId);
    }

    @MessageMapping("/typing/{conversationId}")
    public void typing(@DestinationVariable Long conversationId, @Payload TypingInboundPayload payload, Principal principal) {
        realtimeApplicationService.typing(conversationId, payload, principal);
    }

    @MessageMapping("/read/{conversationId}")
    public void read(@DestinationVariable Long conversationId, Principal principal) {
        realtimeApplicationService.read(conversationId, principal);
    }
}
