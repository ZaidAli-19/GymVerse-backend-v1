package com.company.GymVerse.repositories.tenant;

import com.company.GymVerse.models.tenant.Member;
import com.company.GymVerse.repositories.tenant.projection.trainer.TrainerAssignedCountProjection;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * Spring Data JPA repository for Member entities.
 */
@Repository
public interface MemberRepository extends JpaRepository<Member, Long>, JpaSpecificationExecutor<Member> {

    Optional<Member> findByUserId(Long userId);

    List<Member> findByTrainerId(Long trainerId);

    Optional<Member> findByGymId(String gymId);

    boolean existsByGymId(String gymId);

    List<Member> findTop10ByUserFirstNameContainingIgnoreCaseOrUserLastNameContainingIgnoreCase(
            String firstName,
            String lastName
    );

    List<Member> findByIdIn(Collection<Long> ids);

    @Query("""
            SELECT m.trainer.id AS trainerUserId, COUNT(m) AS assignedCount
            FROM Member m
            WHERE m.trainer.id IN :trainerUserIds
            GROUP BY m.trainer.id
            """)
    List<TrainerAssignedCountProjection> countAssignedMembersByTrainerUserIds(@Param("trainerUserIds") Collection<Long> trainerUserIds);
}
