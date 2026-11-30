package com.company.GymVerse.member.service.membership;

import com.company.GymVerse.attendance.validations.AttendanceGeofenceValidations;
import com.company.GymVerse.member.factory.MemberOperation;
import com.company.GymVerse.member.helper.MemberContextHelper;
import com.company.GymVerse.member.mapper.MemberMapper;
import com.company.GymVerse.member.request.MemberRequest;
import com.company.GymVerse.member.request.enums.MemberRequestType;
import com.company.GymVerse.member.response.MemberResponse;
import com.company.GymVerse.member.response.membership.CurrentMembershipResponse;
import com.company.GymVerse.member.validations.MemberValidations;
import com.company.GymVerse.models.tenant.Member;
import com.company.GymVerse.models.tenant.MemberMembership;
import com.company.GymVerse.repositories.tenant.MemberMembershipRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * Orchestrates {@code FETCH_CURRENT_MEMBERSHIP}, resolving the member's DB plan or a "No active plan" summary.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FetchCurrentMembershipService implements MemberOperation {

    private final MemberMembershipRepository memberMembershipRepository;
    private final AttendanceGeofenceValidations geofenceValidations;
    private final MemberContextHelper memberContextHelper;
    private final MemberValidations validations;
    private final MemberMapper mapper;

    @Override
    public MemberRequestType getRequestType() {
        return MemberRequestType.FETCH_CURRENT_MEMBERSHIP;
    }

    @Override
    @Transactional(readOnly = true, transactionManager = "tenantTransactionManager")
    public MemberResponse execute(final MemberRequest request) {
        log.info("Processing FETCH_CURRENT_MEMBERSHIP operation");

        validations.validateMemberContext();
        validations.validateRequest(request);

        Member member = memberContextHelper.resolveCurrentMember();
        LocalDate today = LocalDate.now(geofenceValidations.resolveGymZoneId());

        List<MemberMembership> memberships = memberMembershipRepository.findAllWithPlanByMemberIdIn(List.of(member.getId()));
        if (memberships.isEmpty()) {
            CurrentMembershipResponse noPlan = CurrentMembershipResponse.builder()
                    .type("NONE")
                    .title("No active plan")
                    .daysLeft(0L)
                    .totalDays(0L)
                    .expired(true)
                    .build();
            return mapper.toCurrentMembershipResponse("No active plan", noPlan);
        }

        MemberMembership selected = memberships.stream()
                .filter(mm -> mm.isActive()
                        && mm.getStartDate() != null
                        && mm.getEndDate() != null
                        && !mm.getStartDate().isAfter(today)
                        && !mm.getEndDate().isBefore(today))
                .findFirst()
                .orElse(memberships.get(0));

        boolean isTrial = selected.isTrial() || (selected.getPlan() != null && selected.getPlan().isTrial());
        long rawDaysLeft = selected.getEndDate() != null
                ? ChronoUnit.DAYS.between(today, selected.getEndDate())
                : 0L;
        long totalDays = selected.getPlan() != null && selected.getPlan().getDurationDays() != null
                ? (long) selected.getPlan().getDurationDays()
                : (selected.getStartDate() != null && selected.getEndDate() != null
                        ? ChronoUnit.DAYS.between(selected.getStartDate(), selected.getEndDate())
                        : 0L);
        boolean expired = !selected.isActive() || selected.getEndDate() == null || rawDaysLeft <= 0;

        CurrentMembershipResponse summary = CurrentMembershipResponse.builder()
                .type(isTrial ? "TRIAL" : "PAID")
                .title(selected.getPlan() != null ? selected.getPlan().getName() : "No active plan")
                .daysLeft(Math.max(rawDaysLeft, 0L))
                .totalDays(Math.max(totalDays, 0L))
                .expired(expired)
                .build();

        return mapper.toCurrentMembershipResponse("Current membership fetched successfully", summary);
    }
}
