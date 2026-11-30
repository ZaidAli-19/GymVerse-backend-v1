package com.company.GymVerse.member.helper;

import com.company.GymVerse.models.tenant.CustomFriend;
import com.company.GymVerse.models.tenant.FriendStreak;
import com.company.GymVerse.models.tenant.Member;
import com.company.GymVerse.repositories.tenant.AttendanceRepository;
import com.company.GymVerse.repositories.tenant.CustomFriendRepository;
import com.company.GymVerse.repositories.tenant.FriendStreakRepository;
import com.company.GymVerse.repositories.tenant.MemberRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Story 6.5: FriendStreakService Unit Tests")
class FriendStreakServiceTest {

    private Set<String> attendedDates;
    private Set<String> checkedOutDates;
    private Map<String, FriendStreak> streaksByPair;
    private FriendStreakService streakService;

    @BeforeEach
    void setUp() {
        attendedDates = new HashSet<>();
        checkedOutDates = new HashSet<>();
        streaksByPair = new HashMap<>();

        Member m10 = Member.builder().id(10L).build();
        Member m20 = Member.builder().id(20L).build();
        Map<Long, Member> members = Map.of(10L, m10, 20L, m20);

        List<CustomFriend> m10Friends = List.of(CustomFriend.builder().userMember(m10).friendMember(m20).build());
        List<CustomFriend> m20Friends = List.of(CustomFriend.builder().userMember(m20).friendMember(m10).build());

        CustomFriendRepository cfRepo = (CustomFriendRepository) Proxy.newProxyInstance(
                CustomFriendRepository.class.getClassLoader(),
                new Class<?>[]{CustomFriendRepository.class},
                (p, m, args) -> "findByUserMemberId".equals(m.getName())
                        ? (Long.valueOf(10L).equals(args[0]) ? m10Friends : m20Friends)
                        : null
        );

        AttendanceRepository attRepo = (AttendanceRepository) Proxy.newProxyInstance(
                AttendanceRepository.class.getClassLoader(),
                new Class<?>[]{AttendanceRepository.class},
                (p, m, args) -> switch (m.getName()) {
                    case "existsByMemberIdAndDate" -> attendedDates.contains(args[0] + ":" + args[1]);
                    case "existsByMemberIdAndDateAndCheckOutTimeIsNotNull" ->
                            checkedOutDates.contains(args[0] + ":" + args[1]);
                    default -> throw new UnsupportedOperationException(m.getName());
                }
        );

        FriendStreakRepository fsRepo = (FriendStreakRepository) Proxy.newProxyInstance(
                FriendStreakRepository.class.getClassLoader(),
                new Class<?>[]{FriendStreakRepository.class},
                (p, m, args) -> switch (m.getName()) {
                    case "findByMember1IdAndMember2Id" ->
                            Optional.ofNullable(streaksByPair.get(args[0] + ":" + args[1]));
                    case "save" -> {
                        FriendStreak s = (FriendStreak) args[0];
                        streaksByPair.put(s.getMember1().getId() + ":" + s.getMember2().getId(), s);
                        yield s;
                    }
                    default -> throw new UnsupportedOperationException(m.getName());
                }
        );

        MemberRepository memberRepo = (MemberRepository) Proxy.newProxyInstance(
                MemberRepository.class.getClassLoader(),
                new Class<?>[]{MemberRepository.class},
                (p, m, args) -> "getReferenceById".equals(m.getName()) ? members.get((Long) args[0]) : null
        );

        streakService = new FriendStreakService(cfRepo, attRepo, fsRepo, memberRepo);
    }

    @Test
    @DisplayName("Tracks consecutive check-in streaks, prevents same-day double counting, and increments togetherCheckOuts")
    void consecutiveStreakAndJointCheckout() {
        LocalDate day1 = LocalDate.of(2026, 11, 20);
        LocalDate day2 = day1.plusDays(1);
        LocalDate day4 = day1.plusDays(3);

        // Day 1: Member 10 checks in alone -> no streak yet
        attendedDates.add("10:" + day1);
        streakService.onMemberCheckIn(10L, day1);
        assertThat(streakService.getStreakBetween(10L, 20L)).isZero();

        // Day 1: Member 20 checks in -> streak = 1, togetherCheckIns = 1
        attendedDates.add("20:" + day1);
        streakService.onMemberCheckIn(20L, day1);
        // Same-day duplicate call ignored
        streakService.onMemberCheckIn(10L, day1);

        FriendStreakStats s1 = streakService.getStats(10L, 20L);
        assertThat(s1.currentStreak()).isEqualTo(1);
        assertThat(s1.longestStreak()).isEqualTo(1);
        assertThat(s1.togetherCheckIns()).isEqualTo(1);

        // Day 1: Both check out -> togetherCheckOuts = 1 (guarded from double count)
        checkedOutDates.add("10:" + day1);
        streakService.onMemberCheckOut(10L, day1);
        checkedOutDates.add("20:" + day1);
        streakService.onMemberCheckOut(20L, day1);
        streakService.onMemberCheckOut(10L, day1);
        assertThat(streakService.getStats(10L, 20L).togetherCheckOuts()).isEqualTo(1);

        // Day 2: Consecutive day -> currentStreak = 2, best = 2, togetherCheckIns = 2
        attendedDates.add("10:" + day2);
        attendedDates.add("20:" + day2);
        streakService.onMemberCheckIn(20L, day2);
        FriendStreakStats s2 = streakService.getStats(20L, 10L);
        assertThat(s2.currentStreak()).isEqualTo(2);
        assertThat(s2.longestStreak()).isEqualTo(2);
        assertThat(s2.togetherCheckIns()).isEqualTo(2);

        // Day 4: Gap resets currentStreak to 1 while preserving longestStreak = 2
        attendedDates.add("10:" + day4);
        attendedDates.add("20:" + day4);
        streakService.onMemberCheckIn(10L, day4);
        FriendStreakStats s3 = streakService.getStats(10L, 20L);
        assertThat(s3.currentStreak()).isEqualTo(1);
        assertThat(s3.longestStreak()).isEqualTo(2);
        assertThat(s3.togetherCheckIns()).isEqualTo(3);
    }
}
