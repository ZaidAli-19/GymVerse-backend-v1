package com.company.GymVerse.repositories.tenant;

import com.company.GymVerse.models.tenant.Expense;
import com.company.GymVerse.repositories.tenant.projection.finance.ExpenseCategoryAmountProjection;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

/**
 * Spring Data JPA repository for Expense entities.
 */
@Repository
public interface ExpenseRepository extends JpaRepository<Expense, Long>, JpaSpecificationExecutor<Expense> {

    List<Expense> findByExpenseDateBetween(LocalDate start, LocalDate end);

    @Query("""
            SELECT e.category AS category, COALESCE(SUM(e.amount), 0) AS totalAmount
            FROM Expense e
            WHERE e.expenseDate BETWEEN :start AND :end
            GROUP BY e.category
            """)
    List<ExpenseCategoryAmountProjection> sumAmountGroupedByCategoryBetween(@Param("start") LocalDate start, @Param("end") LocalDate end);
}
