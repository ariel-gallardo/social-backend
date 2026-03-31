package com.social.network.presentation.dto.chat;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class WsTypingPayload {
    private String conversationId;
    private String userId;
    private String fullName;
    private boolean typing;
    private String timestamp;
}