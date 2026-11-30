package com.company.GymVerse.repositories.tenant.projection.finance;

import com.company.GymVerse.models.tenant.enums.ExpenseCategory;

import java.math.BigDecimal;

/**
 * Projection for grouped expense amounts by {@link ExpenseCategory}.
 */
public interface ExpenseCategoryAmountProjection {

    ExpenseCategory getCategory();

    BigDecimal getTotalAmount();
}
