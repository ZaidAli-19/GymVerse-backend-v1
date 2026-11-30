package com.company.GymVerse.member.service.membership;

import com.company.GymVerse.attendance.validations.AttendanceGeofenceValidations;
import com.company.GymVerse.exceptions.common.ResourceNotFoundException;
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
import com.company.GymVerse.models.tenant.enums.MemberType;
import com.company.GymVerse.repositories.tenant.MemberMembershipRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * Orchestrates {@code FETCH_CURRENT_MEMBERSHIP}, resolving active or expired trial/paid membership status.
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

        if (member.getType() == MemberType.TRIAL && member.getTrialEndDate() != null) {
            long rawDaysLeft = ChronoUnit.DAYS.between(today, member.getTrialEndDate());
            long totalDays = member.getJoinDate() != null
                    ? ChronoUnit.DAYS.between(member.getJoinDate(), member.getTrialEndDate())
                    : 0L;

            CurrentMembershipResponse summary = CurrentMembershipResponse.builder()
                    .type("TRIAL")
                    .title("Trial Access")
                    .daysLeft(Math.max(rawDaysLeft, 0L))
                    .totalDays(Math.max(totalDays, 0L))
                    .expired(rawDaysLeft <= 0)
                    .build();

            return mapper.toCurrentMembershipResponse("Current membership fetched successfully", summary);
        }

        List<MemberMembership> memberships = memberMembershipRepository.findAllWithPlanByMemberIdIn(List.of(member.getId()));
        if (memberships.isEmpty()) {
            throw new ResourceNotFoundException("No active membership found");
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
        long totalDays = selected.getPlan() != null ? (long) selected.getPlan().getDurationDays() : 0L;

        CurrentMembershipResponse summary = CurrentMembershipResponse.builder()
                .type(isTrial ? "TRIAL" : "PAID")
                .title(selected.getPlan() != null ? selected.getPlan().getName() : null)
                .daysLeft(Math.max(rawDaysLeft, 0L))
                .totalDays(Math.max(totalDays, 0L))
                .expired(!selected.isActive() || rawDaysLeft <= 0)
                .build();

        return mapper.toCurrentMembershipResponse("Current membership fetched successfully", summary);
    }
}
