package com.social.network.application.service;

import com.social.network.domain.model.FriendRequest;

public interface FriendshipCommandUseCase {
    FriendRequest sendFriendRequest(Long receiverId);

    boolean cancelFriendRequest(Long receiverId);

    FriendRequest acceptFriendRequest(Long requestId);

    FriendRequest rejectFriendRequest(Long requestId);

    boolean removeFriend(Long userId);

    boolean blockUser(Long userId);

    boolean unblockUser(Long userId);
}
