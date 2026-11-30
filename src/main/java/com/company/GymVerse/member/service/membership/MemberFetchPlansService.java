package com.company.GymVerse.member.service.membership;

import com.company.GymVerse.member.factory.MemberOperation;
import com.company.GymVerse.member.mapper.MemberMapper;
import com.company.GymVerse.member.request.MemberRequest;
import com.company.GymVerse.member.request.enums.MemberRequestType;
import com.company.GymVerse.member.request.membership.FetchMemberPlansRequest;
import com.company.GymVerse.member.response.MemberResponse;
import com.company.GymVerse.member.validations.MemberValidations;
import com.company.GymVerse.models.tenant.GymFacility;
import com.company.GymVerse.models.tenant.MembershipPlan;
import com.company.GymVerse.repositories.tenant.MembershipPlanRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

/**
 * Orchestrates {@code FETCH_PLANS} for members, returning active non-trial gym plans
 * with optional tier, offer, and search filtering.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MemberFetchPlansService implements MemberOperation {

    private final MembershipPlanRepository membershipPlanRepository;
    private final MemberValidations validations;
    private final MemberMapper mapper;

    @Override
    public MemberRequestType getRequestType() {
        return MemberRequestType.FETCH_PLANS;
    }

    @Override
    @Transactional(readOnly = true, transactionManager = "tenantTransactionManager")
    public MemberResponse execute(final MemberRequest request) {
        log.info("Processing FETCH_PLANS operation for member catalog");

        validations.validateMemberContext();
        validations.validateRequest(request);

        FetchMemberPlansRequest filter = request.getFetchPlansRequest();
        List<MembershipPlan> catalogPlans = membershipPlanRepository.findActiveNonTrialCatalogPlans().stream()
                .filter(plan -> plan.isActive() && !plan.isTrial())
                .filter(plan -> matchesTier(plan, filter))
                .filter(plan -> matchesOffer(plan, filter))
                .filter(plan -> matchesSearch(plan, filter))
                .toList();

        return mapper.toPlanCatalogResponse("Plan catalog fetched successfully", catalogPlans);
    }

    private boolean matchesTier(final MembershipPlan plan, final FetchMemberPlansRequest filter) {
        if (filter == null || filter.getTier() == null || filter.getTier().isBlank()
                || "ALL".equalsIgnoreCase(filter.getTier().trim())) {
            return true;
        }
        return plan.getPlanTier() != null
                && filter.getTier().trim().equalsIgnoreCase(plan.getPlanTier().getName());
    }

    private boolean matchesOffer(final MembershipPlan plan, final FetchMemberPlansRequest filter) {
        if (filter == null || filter.getHasOffer() == null) {
            return true;
        }
        boolean planHasOffer = plan.getDiscountType() != null
                && plan.getDiscountValue() != null
                && plan.getDiscountValue().compareTo(BigDecimal.ZERO) > 0;
        return filter.getHasOffer() == planHasOffer;
    }

    private boolean matchesSearch(final MembershipPlan plan, final FetchMemberPlansRequest filter) {
        if (filter == null || filter.getSearch() == null || filter.getSearch().isBlank()) {
            return true;
        }
        String needle = filter.getSearch().trim().toLowerCase();
        if (plan.getName() != null && plan.getName().toLowerCase().contains(needle)) {
            return true;
        }
        if (plan.getDescription() != null && plan.getDescription().toLowerCase().contains(needle)) {
            return true;
        }
        return plan.getFacilities() != null && plan.getFacilities().stream()
                .map(GymFacility::getName)
                .anyMatch(name -> name != null && name.toLowerCase().contains(needle));
    }
}
