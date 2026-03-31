package com.social.network.presentation.dto.chat;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class WsConversationPayload {
    private String id;
    private String updatedAt;
    private List<WsUserPayload> participants;
    private WsMessagePayload lastMessage;
}