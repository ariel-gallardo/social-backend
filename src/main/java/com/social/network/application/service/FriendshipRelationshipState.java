package com.social.network.application.service;

import com.social.network.domain.model.FriendRequest;

import java.util.List;
import java.util.Optional;

public record FriendshipRelationshipState(
        List<FriendRequest> relationships,
        boolean isFriend,
        boolean blockedByMe,
        boolean blockedByOther,
        boolean pendingFromMe,
        Optional<FriendRequest> acceptedFriendship,
        Optional<FriendRequest> relationFromMeToOther,
        Optional<FriendRequest> blockedRelationFromMeToOther
) {
}
