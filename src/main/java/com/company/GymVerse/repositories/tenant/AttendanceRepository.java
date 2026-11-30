package com.company.GymVerse.repositories.tenant;

import com.company.GymVerse.models.tenant.Attendance;
import com.company.GymVerse.models.tenant.enums.AttendanceStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Spring Data JPA repository for Attendance entities.
 */
@Repository
public interface AttendanceRepository extends JpaRepository<Attendance, Long> {

    Optional<Attendance> findByMemberIdAndDate(Long memberId, LocalDate date);

    List<Attendance> findByDate(LocalDate date);

    Optional<Attendance> findTopByMemberIdAndStatusOrderByCheckInTimeDesc(Long memberId, AttendanceStatus status);

    List<Attendance> findByMemberIdAndDateBetweenOrderByDateAsc(Long memberId, LocalDate startDate, LocalDate endDate);

    List<Attendance> findByMemberIdOrderByDateDescCheckInTimeDesc(Long memberId);

    boolean existsByMemberIdAndDate(Long memberId, LocalDate date);

    boolean existsByMemberIdAndDateAndCheckOutTimeIsNotNull(Long memberId, LocalDate date);

    long countByMemberId(Long memberId);

    @Query("""
            SELECT a FROM Attendance a
            JOIN FETCH a.member m
            JOIN FETCH m.user u
            WHERE a.status = :status
            ORDER BY a.checkInTime DESC
            """)
    List<Attendance> findByStatusWithMemberAndUserOrderByCheckInTimeDesc(@Param("status") AttendanceStatus status);

    @Query("""
            SELECT DISTINCT a.member.id FROM Attendance a
            WHERE a.member.id IN :memberIds
              AND (a.date = :today OR a.status = :presentStatus)
            """)
    Set<Long> findCheckedInTodayOrLiveMemberIds(
            @Param("memberIds") Collection<Long> memberIds,
            @Param("today") LocalDate today,
            @Param("presentStatus") AttendanceStatus presentStatus
    );
}
