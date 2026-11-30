package com.company.GymVerse.member.service.friendship;

import com.company.GymVerse.exceptions.common.BadRequestException;
import com.company.GymVerse.exceptions.common.ResourceNotFoundException;
import com.company.GymVerse.member.factory.MemberOperation;
import com.company.GymVerse.member.helper.MemberContextHelper;
import com.company.GymVerse.member.mapper.MemberMapper;
import com.company.GymVerse.member.request.MemberRequest;
import com.company.GymVerse.member.request.enums.MemberRequestType;
import com.company.GymVerse.member.response.MemberResponse;
import com.company.GymVerse.member.validations.MemberValidations;
import com.company.GymVerse.models.tenant.CustomFriend;
import com.company.GymVerse.models.tenant.FriendRequest;
import com.company.GymVerse.models.tenant.Member;
import com.company.GymVerse.models.tenant.enums.FriendRequestStatus;
import com.company.GymVerse.repositories.tenant.CustomFriendRepository;
import com.company.GymVerse.repositories.tenant.FriendRequestRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

/**
 * Orchestrates accepting a pending friend request and creating bidirectional {@link CustomFriend} rows.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AcceptFriendRequestService implements MemberOperation {

    private final FriendRequestRepository friendRequestRepository;
    private final CustomFriendRepository customFriendRepository;
    private final MemberContextHelper memberContextHelper;
    private final MemberValidations validations;
    private final MemberMapper mapper;

    @Override
    public MemberRequestType getRequestType() {
        return MemberRequestType.ACCEPT_FRIEND_REQUEST;
    }

    @Override
    @Transactional(transactionManager = "tenantTransactionManager")
    public MemberResponse execute(final MemberRequest request) {
        log.info("Processing ACCEPT_FRIEND_REQUEST operation");

        validations.validateMemberContext();
        validations.validateRequest(request);
        Long senderMemberId = validations.validateTargetMemberId(
                request.getAcceptFriendRequest() != null ? request.getAcceptFriendRequest().getSenderMemberId() : null,
                "Sender member id is required"
        );

        Member receiver = memberContextHelper.resolveCurrentMember();
        FriendRequest friendRequest = friendRequestRepository
                .findBySenderMemberIdAndReceiverMemberId(senderMemberId, receiver.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Friend request not found"));

        if (friendRequest.getStatus() != FriendRequestStatus.PENDING) {
            throw new BadRequestException("Friend request is not pending");
        }

        friendRequest.setStatus(FriendRequestStatus.ACCEPTED);
        friendRequestRepository.save(friendRequest);

        Instant now = Instant.now();
        Member sender = friendRequest.getSenderMember();

        customFriendRepository.save(CustomFriend.builder()
                .userMember(sender)
                .friendMember(receiver)
                .createdAt(now)
                .build());

        customFriendRepository.save(CustomFriend.builder()
                .userMember(receiver)
                .friendMember(sender)
                .createdAt(now)
                .build());

        return mapper.toMessageResponse("Friend request accepted");
    }
}
