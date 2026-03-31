package com.social.network.application.service;

import com.social.network.domain.model.Conversation;
import com.social.network.domain.model.Message;
import com.social.network.presentation.dto.chat.TypingInboundPayload;

import java.security.Principal;

public interface RealtimeUseCase {
    void broadcastMessage(Conversation conversation, Message message);

    void broadcastConversationRefresh(Conversation conversation);

    void typing(Long conversationId, TypingInboundPayload payload, Principal principal);

    void read(Long conversationId, Principal principal);
}
