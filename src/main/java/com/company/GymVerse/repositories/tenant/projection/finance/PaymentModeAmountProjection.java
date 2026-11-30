package com.company.GymVerse.repositories.tenant.projection.finance;

import com.company.GymVerse.models.tenant.enums.PaymentMode;

import java.math.BigDecimal;

/**
 * Projection for grouped revenue amounts by {@link PaymentMode}.
 */
public interface PaymentModeAmountProjection {

    PaymentMode getPaymentMode();

    BigDecimal getTotalAmount();
}
