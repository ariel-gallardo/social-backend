package com.social.network.application.service;

import com.social.network.domain.model.Conversation;
import com.social.network.domain.model.Message;

public interface ConversationCommandUseCase {
    Message sendMessage(Long conversationId, String content, String imageUrl);

    Conversation startConversation(Long userId);
}
