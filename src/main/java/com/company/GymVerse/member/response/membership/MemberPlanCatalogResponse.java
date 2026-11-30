package com.company.GymVerse.member.response.membership;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Plan catalog payload returned by {@code FETCH_PLANS} for tenant members.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MemberPlanCatalogResponse {

    private int totalPlans;
    private List<MemberPlanItemResponse> plans;
}
