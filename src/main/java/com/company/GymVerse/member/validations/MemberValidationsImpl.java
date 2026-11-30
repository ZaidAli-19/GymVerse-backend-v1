package com.company.GymVerse.member.validations;

import com.company.GymVerse.attendance.enums.AttendanceHistoryRange;
import com.company.GymVerse.exceptions.common.BadRequestException;
import com.company.GymVerse.exceptions.common.ForbiddenException;
import com.company.GymVerse.member.request.MemberRequest;
import com.company.GymVerse.member.request.attendance.FetchAttendanceHistoryRequest;
import com.company.GymVerse.member.request.attendance.GeoCoordinatesRequest;
import com.company.GymVerse.member.request.friendship.CustomFriendNameRequest;
import com.company.GymVerse.member.request.friendship.SearchMemberRequest;
import com.company.GymVerse.member.request.membership.RequestMembershipRequest;
import com.company.GymVerse.multitanancy.TenantContext;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/**
 * Concrete implementation of {@link MemberValidations} enforcing tenant boundary,
 * {@code ROLE_MEMBER} authorization, and request envelope invariants.
 */
@Component
public class MemberValidationsImpl implements MemberValidations {

    @Override
    public void validateMemberContext() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || authentication.getName() == null || authentication.getName().isBlank()
                || "anonymousUser".equalsIgnoreCase(String.valueOf(authentication.getPrincipal()))) {
            throw new BadCredentialsException("Full authentication is required to access member endpoints");
        }

        if (TenantContext.getCurrentTenant() == null) {
            throw new ForbiddenException(
                    "Tenant-scoped member token required; master account tokens cannot access member endpoints"
            );
        }

        boolean hasMemberRole = authentication.getAuthorities().stream()
                .anyMatch(a -> "ROLE_MEMBER".equalsIgnoreCase(a.getAuthority()));

        if (!hasMemberRole) {
            throw new ForbiddenException("Access denied: caller does not possess ROLE_MEMBER authority");
        }
    }

    @Override
    public void validateRequest(final MemberRequest request) {
        if (request == null || request.getMemberRequestType() == null) {
            throw new BadRequestException("memberRequestType must not be null");
        }
    }

    @Override
    public GeoCoordinatesRequest validateCoordinatesRequest(final GeoCoordinatesRequest payload) {
        if (payload == null || payload.getLatitude() == null || payload.getLongitude() == null) {
            throw new BadRequestException("Coordinates must not be null");
        }
        return payload;
    }

    @Override
    public AttendanceHistoryRange validateFetchAttendanceHistory(final FetchAttendanceHistoryRequest payload) {
        if (payload == null || payload.getAttendanceRange() == null) {
            throw new BadRequestException("Attendance range is required");
        }
        return payload.getAttendanceRange();
    }

    @Override
    public String validateSearchQuery(final SearchMemberRequest payload) {
        if (payload == null || payload.getQuery() == null || payload.getQuery().isBlank()) {
            throw new BadRequestException("Search query is required");
        }
        return payload.getQuery().trim();
    }

    @Override
    public Long validateTargetMemberId(final Long memberId, final String errorMessage) {
        if (memberId == null) {
            throw new BadRequestException(errorMessage);
        }
        return memberId;
    }

    @Override
    public CustomFriendNameRequest validateCustomFriendName(final CustomFriendNameRequest payload) {
        if (payload == null || payload.getFriendMemberId() == null) {
            throw new BadRequestException("Friend member id is required");
        }
        if (payload.getCustomName() == null || payload.getCustomName().isBlank()) {
            throw new BadRequestException("Custom name is required");
        }
        if (payload.getCustomName().trim().length() > 100) {
            throw new BadRequestException("Custom name must not exceed 100 characters");
        }
        return payload;
    }

    @Override
    public RequestMembershipRequest validateRequestMembership(final RequestMembershipRequest payload) {
        if (payload == null || payload.getPlanId() == null) {
            throw new BadRequestException("Membership plan id is required");
        }
        return payload;
    }
}
