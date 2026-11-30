package com.company.GymVerse.member.service.friendship;

import com.company.GymVerse.attendance.dto.MemberAttendanceSnapshot;
import com.company.GymVerse.attendance.service.AttendanceQueryPort;
import com.company.GymVerse.attendance.validations.AttendanceGeofenceValidations;
import com.company.GymVerse.exceptions.common.BadRequestException;
import com.company.GymVerse.exceptions.common.ResourceNotFoundException;
import com.company.GymVerse.member.factory.MemberOperation;
import com.company.GymVerse.member.helper.FriendStreakService;
import com.company.GymVerse.member.helper.FriendStreakStats;
import com.company.GymVerse.member.helper.MemberContextHelper;
import com.company.GymVerse.member.mapper.MemberMapper;
import com.company.GymVerse.member.request.MemberRequest;
import com.company.GymVerse.member.request.enums.MemberRequestType;
import com.company.GymVerse.member.response.MemberResponse;
import com.company.GymVerse.member.validations.MemberValidations;
import com.company.GymVerse.models.tenant.CustomFriend;
import com.company.GymVerse.models.tenant.Member;
import com.company.GymVerse.repositories.tenant.CustomFriendRepository;
import com.company.GymVerse.repositories.tenant.MemberRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;

/**
 * Orchestrates {@code GET_FRIEND_DETAIL}, returning shared gym-together stats and live presence for a friend.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FriendGymTogetherDetailService implements MemberOperation {

    private final MemberRepository memberRepository;
    private final CustomFriendRepository customFriendRepository;
    private final AttendanceQueryPort attendanceQueryPort;
    private final AttendanceGeofenceValidations geofenceValidations;
    private final FriendStreakService friendStreakService;
    private final MemberContextHelper memberContextHelper;
    private final MemberValidations validations;
    private final MemberMapper mapper;

    @Override
    public MemberRequestType getRequestType() {
        return MemberRequestType.GET_FRIEND_DETAIL;
    }

    @Override
    @Transactional(readOnly = true, transactionManager = "tenantTransactionManager")
    public MemberResponse execute(final MemberRequest request) {
        log.info("Processing GET_FRIEND_DETAIL operation");

        validations.validateMemberContext();
        validations.validateRequest(request);
        Long friendMemberId = validations.validateTargetMemberId(
                request.getFriendDetailRequest() != null ? request.getFriendDetailRequest().getFriendMemberId() : null,
                "friendMemberId is required"
        );

        Member loggedInMember = memberContextHelper.resolveCurrentMember();
        CustomFriend friendship = customFriendRepository
                .findByUserMemberIdAndFriendMemberId(loggedInMember.getId(), friendMemberId)
                .orElseThrow(() -> new BadRequestException("This member is not in your friends list"));

        Member friendMember = memberRepository.findById(friendMemberId)
                .orElseThrow(() -> new ResourceNotFoundException("Friend not found"));

        MemberAttendanceSnapshot snapshot = attendanceQueryPort.getMemberAttendanceSnapshot(friendMemberId);
        boolean inGymNow = snapshot != null && snapshot.isCheckedInToday();

        FriendStreakStats stats = friendStreakService.getStats(loggedInMember.getId(), friendMemberId);

        ZoneId zoneId = geofenceValidations.resolveGymZoneId();
        LocalDate friendsSince = friendship.getCreatedAt() != null
                ? friendship.getCreatedAt().atZone(zoneId).toLocalDate()
                : null;

        double avgPerWeek = 0.0;
        if (friendsSince != null) {
            long weeks = ChronoUnit.WEEKS.between(friendsSince, LocalDate.now(zoneId));
            long safeWeeks = Math.max(weeks, 1L);
            avgPerWeek = Math.round((stats.togetherCheckIns() / (double) safeWeeks) * 10.0) / 10.0;
        }

        return mapper.toFriendDetailResponse(
                "Friend detail fetched successfully",
                friendMember,
                friendship.getCustomName(),
                inGymNow,
                stats,
                avgPerWeek,
                friendsSince
        );
    }
}
