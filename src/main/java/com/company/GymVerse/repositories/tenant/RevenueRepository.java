package com.company.GymVerse.repositories.tenant;

import com.company.GymVerse.models.tenant.Revenue;
import com.company.GymVerse.repositories.tenant.projection.finance.PaymentModeAmountProjection;
import com.company.GymVerse.repositories.tenant.projection.finance.RevenueTypeAmountProjection;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/**
 * Spring Data JPA repository for Revenue entities.
 */
@Repository
public interface RevenueRepository extends JpaRepository<Revenue, Long> {

    List<Revenue> findByReceivedAtBetween(Instant start, Instant end);

    @Query("""
            SELECT COALESCE(SUM(r.amount), 0)
            FROM Revenue r
            JOIN r.memberMembership mm
            WHERE mm.member.id = :memberId
            """)
    BigDecimal sumTotalPaidByMemberId(@Param("memberId") Long memberId);

    @Query("""
            SELECT r.paymentMode AS paymentMode, COALESCE(SUM(r.amount), 0) AS totalAmount
            FROM Revenue r
            WHERE r.receivedAt BETWEEN :start AND :end
            GROUP BY r.paymentMode
            """)
    List<PaymentModeAmountProjection> sumAmountGroupedByPaymentModeBetween(@Param("start") Instant start, @Param("end") Instant end);

    @Query("""
            SELECT r.revenueType AS revenueType, COALESCE(SUM(r.amount), 0) AS totalAmount
            FROM Revenue r
            WHERE r.receivedAt BETWEEN :start AND :end
            GROUP BY r.revenueType
            """)
    List<RevenueTypeAmountProjection> sumAmountGroupedByRevenueTypeBetween(@Param("start") Instant start, @Param("end") Instant end);

    @Query("""
            SELECT r.revenueType AS revenueType, COALESCE(SUM(r.amount), 0) AS totalAmount
            FROM Revenue r
            GROUP BY r.revenueType
            """)
    List<RevenueTypeAmountProjection> sumAmountGroupedByRevenueType();
}
