package com.social.network.application.service;

import com.social.network.domain.model.FriendRequest;
import com.social.network.presentation.dto.chat.FriendStatusPayload;

import java.util.List;

public interface FriendshipQueryUseCase {
    List<FriendRequest> getFriendRequests();

    FriendStatusPayload getFriendStatus(Long userId);
}
