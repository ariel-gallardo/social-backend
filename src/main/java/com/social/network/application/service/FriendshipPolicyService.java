package com.social.network.application.service;

import com.social.network.domain.model.FriendRequest;
import com.social.network.domain.model.User;
import com.social.network.domain.repository.FriendRequestRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class FriendshipPolicyService implements FriendshipPolicy {

    private final FriendRequestRepository friendRequestRepository;

    public FriendshipRelationshipState describeRelationship(User me, User otherUser) {
        List<FriendRequest> relationships = friendRequestRepository.findRelationshipsBetween(me, otherUser);

        boolean isFriend = relationships.stream()
                .anyMatch(relation -> relation.getStatus() == FriendRequest.FriendRequestStatus.ACCEPTED);

        boolean blockedByMe = relationships.stream().anyMatch((relation) ->
                relation.getRequester().getId().equals(me.getId())
                        && relation.getReceiver().getId().equals(otherUser.getId())
                        && relation.getStatus() == FriendRequest.FriendRequestStatus.BLOCKED
        );

        boolean blockedByOther = relationships.stream().anyMatch((relation) ->
                relation.getRequester().getId().equals(otherUser.getId())
                        && relation.getReceiver().getId().equals(me.getId())
                        && relation.getStatus() == FriendRequest.FriendRequestStatus.BLOCKED
        );

        boolean pendingFromMe = relationships.stream().anyMatch((relation) ->
                relation.getRequester().getId().equals(me.getId())
                        && relation.getReceiver().getId().equals(otherUser.getId())
                        && relation.getStatus() == FriendRequest.FriendRequestStatus.PENDING
        );

        Optional<FriendRequest> acceptedFriendship = relationships.stream()
                .filter((relation) -> relation.getStatus() == FriendRequest.FriendRequestStatus.ACCEPTED)
                .findFirst();

        Optional<FriendRequest> relationFromMeToOther = relationships.stream()
                .filter((relation) -> relation.getRequester().getId().equals(me.getId())
                        && relation.getReceiver().getId().equals(otherUser.getId()))
                .findFirst();

        Optional<FriendRequest> blockedRelationFromMeToOther = relationships.stream()
                .filter((relation) -> relation.getRequester().getId().equals(me.getId())
                        && relation.getReceiver().getId().equals(otherUser.getId())
                        && relation.getStatus() == FriendRequest.FriendRequestStatus.BLOCKED)
                .findFirst();

        return new FriendshipRelationshipState(
                relationships,
                isFriend,
                blockedByMe,
                blockedByOther,
                pendingFromMe,
                acceptedFriendship,
                relationFromMeToOther,
                blockedRelationFromMeToOther
        );
    }

    public boolean areFriends(User me, User otherUser) {
        return describeRelationship(me, otherUser).isFriend();
    }

    public boolean isBlockedInAnyDirection(User me, User otherUser) {
        FriendshipRelationshipState state = describeRelationship(me, otherUser);
        return state.blockedByMe() || state.blockedByOther();
    }
}
