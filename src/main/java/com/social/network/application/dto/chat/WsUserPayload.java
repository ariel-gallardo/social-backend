package com.social.network.presentation.dto.chat;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class WsUserPayload {
    private String id;
    private String username;
    private String fullName;
    private String avatarUrl;
    private boolean isActive;
}