package com.social.network.presentation.dto.websocket;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PresencePayload {
    private String userId;
    private boolean isActive;
}