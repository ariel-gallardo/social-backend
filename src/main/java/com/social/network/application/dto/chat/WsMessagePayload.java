package com.social.network.presentation.dto.chat;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class WsMessagePayload {
    private String id;
    private String conversationId;
    private String content;
    private String imageUrl;
    private String timestamp;
    private WsUserPayload sender;
}