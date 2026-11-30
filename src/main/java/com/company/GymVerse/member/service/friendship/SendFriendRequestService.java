package com.company.GymVerse.member.service.friendship;

import com.company.GymVerse.exceptions.common.BadRequestException;
import com.company.GymVerse.exceptions.common.ConflictException;
import com.company.GymVerse.exceptions.common.ResourceNotFoundException;
import com.company.GymVerse.member.factory.MemberOperation;
import com.company.GymVerse.member.helper.MemberContextHelper;
import com.company.GymVerse.member.mapper.MemberMapper;
import com.company.GymVerse.member.request.MemberRequest;
import com.company.GymVerse.member.request.enums.MemberRequestType;
import com.company.GymVerse.member.response.MemberResponse;
import com.company.GymVerse.member.validations.MemberValidations;
import com.company.GymVerse.models.tenant.FriendRequest;
import com.company.GymVerse.models.tenant.Member;
import com.company.GymVerse.models.tenant.enums.FriendRequestStatus;
import com.company.GymVerse.repositories.tenant.CustomFriendRepository;
import com.company.GymVerse.repositories.tenant.FriendRequestRepository;
import com.company.GymVerse.repositories.tenant.MemberRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * Orchestrates sending a friend request while enforcing self, existing-friend,
 * reverse-pending, and {@code uq_fr_sender_receiver} invariants.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SendFriendRequestService implements MemberOperation {

    private final FriendRequestRepository friendRequestRepository;
    private final CustomFriendRepository customFriendRepository;
    private final MemberRepository memberRepository;
    private final MemberContextHelper memberContextHelper;
    private final MemberValidations validations;
    private final MemberMapper mapper;

    @Override
    public MemberRequestType getRequestType() {
        return MemberRequestType.SEND_FRIEND_REQUEST;
    }

    @Override
    @Transactional(transactionManager = "tenantTransactionManager")
    public MemberResponse execute(final MemberRequest request) {
        log.info("Processing SEND_FRIEND_REQUEST operation");

        validations.validateMemberContext();
        validations.validateRequest(request);
        Long receiverMemberId = validations.validateTargetMemberId(
                request.getSendFriendRequest() != null ? request.getSendFriendRequest().getReceiverMemberId() : null,
                "Receiver member id is required"
        );

        Member sender = memberContextHelper.resolveCurrentMember();
        Member receiver = memberRepository.findById(receiverMemberId)
                .orElseThrow(() -> new ResourceNotFoundException("Receiver member not found"));

        if (sender.getId().equals(receiver.getId())) {
            throw new BadRequestException("You cannot send friend request to yourself");
        }

        if (customFriendRepository.existsByUserMemberIdAndFriendMemberId(sender.getId(), receiver.getId())) {
            throw new ConflictException("Member is already your friend");
        }

        Optional<FriendRequest> reverseRequest = friendRequestRepository
                .findBySenderMemberIdAndReceiverMemberId(receiver.getId(), sender.getId());
        if (reverseRequest.isPresent()
                && (reverseRequest.get().getStatus() == FriendRequestStatus.PENDING
                || reverseRequest.get().getStatus() == FriendRequestStatus.ACCEPTED)) {
            throw new ConflictException("Friend request already exists");
        }

        Optional<FriendRequest> forwardRequest = friendRequestRepository
                .findBySenderMemberIdAndReceiverMemberId(sender.getId(), receiver.getId());

        if (forwardRequest.isPresent()) {
            FriendRequest existing = forwardRequest.get();
            if (existing.getStatus() == FriendRequestStatus.PENDING
                    || existing.getStatus() == FriendRequestStatus.ACCEPTED) {
                throw new ConflictException("Friend request already exists");
            }
            // Re-open previously REJECTED or REMOVED row to preserve uq_fr_sender_receiver
            existing.setStatus(FriendRequestStatus.PENDING);
            friendRequestRepository.save(existing);
            return mapper.toMessageResponse("Friend request sent");
        }

        friendRequestRepository.save(FriendRequest.builder()
                .senderMember(sender)
                .receiverMember(receiver)
                .status(FriendRequestStatus.PENDING)
                .build());

        return mapper.toMessageResponse("Friend request sent");
    }
}
