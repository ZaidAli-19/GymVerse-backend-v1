package com.company.GymVerse.member.service.friendship;

import com.company.GymVerse.attendance.service.AttendanceQueryPort;
import com.company.GymVerse.member.factory.MemberOperation;
import com.company.GymVerse.member.helper.FriendStreakService;
import com.company.GymVerse.member.helper.FriendStreakStats;
import com.company.GymVerse.member.helper.MemberContextHelper;
import com.company.GymVerse.member.mapper.MemberMapper;
import com.company.GymVerse.member.request.MemberRequest;
import com.company.GymVerse.member.request.enums.MemberRequestType;
import com.company.GymVerse.member.response.MemberResponse;
import com.company.GymVerse.member.response.friendship.FriendDto;
import com.company.GymVerse.member.validations.MemberValidations;
import com.company.GymVerse.models.tenant.CustomFriend;
import com.company.GymVerse.models.tenant.Member;
import com.company.GymVerse.models.tenant.enums.FriendRequestStatus;
import com.company.GymVerse.repositories.tenant.CustomFriendRepository;
import com.company.GymVerse.repositories.tenant.FriendRequestRepository;
import com.company.GymVerse.repositories.tenant.MemberRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Orchestrates {@code GET_MY_FRIENDS}, returning friend counts, live gym occupancy via {@link AttendanceQueryPort},
 * custom display names, and shared streak stats.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FriendsDashboardService implements MemberOperation {

    private final FriendRequestRepository friendRequestRepository;
    private final MemberRepository memberRepository;
    private final CustomFriendRepository customFriendRepository;
    private final AttendanceQueryPort attendanceQueryPort;
    private final FriendStreakService friendStreakService;
    private final MemberContextHelper memberContextHelper;
    private final MemberValidations validations;
    private final MemberMapper mapper;

    @Override
    public MemberRequestType getRequestType() {
        return MemberRequestType.GET_MY_FRIENDS;
    }

    @Override
    @Transactional(readOnly = true, transactionManager = "tenantTransactionManager")
    public MemberResponse execute(final MemberRequest request) {
        log.info("Processing GET_MY_FRIENDS operation");

        validations.validateMemberContext();
        validations.validateRequest(request);

        Member loggedInMember = memberContextHelper.resolveCurrentMember();
        Long myMemberId = loggedInMember.getId();

        List<CustomFriend> customFriends = customFriendRepository.findByUserMemberId(myMemberId);
        Map<Long, String> customNamesByFriendId = new HashMap<>();
        List<Long> friendMemberIds = customFriends.stream()
                .map(cf -> {
                    Long fId = cf.getFriendMember().getId();
                    customNamesByFriendId.put(fId, cf.getCustomName());
                    return fId;
                })
                .toList();

        List<Member> friendMembers = friendMemberIds.isEmpty()
                ? List.of()
                : memberRepository.findByIdIn(friendMemberIds);

        Set<Long> liveMemberIds = new HashSet<>(attendanceQueryPort.getLiveMemberIds());

        List<FriendDto> friends = friendMembers.stream()
                .map(friendMember -> {
                    boolean inGymNow = liveMemberIds.contains(friendMember.getId());
                    FriendStreakStats stats = friendStreakService.getStats(myMemberId, friendMember.getId());
                    return mapper.toFriendSummary(
                            friendMember,
                            customNamesByFriendId.get(friendMember.getId()),
                            inGymNow,
                            stats
                    );
                })
                .toList();

        long received = friendRequestRepository
                .findByReceiverMemberIdAndStatus(myMemberId, FriendRequestStatus.PENDING)
                .size();
        long sent = friendRequestRepository
                .findBySenderMemberIdAndStatus(myMemberId, FriendRequestStatus.PENDING)
                .size();

        return mapper.toFriendsDashboardResponse("Friends fetched successfully", received, sent, friends);
    }
}
