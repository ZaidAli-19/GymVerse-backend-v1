package com.company.GymVerse.member.service.friendship;

import com.company.GymVerse.member.factory.MemberOperation;
import com.company.GymVerse.member.helper.MemberContextHelper;
import com.company.GymVerse.member.mapper.MemberMapper;
import com.company.GymVerse.member.request.MemberRequest;
import com.company.GymVerse.member.request.enums.MemberRequestType;
import com.company.GymVerse.member.response.MemberResponse;
import com.company.GymVerse.member.response.friendship.FriendDto;
import com.company.GymVerse.member.validations.MemberValidations;
import com.company.GymVerse.models.tenant.FriendRequest;
import com.company.GymVerse.models.tenant.Member;
import com.company.GymVerse.models.tenant.enums.FriendRequestStatus;
import com.company.GymVerse.repositories.tenant.FriendRequestRepository;
import com.company.GymVerse.repositories.tenant.MemberRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Orchestrates {@code GET_FRIEND_REQUESTS}, returning pending received and sent friend requests.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FetchFriendRequestsService implements MemberOperation {

    private final FriendRequestRepository friendRequestRepository;
    private final MemberRepository memberRepository;
    private final MemberContextHelper memberContextHelper;
    private final MemberValidations validations;
    private final MemberMapper mapper;

    @Override
    public MemberRequestType getRequestType() {
        return MemberRequestType.GET_FRIEND_REQUESTS;
    }

    @Override
    @Transactional(readOnly = true, transactionManager = "tenantTransactionManager")
    public MemberResponse execute(final MemberRequest request) {
        log.info("Processing GET_FRIEND_REQUESTS operation");

        validations.validateMemberContext();
        validations.validateRequest(request);

        Member loggedInMember = memberContextHelper.resolveCurrentMember();
        Long memberId = loggedInMember.getId();

        List<FriendRequest> receivedReqs = friendRequestRepository
                .findByReceiverMemberIdAndStatus(memberId, FriendRequestStatus.PENDING);
        List<FriendRequest> sentReqs = friendRequestRepository
                .findBySenderMemberIdAndStatus(memberId, FriendRequestStatus.PENDING);

        List<Long> receivedMemberIds = receivedReqs.stream()
                .map(r -> r.getSenderMember().getId())
                .toList();
        List<Long> sentMemberIds = sentReqs.stream()
                .map(r -> r.getReceiverMember().getId())
                .toList();

        List<Member> receivedMembers = receivedMemberIds.isEmpty()
                ? List.of()
                : memberRepository.findByIdIn(receivedMemberIds);
        List<Member> sentMembers = sentMemberIds.isEmpty()
                ? List.of()
                : memberRepository.findByIdIn(sentMemberIds);

        List<FriendDto> received = receivedMembers.stream().map(mapper::toFriendRequestItem).toList();
        List<FriendDto> sent = sentMembers.stream().map(mapper::toFriendRequestItem).toList();

        return mapper.toFriendRequestsResponse("Friend requests fetched successfully", received, sent);
    }
}
