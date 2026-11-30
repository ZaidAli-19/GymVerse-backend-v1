package com.company.GymVerse.member.mapper;

import com.company.GymVerse.attendance.dto.AttendanceHistoryData;
import com.company.GymVerse.attendance.dto.CheckInResult;
import com.company.GymVerse.attendance.dto.CheckOutResult;
import com.company.GymVerse.member.helper.FriendStreakStats;
import com.company.GymVerse.member.response.MemberResponse;
import com.company.GymVerse.member.response.attendance.CheckInResponse;
import com.company.GymVerse.member.response.attendance.CheckOutResponse;
import com.company.GymVerse.member.response.friendship.FriendDetailDto;
import com.company.GymVerse.member.response.friendship.FriendDto;
import com.company.GymVerse.member.response.friendship.FriendRequestsResponse;
import com.company.GymVerse.member.response.friendship.FriendsDashboardResponse;
import com.company.GymVerse.member.response.friendship.MemberData;
import com.company.GymVerse.member.response.friendship.SearchMembersResponse;
import com.company.GymVerse.member.response.membership.CurrentMembershipResponse;
import com.company.GymVerse.member.response.membership.MemberPlanCatalogResponse;
import com.company.GymVerse.member.response.membership.MemberPlanItemResponse;
import com.company.GymVerse.models.tenant.GymFacility;
import com.company.GymVerse.models.tenant.Member;
import com.company.GymVerse.models.tenant.MembershipPlan;
import com.company.GymVerse.models.tenant.PlanTier;
import com.company.GymVerse.models.tenant.TenantUser;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Collections;
import java.util.List;

/**
 * Handwritten mapper implementation for the Tenant Member gateway.
 */
@Component
public class MemberMapperImpl implements MemberMapper {

    @Override
    public MemberResponse toMessageResponse(final String message) {
        return toMessageResponse(message, 200);
    }

    @Override
    public MemberResponse toMessageResponse(final String message, final int httpStatus) {
        return MemberResponse.builder()
                .message(message)
                .status(httpStatus)
                .timestamp(Instant.now())
                .build();
    }

    @Override
    public MemberResponse toCheckInResponse(final String message, final CheckInResult result) {
        CheckInResponse payload = result != null
                ? CheckInResponse.builder().checkInTime(result.getCheckInTime()).build()
                : null;
        return MemberResponse.builder()
                .message(message)
                .status(200)
                .timestamp(Instant.now())
                .checkInResponse(payload)
                .build();
    }

    @Override
    public MemberResponse toCheckOutResponse(final String message, final CheckOutResult result) {
        CheckOutResponse payload = result != null
                ? CheckOutResponse.builder()
                        .checkOutTime(result.getCheckOutTime())
                        .autoCheckedOut(result.isAutoCheckedOut())
                        .build()
                : null;
        return MemberResponse.builder()
                .message(message)
                .status(200)
                .timestamp(Instant.now())
                .checkOutResponse(payload)
                .build();
    }

    @Override
    public MemberResponse toAttendanceHistoryResponse(final String message, final AttendanceHistoryData history) {
        return MemberResponse.builder()
                .message(message)
                .status(200)
                .timestamp(Instant.now())
                .attendanceHistoryResponse(history)
                .build();
    }

    @Override
    public MemberData toMemberData(final Member member) {
        if (member == null) {
            return null;
        }
        TenantUser user = member.getUser();
        String fullName = buildFullName(user);
        return MemberData.builder()
                .name(fullName)
                .memberId(member.getId() != null ? member.getId().toString() : null)
                .gymId(member.getGymId())
                .userId(user != null && user.getId() != null ? user.getId().toString() : null)
                .email(user != null ? user.getEmail() : null)
                .build();
    }

    @Override
    public MemberResponse toSearchMembersResponse(final String message, final List<MemberData> members) {
        return MemberResponse.builder()
                .message(message)
                .status(200)
                .timestamp(Instant.now())
                .searchMembersResponse(SearchMembersResponse.builder()
                        .members(members != null ? members : Collections.emptyList())
                        .build())
                .build();
    }

    @Override
    public FriendDto toFriendRequestItem(final Member member) {
        if (member == null) {
            return null;
        }
        TenantUser user = member.getUser();
        return FriendDto.builder()
                .name(buildFullName(user))
                .memberId(member.getId())
                .userId(user != null ? user.getId() : null)
                .gymId(member.getGymId())
                .currentStreak(0)
                .build();
    }

    @Override
    public FriendDto toFriendSummary(
            final Member friendMember,
            final String customName,
            final boolean inGymNow,
            final FriendStreakStats stats
    ) {
        if (friendMember == null) {
            return null;
        }
        TenantUser user = friendMember.getUser();
        String realName = buildFullName(user);
        String displayName = (customName != null && !customName.isBlank()) ? customName : realName;
        FriendStreakStats safeStats = stats != null ? stats : FriendStreakStats.empty();

        return FriendDto.builder()
                .name(displayName)
                .memberId(friendMember.getId())
                .userId(user != null ? user.getId() : null)
                .gymId(friendMember.getGymId())
                .inGymNow(inGymNow)
                .togetherCheckIns(safeStats.togetherCheckIns())
                .togetherCheckOuts(safeStats.togetherCheckOuts())
                .currentStreak(safeStats.currentStreak())
                .bestStreak(safeStats.longestStreak())
                .lastTogether(safeStats.lastTogetherDate())
                .build();
    }

    @Override
    public MemberResponse toFriendRequestsResponse(
            final String message,
            final List<FriendDto> receivedRequests,
            final List<FriendDto> sentRequests
    ) {
        return MemberResponse.builder()
                .message(message)
                .status(200)
                .timestamp(Instant.now())
                .friendRequestsResponse(FriendRequestsResponse.builder()
                        .receivedRequestsList(receivedRequests != null ? receivedRequests : Collections.emptyList())
                        .sentRequestsList(sentRequests != null ? sentRequests : Collections.emptyList())
                        .build())
                .build();
    }

    @Override
    public MemberResponse toFriendsDashboardResponse(
            final String message,
            final long receivedCount,
            final long sentCount,
            final List<FriendDto> friends
    ) {
        List<FriendDto> safeFriends = friends != null ? friends : Collections.emptyList();
        return MemberResponse.builder()
                .message(message)
                .status(200)
                .timestamp(Instant.now())
                .friendsDashboardResponse(FriendsDashboardResponse.builder()
                        .totalFriends((long) safeFriends.size())
                        .receivedRequests(receivedCount)
                        .sentRequests(sentCount)
                        .friends(safeFriends)
                        .build())
                .build();
    }

    @Override
    public MemberResponse toFriendDetailResponse(
            final String message,
            final Member friendMember,
            final String customName,
            final boolean inGymNow,
            final FriendStreakStats stats,
            final double avgPerWeek,
            final LocalDate friendsSince
    ) {
        TenantUser user = friendMember != null ? friendMember.getUser() : null;
        FriendStreakStats safeStats = stats != null ? stats : FriendStreakStats.empty();

        FriendDetailDto detail = FriendDetailDto.builder()
                .name(buildFullName(user))
                .customName(customName)
                .memberId(friendMember != null ? friendMember.getId() : null)
                .userId(user != null ? user.getId() : null)
                .gymId(friendMember != null ? friendMember.getGymId() : null)
                .inGymNow(inGymNow)
                .togetherCheckIns(safeStats.togetherCheckIns())
                .togetherCheckOuts(safeStats.togetherCheckOuts())
                .currentStreak(safeStats.currentStreak())
                .bestStreak(safeStats.longestStreak())
                .avgPerWeek(avgPerWeek)
                .friendsSince(friendsSince)
                .lastTogether(safeStats.lastTogetherDate())
                .build();

        return MemberResponse.builder()
                .message(message)
                .status(200)
                .timestamp(Instant.now())
                .friendDetailResponse(detail)
                .build();
    }

    @Override
    public MemberResponse toCurrentMembershipResponse(
            final String message,
            final CurrentMembershipResponse currentMembership
    ) {
        return MemberResponse.builder()
                .message(message)
                .status(200)
                .timestamp(Instant.now())
                .currentMembershipResponse(currentMembership)
                .build();
    }

    @Override
    public MemberPlanItemResponse toMemberPlanItem(final MembershipPlan plan) {
        if (plan == null) {
            return null;
        }
        PlanTier tier = plan.getPlanTier();
        List<String> facilityNames = plan.getFacilities() == null
                ? Collections.emptyList()
                : plan.getFacilities().stream()
                .map(GymFacility::getName)
                .sorted(String::compareToIgnoreCase)
                .toList();

        boolean hasOffer = plan.getDiscountType() != null
                && plan.getDiscountValue() != null
                && plan.getDiscountValue().compareTo(BigDecimal.ZERO) > 0;

        return MemberPlanItemResponse.builder()
                .id(plan.getId())
                .name(plan.getName())
                .description(plan.getDescription())
                .tierId(tier != null ? tier.getId() : null)
                .tierName(tier != null ? tier.getName() : null)
                .themeKey(tier != null ? tier.getThemeKey() : null)
                .facilities(facilityNames)
                .basePrice(plan.getBasePrice())
                .discountType(plan.getDiscountType())
                .discountValue(plan.getDiscountValue())
                .finalPrice(plan.getFinalPrice())
                .hasOffer(hasOffer)
                .durationDays(plan.getDurationDays())
                .build();
    }

    @Override
    public MemberResponse toPlanCatalogResponse(
            final String message,
            final List<MembershipPlan> plans
    ) {
        List<MemberPlanItemResponse> items = plans == null
                ? Collections.emptyList()
                : plans.stream().map(this::toMemberPlanItem).toList();

        return MemberResponse.builder()
                .message(message)
                .status(200)
                .timestamp(Instant.now())
                .planCatalogResponse(MemberPlanCatalogResponse.builder()
                        .totalPlans(items.size())
                        .plans(items)
                        .build())
                .build();
    }

    protected String buildFullName(final TenantUser user) {
        if (user == null) {
            return null;
        }
        String first = user.getFirstName() != null ? user.getFirstName().trim() : "";
        String last = user.getLastName() != null ? user.getLastName().trim() : "";
        String combined = (first + " " + last).trim();
        return combined.isEmpty() ? null : combined;
    }
}
