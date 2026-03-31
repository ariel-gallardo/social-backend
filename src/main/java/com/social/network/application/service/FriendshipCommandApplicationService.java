package com.social.network.application.service;

import com.social.network.domain.model.FriendRequest;
import com.social.network.domain.model.User;
import com.social.network.domain.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class FriendshipCommandApplicationService implements FriendshipCommandUseCase {

    private final AuthUseCase authApplicationService;
    private final UserRepository userRepository;
    private final com.social.network.domain.repository.FriendRequestRepository friendRequestRepository;
    private final FriendshipPolicy friendshipPolicyService;

    public FriendRequest sendFriendRequest(Long receiverId) {
        User requester = authApplicationService.getAuthenticatedUser();
        User receiver = userRepository.findById(receiverId).orElseThrow(() -> new RuntimeException("User not found"));

        if (requester.getId().equals(receiver.getId())) {
            throw new RuntimeException("Cannot send friend request to yourself");
        }

        FriendshipRelationshipState state = friendshipPolicyService.describeRelationship(requester, receiver);
        if (state.blockedByMe() || state.blockedByOther()) {
            throw new RuntimeException("Friendship is blocked");
        }

        if (state.pendingFromMe()) {
            throw new RuntimeException("Friend request already sent");
        }

        FriendRequest friendRequest = FriendRequest.builder()
                .requester(requester)
                .receiver(receiver)
                .status(FriendRequest.FriendRequestStatus.PENDING)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        return friendRequestRepository.save(friendRequest);
    }

    public boolean cancelFriendRequest(Long receiverId) {
        User requester = authApplicationService.getAuthenticatedUser();
        User receiver = userRepository.findById(receiverId).orElseThrow(() -> new RuntimeException("User not found"));

        Optional<FriendRequest> existing = friendRequestRepository.findByRequesterAndReceiver(requester, receiver)
                .filter((request) -> request.getStatus() == FriendRequest.FriendRequestStatus.PENDING);

        if (existing.isEmpty()) {
            return false;
        }

        friendRequestRepository.deleteById(existing.get().getId());
        return true;
    }

    public FriendRequest acceptFriendRequest(Long requestId) {
        User me = authApplicationService.getAuthenticatedUser();
        FriendRequest request = friendRequestRepository.findById(requestId)
                .orElseThrow(() -> new RuntimeException("Friend request not found"));

        if (!request.getReceiver().getId().equals(me.getId())) {
            throw new RuntimeException("Unauthorized");
        }

        request.setStatus(FriendRequest.FriendRequestStatus.ACCEPTED);
        request.setUpdatedAt(LocalDateTime.now());
        return friendRequestRepository.save(request);
    }

    public FriendRequest rejectFriendRequest(Long requestId) {
        User me = authApplicationService.getAuthenticatedUser();
        FriendRequest request = friendRequestRepository.findById(requestId)
                .orElseThrow(() -> new RuntimeException("Friend request not found"));

        if (!request.getReceiver().getId().equals(me.getId())) {
            throw new RuntimeException("Unauthorized");
        }

        request.setStatus(FriendRequest.FriendRequestStatus.REJECTED);
        request.setUpdatedAt(LocalDateTime.now());
        return friendRequestRepository.save(request);
    }

    public boolean removeFriend(Long userId) {
        User me = authApplicationService.getAuthenticatedUser();
        User otherUser = userRepository.findById(userId).orElseThrow(() -> new RuntimeException("User not found"));

        FriendshipRelationshipState state = friendshipPolicyService.describeRelationship(me, otherUser);
        Optional<FriendRequest> acceptedFriendship = state.acceptedFriendship();

        if (acceptedFriendship.isEmpty()) {
            return false;
        }

        FriendRequest friendship = acceptedFriendship.get();
        friendship.setStatus(FriendRequest.FriendRequestStatus.REJECTED);
        friendship.setUpdatedAt(LocalDateTime.now());
        friendRequestRepository.save(friendship);
        return true;
    }

    public boolean blockUser(Long userId) {
        User me = authApplicationService.getAuthenticatedUser();
        User otherUser = userRepository.findById(userId).orElseThrow(() -> new RuntimeException("User not found"));

        if (me.getId().equals(otherUser.getId())) {
            throw new RuntimeException("Cannot block yourself");
        }

        FriendshipRelationshipState state = friendshipPolicyService.describeRelationship(me, otherUser);
        Optional<FriendRequest> myRelation = state.relationFromMeToOther();

        FriendRequest blockedRelation = myRelation.orElseGet(() -> FriendRequest.builder()
                .requester(me)
                .receiver(otherUser)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build());

        blockedRelation.setStatus(FriendRequest.FriendRequestStatus.BLOCKED);
        blockedRelation.setUpdatedAt(LocalDateTime.now());
        friendRequestRepository.save(blockedRelation);

        state.relationships().stream()
                .filter((relation) -> !relation.getId().equals(blockedRelation.getId())
                        && relation.getStatus() == FriendRequest.FriendRequestStatus.ACCEPTED)
                .forEach((relation) -> {
                    relation.setStatus(FriendRequest.FriendRequestStatus.REJECTED);
                    relation.setUpdatedAt(LocalDateTime.now());
                    friendRequestRepository.save(relation);
                });

        return true;
    }

    public boolean unblockUser(Long userId) {
        User me = authApplicationService.getAuthenticatedUser();
        User otherUser = userRepository.findById(userId).orElseThrow(() -> new RuntimeException("User not found"));

        if (me.getId().equals(otherUser.getId())) {
            throw new RuntimeException("Cannot unblock yourself");
        }

        FriendshipRelationshipState state = friendshipPolicyService.describeRelationship(me, otherUser);
        Optional<FriendRequest> blockedRelation = state.blockedRelationFromMeToOther();

        blockedRelation.ifPresent(friendRequest -> friendRequestRepository.deleteById(friendRequest.getId()));
        return true;
    }
}
