package com.social.network.application.service;

import com.social.network.domain.model.User;

public interface FriendshipPolicy {
    FriendshipRelationshipState describeRelationship(User me, User otherUser);

    boolean areFriends(User me, User otherUser);

    boolean isBlockedInAnyDirection(User me, User otherUser);
}
