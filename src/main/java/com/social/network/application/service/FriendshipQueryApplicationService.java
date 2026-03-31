package com.social.network.application.service;

import com.social.network.domain.model.FriendRequest;
import com.social.network.domain.model.User;
import com.social.network.domain.repository.FriendRequestRepository;
import com.social.network.domain.repository.UserRepository;
import com.social.network.presentation.dto.chat.FriendStatusPayload;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class FriendshipQueryApplicationService implements FriendshipQueryUseCase {

    private final AuthUseCase authApplicationService;
    private final UserRepository userRepository;
    private final FriendRequestRepository friendRequestRepository;
    private final FriendshipPolicy friendshipPolicyService;

    public List<FriendRequest> getFriendRequests() {
        User me = authApplicationService.getAuthenticatedUser();
        return friendRequestRepository.findByReceiverAndStatus(me, FriendRequest.FriendRequestStatus.PENDING);
    }

    public FriendStatusPayload getFriendStatus(Long userId) {
        User me = authApplicationService.getAuthenticatedUser();
        User otherUser = userRepository.findById(userId).orElseThrow(() -> new RuntimeException("User not found"));
        FriendshipRelationshipState state = friendshipPolicyService.describeRelationship(me, otherUser);

        String status = state.blockedByMe()
                ? "BLOCKED"
                : state.blockedByOther()
                ? "BLOCKED_BY_OTHER"
                : state.isFriend()
                ? "FRIEND"
                : state.pendingFromMe()
                ? "PENDING"
                : "NONE";

        return new FriendStatusPayload(userId, status, state.isFriend(), state.pendingFromMe());
    }
}
