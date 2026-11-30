package com.company.GymVerse.member.service.membership;

import com.company.GymVerse.exceptions.common.BadRequestException;
import com.company.GymVerse.exceptions.common.ConflictException;
import com.company.GymVerse.exceptions.common.ResourceNotFoundException;
import com.company.GymVerse.member.factory.MemberOperation;
import com.company.GymVerse.member.helper.MemberContextHelper;
import com.company.GymVerse.member.mapper.MemberMapper;
import com.company.GymVerse.member.request.MemberRequest;
import com.company.GymVerse.member.request.enums.MemberRequestType;
import com.company.GymVerse.member.request.membership.RequestMembershipRequest;
import com.company.GymVerse.member.response.MemberResponse;
import com.company.GymVerse.member.validations.MemberValidations;
import com.company.GymVerse.models.tenant.Member;
import com.company.GymVerse.models.tenant.MembershipPlan;
import com.company.GymVerse.models.tenant.MembershipRequest;
import com.company.GymVerse.models.tenant.enums.MembershipRequestStatus;
import com.company.GymVerse.repositories.tenant.MembershipPlanRepository;
import com.company.GymVerse.repositories.tenant.MembershipRequestRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

/**
 * Orchestrates {@code REQUEST_MEMBERSHIP}, allowing members to submit a pending plan or renewal request.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RequestMembershipService implements MemberOperation {

    private final MembershipPlanRepository membershipPlanRepository;
    private final MembershipRequestRepository membershipRequestRepository;
    private final MemberContextHelper memberContextHelper;
    private final MemberValidations validations;
    private final MemberMapper mapper;

    @Override
    public MemberRequestType getRequestType() {
        return MemberRequestType.REQUEST_MEMBERSHIP;
    }

    @Override
    @Transactional(transactionManager = "tenantTransactionManager")
    public MemberResponse execute(final MemberRequest request) {
        log.info("Processing REQUEST_MEMBERSHIP operation");

        validations.validateMemberContext();
        validations.validateRequest(request);
        RequestMembershipRequest payload = validations.validateRequestMembership(request.getRequestMembershipRequest());

        Member member = memberContextHelper.resolveCurrentMember();
        MembershipPlan plan = membershipPlanRepository.findById(payload.getPlanId())
                .orElseThrow(() -> new ResourceNotFoundException("Membership plan not found"));

        if (!plan.isActive()) {
            throw new BadRequestException("Selected membership plan is not active");
        }
        if (plan.isTrial()) {
            throw new BadRequestException("Trial membership plans cannot be requested directly");
        }

        membershipRequestRepository
                .findByUserIdAndPlanIdAndStatus(
                        member.getUser().getId(),
                        plan.getId(),
                        MembershipRequestStatus.PENDING
                )
                .ifPresent(existing -> {
                    throw new ConflictException("You already have a pending request for this plan");
                });

        MembershipRequest membershipRequest = MembershipRequest.builder()
                .user(member.getUser())
                .plan(plan)
                .status(MembershipRequestStatus.PENDING)
                .requestDate(Instant.now())
                .memberNotes(payload.getNote())
                .build();

        membershipRequestRepository.save(membershipRequest);

        return mapper.toMessageResponse("Membership request submitted successfully");
    }
}
