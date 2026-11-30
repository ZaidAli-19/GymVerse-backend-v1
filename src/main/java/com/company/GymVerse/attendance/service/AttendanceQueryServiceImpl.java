package com.company.GymVerse.attendance.service;

import com.company.GymVerse.attendance.dto.LiveAttendanceSummary;
import com.company.GymVerse.attendance.dto.LiveRosterEntry;
import com.company.GymVerse.attendance.dto.MemberAttendanceSnapshot;
import com.company.GymVerse.attendance.dto.TrainerAttendanceSummary;
import com.company.GymVerse.attendance.validations.AttendanceGeofenceValidations;
import com.company.GymVerse.models.tenant.Attendance;
import com.company.GymVerse.models.tenant.Member;
import com.company.GymVerse.models.tenant.MemberMembership;
import com.company.GymVerse.models.tenant.MembershipPlan;
import com.company.GymVerse.models.tenant.PlanTier;
import com.company.GymVerse.models.tenant.TenantUser;
import com.company.GymVerse.models.tenant.enums.AttendanceStatus;
import com.company.GymVerse.multitanancy.TenantContext;
import com.company.GymVerse.repositories.tenant.AttendanceRepository;
import com.company.GymVerse.repositories.tenant.MemberMembershipRepository;
import com.company.GymVerse.repositories.tenant.MemberRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Primary;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Redis-accelerated, MySQL-backed implementation of {@link AttendanceQueryPort}.
 * Decoupled from {@code member} and {@code tenantAdmin} so all tenant roles share live occupancy queries.
 */
@Service
@Primary
@RequiredArgsConstructor
public class AttendanceQueryServiceImpl implements AttendanceQueryPort {

    private static final String STATUS_ACTIVE = "ACTIVE";
    private static final String STATUS_EXPIRED = "EXPIRED";
    private static final String STATUS_TRIAL = "TRIAL";

    private final AttendanceRepository attendanceRepository;
    private final MemberRepository memberRepository;
    private final MemberMembershipRepository memberMembershipRepository;
    private final AttendanceGeofenceValidations geofenceValidations;
    private final LiveAttendanceCacheService liveAttendanceCacheService;

    private record LiveSessionSnapshot(
            Long memberId,
            Member member,
            Instant checkInTime,
            String gymId,
            String fullName,
            String email,
            String phoneNumber
    ) {
    }

    @Override
    @Transactional(readOnly = true, transactionManager = "tenantTransactionManager")
    public LiveAttendanceSummary getLiveAttendanceSummary(final LocalDate expiringSoonCutoff) {
        List<LiveSessionSnapshot> snapshots = loadLiveSnapshots();
        if (snapshots.isEmpty()) {
            return LiveAttendanceSummary.builder()
                    .liveMembersCount(0L)
                    .liveExpiringSoonCount(0L)
                    .liveExpiredCount(0L)
                    .liveTrialCount(0L)
                    .avgTimeSpentMinutes(0.0)
                    .build();
        }

        Set<Long> memberIds = snapshots.stream().map(LiveSessionSnapshot::memberId).collect(Collectors.toSet());
        Map<Long, MemberMembership> primaryMembershipByMemberId = resolvePrimaryMemberships(memberIds);
        ZoneId zoneId = geofenceValidations.resolveGymZoneId();
        LocalDate today = LocalDate.now(zoneId);
        Instant now = Instant.now();

        long liveExpiringSoonCount = 0L;
        long liveExpiredCount = 0L;
        long liveTrialCount = 0L;
        long totalMinutes = 0L;

        for (LiveSessionSnapshot session : snapshots) {
            MemberMembership primary = primaryMembershipByMemberId.get(session.memberId());
            String status = resolveMembershipStatus(session.member(), primary, today);

            if (STATUS_TRIAL.equals(status)) {
                liveTrialCount++;
            } else if (STATUS_EXPIRED.equals(status)) {
                liveExpiredCount++;
            } else if (STATUS_ACTIVE.equals(status)
                    && primary != null
                    && primary.getEndDate() != null
                    && expiringSoonCutoff != null
                    && !primary.getEndDate().isAfter(expiringSoonCutoff)) {
                liveExpiringSoonCount++;
            }

            totalMinutes += elapsedMinutes(session.checkInTime(), now);
        }

        long liveCount = snapshots.size();
        double avgMinutes = Math.round((totalMinutes / (double) liveCount) * 100.0) / 100.0;

        return LiveAttendanceSummary.builder()
                .liveMembersCount(liveCount)
                .liveExpiringSoonCount(liveExpiringSoonCount)
                .liveExpiredCount(liveExpiredCount)
                .liveTrialCount(liveTrialCount)
                .avgTimeSpentMinutes(avgMinutes)
                .build();
    }

    @Override
    @Transactional(readOnly = true, transactionManager = "tenantTransactionManager")
    public MemberAttendanceSnapshot getMemberAttendanceSnapshot(final Long memberId) {
        if (memberId == null) {
            return MemberAttendanceSnapshot.builder()
                    .totalVisitCount(0L)
                    .currentStreak(0)
                    .checkedInToday(false)
                    .build();
        }

        List<Attendance> history = attendanceRepository.findByMemberIdOrderByDateDescCheckInTimeDesc(memberId);
        long totalVisitCount = history.size();

        Set<LocalDate> attendedDates = new HashSet<>();
        Attendance activeSession = null;
        for (Attendance row : history) {
            if (row.getDate() != null) {
                attendedDates.add(row.getDate());
            }
            if (activeSession == null && row.getStatus() == AttendanceStatus.PRESENT) {
                activeSession = row;
            }
        }

        LocalDate today = LocalDate.now(geofenceValidations.resolveGymZoneId());
        int currentStreak = computeConsecutiveStreak(attendedDates, today);

        Instant checkInTime = activeSession != null ? activeSession.getCheckInTime() : null;
        Long elapsedMinutes = checkInTime != null ? elapsedMinutes(checkInTime, Instant.now()) : null;

        return MemberAttendanceSnapshot.builder()
                .totalVisitCount(totalVisitCount)
                .currentStreak(currentStreak)
                .checkedInToday(activeSession != null)
                .checkInTime(checkInTime)
                .elapsedMinutes(elapsedMinutes)
                .build();
    }

    @Override
    public TrainerAttendanceSummary getTrainerAttendanceSummary() {
        // TODO [TRAINER-MODULE]: Populate once trainer_attendance tracking is implemented.
        return TrainerAttendanceSummary.builder()
                .activeLiveTrainersCount(0L)
                .avgAttendanceRate(0.0)
                .build();
    }

    @Override
    @Transactional(readOnly = true, transactionManager = "tenantTransactionManager")
    public List<Long> getLiveMemberIds() {
        String tenantDb = TenantContext.getCurrentTenant();
        Optional<List<LiveRosterEntry>> cached = liveAttendanceCacheService != null
                ? liveAttendanceCacheService.getLiveEntriesIfPresent(tenantDb)
                : Optional.empty();
        if (cached.isPresent()) {
            return cached.get().stream()
                    .map(LiveRosterEntry::getMemberId)
                    .filter(Objects::nonNull)
                    .toList();
        }
        return loadLiveSnapshots().stream()
                .map(LiveSessionSnapshot::memberId)
                .toList();
    }

    @Override
    @Transactional(readOnly = true, transactionManager = "tenantTransactionManager")
    public Set<Long> getCheckedInTodayMemberIds(final Collection<Long> memberIds) {
        if (memberIds == null || memberIds.isEmpty()) {
            return Collections.emptySet();
        }
        LocalDate today = LocalDate.now(geofenceValidations.resolveGymZoneId());
        return attendanceRepository.findCheckedInTodayOrLiveMemberIds(memberIds, today, AttendanceStatus.PRESENT);
    }

    @Override
    @Transactional(readOnly = true, transactionManager = "tenantTransactionManager")
    public Page<LiveRosterEntry> getLiveRoster(
            final String search,
            final String membershipFilter,
            final Pageable pageable
    ) {
        Pageable effectivePageable = pageable != null ? pageable : PageRequest.of(0, 10);
        List<LiveSessionSnapshot> snapshots = loadLiveSnapshots();
        if (snapshots.isEmpty()) {
            return Page.empty(effectivePageable);
        }

        Set<Long> memberIds = snapshots.stream().map(LiveSessionSnapshot::memberId).collect(Collectors.toSet());
        Map<Long, MemberMembership> primaryMembershipByMemberId = resolvePrimaryMemberships(memberIds);
        LocalDate today = LocalDate.now(geofenceValidations.resolveGymZoneId());
        Instant now = Instant.now();

        String normalizedFilter = membershipFilter != null ? membershipFilter.trim().toUpperCase(Locale.ROOT) : "ALL";
        String normalizedSearch = (search != null && !search.isBlank()) ? search.trim().toLowerCase(Locale.ROOT) : null;

        List<LiveRosterEntry> entries = new ArrayList<>();
        for (LiveSessionSnapshot session : snapshots) {
            MemberMembership primary = primaryMembershipByMemberId.get(session.memberId());
            String status = resolveMembershipStatus(session.member(), primary, today);

            if (!"ALL".equals(normalizedFilter) && !normalizedFilter.equals(status)) {
                continue;
            }

            if (normalizedSearch != null && !matchesSearch(
                    normalizedSearch, session.fullName(), session.gymId(), session.email(), session.phoneNumber())) {
                continue;
            }

            MembershipPlan plan = primary != null ? primary.getPlan() : null;
            PlanTier tier = plan != null ? plan.getPlanTier() : null;

            entries.add(LiveRosterEntry.builder()
                    .memberId(session.memberId())
                    .gymId(session.gymId())
                    .fullName(session.fullName())
                    .email(session.email())
                    .phoneNumber(session.phoneNumber())
                    .membershipStatus(status)
                    .tierName(tier != null ? tier.getName() : null)
                    .themeKey(tier != null && tier.getThemeKey() != null ? tier.getThemeKey().name() : null)
                    .checkInTime(session.checkInTime())
                    .elapsedMinutes(elapsedMinutes(session.checkInTime(), now))
                    .build());
        }

        entries.sort(resolveComparator(effectivePageable.getSort()));

        int start = (int) effectivePageable.getOffset();
        if (start >= entries.size()) {
            return new PageImpl<>(Collections.emptyList(), effectivePageable, entries.size());
        }
        int end = Math.min(start + effectivePageable.getPageSize(), entries.size());
        return new PageImpl<>(entries.subList(start, end), effectivePageable, entries.size());
    }

    private List<LiveSessionSnapshot> loadLiveSnapshots() {
        String tenantDb = TenantContext.getCurrentTenant();
        Optional<List<LiveRosterEntry>> cached = liveAttendanceCacheService != null
                ? liveAttendanceCacheService.getLiveEntriesIfPresent(tenantDb)
                : Optional.empty();
        if (cached.isPresent()) {
            List<LiveRosterEntry> cachedEntries = cached.get();
            if (cachedEntries.isEmpty()) {
                return Collections.emptyList();
            }
            Set<Long> ids = cachedEntries.stream()
                    .map(LiveRosterEntry::getMemberId)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toSet());
            Map<Long, Member> membersById = (memberRepository != null && !ids.isEmpty())
                    ? memberRepository.findByIdIn(ids).stream()
                            .collect(Collectors.toMap(Member::getId, m -> m, (a, b) -> a))
                    : Collections.emptyMap();
            return cachedEntries.stream()
                    .filter(entry -> entry.getMemberId() != null)
                    .map(entry -> new LiveSessionSnapshot(
                            entry.getMemberId(),
                            membersById.get(entry.getMemberId()),
                            entry.getCheckInTime(),
                            entry.getGymId(),
                            entry.getFullName(),
                            entry.getEmail(),
                            entry.getPhoneNumber()
                    ))
                    .toList();
        }

        Map<Long, Attendance> liveByMember = loadUniqueLiveSessions();
        if (liveByMember.isEmpty()) {
            return Collections.emptyList();
        }

        List<LiveSessionSnapshot> snapshots = new ArrayList<>(liveByMember.size());
        List<LiveRosterEntry> warmEntries = new ArrayList<>(liveByMember.size());
        for (Attendance session : liveByMember.values()) {
            Member member = session.getMember();
            TenantUser user = member.getUser();
            String fullName = buildFullName(user);
            String email = user != null ? user.getEmail() : null;
            String phone = user != null ? user.getPhoneNumber() : null;
            snapshots.add(new LiveSessionSnapshot(
                    member.getId(), member, session.getCheckInTime(), member.getGymId(), fullName, email, phone));
            warmEntries.add(LiveRosterEntry.builder()
                    .memberId(member.getId())
                    .gymId(member.getGymId())
                    .fullName(fullName)
                    .email(email)
                    .phoneNumber(phone)
                    .checkInTime(session.getCheckInTime())
                    .build());
        }

        if (liveAttendanceCacheService != null && tenantDb != null && !tenantDb.isBlank()) {
            liveAttendanceCacheService.warmUp(tenantDb, warmEntries);
        }
        return snapshots;
    }

    private Map<Long, Attendance> loadUniqueLiveSessions() {
        List<Attendance> activeSessions = attendanceRepository
                .findByStatusWithMemberAndUserOrderByCheckInTimeDesc(AttendanceStatus.PRESENT);
        Map<Long, Attendance> liveByMember = new LinkedHashMap<>();
        for (Attendance session : activeSessions) {
            if (session.getMember() != null && session.getMember().getId() != null) {
                liveByMember.putIfAbsent(session.getMember().getId(), session);
            }
        }
        return liveByMember;
    }

    private Map<Long, MemberMembership> resolvePrimaryMemberships(final Set<Long> memberIds) {
        if (memberIds == null || memberIds.isEmpty()) {
            return Collections.emptyMap();
        }
        List<MemberMembership> memberships = memberMembershipRepository.findAllWithPlanByMemberIdIn(memberIds);
        Map<Long, MemberMembership> primaryByMember = new LinkedHashMap<>();
        for (MemberMembership mm : memberships) {
            Long memberId = mm.getMember() != null ? mm.getMember().getId() : null;
            if (memberId != null) {
                primaryByMember.putIfAbsent(memberId, mm);
            }
        }
        return primaryByMember;
    }

    private String resolveMembershipStatus(
            final Member member,
            final MemberMembership membership,
            final LocalDate today
    ) {
        LocalDate trialEndDate = member != null ? member.getTrialEndDate() : null;
        boolean dateTrialActive = trialEndDate != null && !trialEndDate.isBefore(today);
        boolean flagTrialActive = membership != null
                && membership.isActive()
                && membership.getEndDate() != null
                && !membership.getEndDate().isBefore(today)
                && (membership.isTrial() || (membership.getPlan() != null && membership.getPlan().isTrial()));
        if (dateTrialActive || flagTrialActive) {
            return STATUS_TRIAL;
        }
        boolean hasActive = membership != null
                && membership.isActive()
                && membership.getEndDate() != null
                && !membership.getEndDate().isBefore(today);
        return hasActive ? STATUS_ACTIVE : STATUS_EXPIRED;
    }

    private int computeConsecutiveStreak(final Set<LocalDate> attendedDates, final LocalDate today) {
        if (attendedDates.isEmpty()) {
            return 0;
        }
        LocalDate cursor = attendedDates.contains(today)
                ? today
                : (attendedDates.contains(today.minusDays(1)) ? today.minusDays(1) : null);
        if (cursor == null) {
            return 0;
        }
        int streak = 0;
        while (attendedDates.contains(cursor)) {
            streak++;
            cursor = cursor.minusDays(1);
        }
        return streak;
    }

    private long elapsedMinutes(final Instant checkInTime, final Instant now) {
        if (checkInTime == null || now == null) {
            return 0L;
        }
        return Math.max(0L, Duration.between(checkInTime, now).toMinutes());
    }

    private boolean matchesSearch(
            final String pattern,
            final String fullName,
            final String gymId,
            final String email,
            final String phone
    ) {
        return containsIgnoreCase(fullName, pattern)
                || containsIgnoreCase(gymId, pattern)
                || containsIgnoreCase(email, pattern)
                || containsIgnoreCase(phone, pattern);
    }

    private boolean containsIgnoreCase(final String value, final String lowerPattern) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(lowerPattern);
    }

    private String buildFullName(final TenantUser user) {
        if (user == null) {
            return null;
        }
        String first = user.getFirstName() != null ? user.getFirstName().trim() : "";
        String last = user.getLastName() != null ? user.getLastName().trim() : "";
        String combined = (first + " " + last).trim();
        return combined.isEmpty() ? null : combined;
    }

    private Comparator<LiveRosterEntry> resolveComparator(final Sort sort) {
        if (sort == null || sort.isUnsorted()) {
            return Comparator.comparing(
                    LiveRosterEntry::getCheckInTime,
                    Comparator.nullsLast(Comparator.reverseOrder())
            );
        }
        Sort.Order order = sort.iterator().next();
        Comparator<LiveRosterEntry> comparator = switch (order.getProperty()) {
            case "memberName" -> Comparator.comparing(
                    entry -> entry.getFullName() != null ? entry.getFullName().toLowerCase(Locale.ROOT) : "",
                    String::compareTo
            );
            case "elapsedMinutes" -> Comparator.comparing(
                    entry -> entry.getElapsedMinutes() != null ? entry.getElapsedMinutes() : 0L
            );
            default -> Comparator.comparing(
                    LiveRosterEntry::getCheckInTime,
                    Comparator.nullsLast(Comparator.naturalOrder())
            );
        };
        return order.isDescending() ? comparator.reversed() : comparator;
    }
}
