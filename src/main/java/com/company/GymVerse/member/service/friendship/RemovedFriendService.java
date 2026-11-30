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
import com.company.GymVerse.models.tenant.FriendRequest;
import com.company.GymVerse.models.tenant.Member;
import com.company.GymVerse.models.tenant.enums.FriendRequestStatus;
import com.company.GymVerse.repositories.tenant.CustomFriendRepository;
import com.company.GymVerse.repositories.tenant.FriendRequestRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Orchestrates removing an active friend and cleaning up bidirectional {@link com.company.GymVerse.models.tenant.CustomFriend} rows.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RemovedFriendService implements MemberOperation {

    private final FriendRequestRepository friendRequestRepository;
    private final CustomFriendRepository customFriendRepository;
    private final MemberContextHelper memberContextHelper;
    private final MemberValidations validations;
    private final MemberMapper mapper;

    @Override
    public MemberRequestType getRequestType() {
        return MemberRequestType.REMOVED_FRIEND;
    }

    @Override
    @Transactional(transactionManager = "tenantTransactionManager")
    public MemberResponse execute(final MemberRequest request) {
        log.info("Processing REMOVED_FRIEND operation");

        validations.validateMemberContext();
        validations.validateRequest(request);
        Long friendMemberId = validations.validateTargetMemberId(
                request.getRemoveFriendRequest() != null ? request.getRemoveFriendRequest().getFriendMemberId() : null,
                "Friend member id is required"
        );

        Member loggedInMember = memberContextHelper.resolveCurrentMember();
        Long myMemberId = loggedInMember.getId();

        FriendRequest activeRequest = friendRequestRepository
                .findBySenderMemberIdAndReceiverMemberIdAndStatus(myMemberId, friendMemberId, FriendRequestStatus.ACCEPTED)
                .or(() -> friendRequestRepository.findBySenderMemberIdAndReceiverMemberIdAndStatus(
                        friendMemberId, myMemberId, FriendRequestStatus.ACCEPTED))
                .orElseGet(() -> {
                    boolean anyRequestExists = friendRequestRepository
                            .findBySenderMemberIdAndReceiverMemberId(myMemberId, friendMemberId)
                            .or(() -> friendRequestRepository.findBySenderMemberIdAndReceiverMemberId(friendMemberId, myMemberId))
                            .isPresent();
                    if (anyRequestExists) {
                        throw new BadRequestException("This member is not your active friend");
                    }
                    throw new ResourceNotFoundException("Friend request not found");
                });

        activeRequest.setStatus(FriendRequestStatus.REMOVED);
        friendRequestRepository.save(activeRequest);

        customFriendRepository.deleteByUserMemberIdAndFriendMemberId(myMemberId, friendMemberId);
        customFriendRepository.deleteByUserMemberIdAndFriendMemberId(friendMemberId, myMemberId);

        return mapper.toMessageResponse("Friend removed successfully");
    }
}
