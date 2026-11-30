package com.company.GymVerse.repositories.tenant;

import com.company.GymVerse.models.tenant.MembershipPlan;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Spring Data JPA repository for MembershipPlan entities.
 */
@Repository
public interface MembershipPlanRepository extends JpaRepository<MembershipPlan, Long>, JpaSpecificationExecutor<MembershipPlan> {

    List<MembershipPlan> findByActiveTrue();

    @Query("""
            SELECT DISTINCT mp FROM MembershipPlan mp
            LEFT JOIN FETCH mp.planTier
            LEFT JOIN FETCH mp.facilities
            WHERE mp.active = true AND mp.trial = false
            ORDER BY mp.finalPrice ASC, mp.durationDays ASC, mp.id ASC
            """)
    List<MembershipPlan> findActiveNonTrialCatalogPlans();

    boolean existsByNameIgnoreCase(String name);

    boolean existsByTrialTrueAndActiveTrue();

    boolean existsByTrialTrueAndActiveTrueAndIdNot(Long id);

    long countByActiveTrue();
}
