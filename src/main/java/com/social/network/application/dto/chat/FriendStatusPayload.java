package com.social.network.presentation.dto.chat;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class FriendStatusPayload {
    private Long userId;
    private String status;
    private boolean isFriend;
    private boolean hasPendingRequest;
}