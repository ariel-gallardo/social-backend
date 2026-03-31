package com.social.network.application.service;

import com.social.network.domain.model.Conversation;
import com.social.network.domain.model.Message;
import com.social.network.domain.model.User;
import com.social.network.presentation.dto.chat.MessagePagePayload;
import com.social.network.presentation.dto.chat.PeoplePagePayload;

import java.util.List;

public interface ConversationQueryUseCase {
    User me();

    List<Conversation> getConversations();

    Conversation getConversation(Long id);

    List<Message> getMessages(Long conversationId);

    Message lastMessage(Conversation conversation);

    MessagePagePayload getConversationMessagesPage(Long conversationId, Integer page, Integer size);

    List<User> getPeople(String search);

    PeoplePagePayload getPeoplePage(String search, Integer page, Integer size);
}
