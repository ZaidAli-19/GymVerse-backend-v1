package com.company.GymVerse.repositories.tenant.projection.membership;

import com.company.GymVerse.models.tenant.enums.PlanTheme;

/**
 * Projection for active member counts grouped by membership plan tier.
 */
public interface TierActiveMemberCountProjection {

    String getTierName();

    PlanTheme getThemeKey();

    Long getActiveCount();
}
