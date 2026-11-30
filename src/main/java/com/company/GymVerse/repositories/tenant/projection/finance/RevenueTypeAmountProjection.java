package com.company.GymVerse.repositories.tenant.projection.finance;

import com.company.GymVerse.models.tenant.enums.RevenueType;

import java.math.BigDecimal;

/**
 * Projection for grouped revenue amounts by {@link RevenueType}.
 */
public interface RevenueTypeAmountProjection {

    RevenueType getRevenueType();

    BigDecimal getTotalAmount();
}
