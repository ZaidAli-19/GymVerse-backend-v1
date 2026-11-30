package com.company.GymVerse.member.helper;

import com.company.GymVerse.models.tenant.CustomFriend;
import com.company.GymVerse.models.tenant.FriendStreak;
import com.company.GymVerse.repositories.tenant.AttendanceRepository;
import com.company.GymVerse.repositories.tenant.CustomFriendRepository;
import com.company.GymVerse.repositories.tenant.FriendStreakRepository;
import com.company.GymVerse.repositories.tenant.MemberRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

/**
 * Member-exclusive friend streak engine implementing {@link FriendStreakHook}.
 * Updates shared workout streaks and joint check-in/check-out counters when friends train on the same day.
 */
@Service
@Primary
@RequiredArgsConstructor
public class FriendStreakService implements FriendStreakHook {

    private final CustomFriendRepository customFriendRepository;
    private final AttendanceRepository attendanceRepository;
    private final FriendStreakRepository friendStreakRepository;
    private final MemberRepository memberRepository;

    @Override
    @Transactional(transactionManager = "tenantTransactionManager")
    public void onMemberCheckIn(final Long checkedInMemberId, final LocalDate date) {
        if (checkedInMemberId == null || date == null) {
            return;
        }
        List<CustomFriend> friends = customFriendRepository.findByUserMemberId(checkedInMemberId);
        for (CustomFriend friendship : friends) {
            Long friendId = friendship.getFriendMember().getId();
            if (attendanceRepository.existsByMemberIdAndDate(friendId, date)) {
                updatePairStreak(checkedInMemberId, friendId, date);
            }
        }
    }

    @Override
    @Transactional(transactionManager = "tenantTransactionManager")
    public void onMemberCheckOut(final Long checkedOutMemberId, final LocalDate date) {
        if (checkedOutMemberId == null || date == null) {
            return;
        }
        List<CustomFriend> friends = customFriendRepository.findByUserMemberId(checkedOutMemberId);
        for (CustomFriend friendship : friends) {
            Long friendId = friendship.getFriendMember().getId();
            if (attendanceRepository.existsByMemberIdAndDateAndCheckOutTimeIsNotNull(friendId, date)) {
                updatePairCheckout(checkedOutMemberId, friendId, date);
            }
        }
    }

    public int getStreakBetween(final Long memberIdA, final Long memberIdB) {
        return getStats(memberIdA, memberIdB).currentStreak();
    }

    @Transactional(readOnly = true, transactionManager = "tenantTransactionManager")
    public FriendStreakStats getStats(final Long memberIdA, final Long memberIdB) {
        Long member1Id = Math.min(memberIdA, memberIdB);
        Long member2Id = Math.max(memberIdA, memberIdB);

        return friendStreakRepository.findByMember1IdAndMember2Id(member1Id, member2Id)
                .map(s -> new FriendStreakStats(
                        s.getCurrentStreak() != null ? s.getCurrentStreak() : 0,
                        s.getLongestStreak() != null ? s.getLongestStreak() : 0,
                        s.getTogetherCheckIns() != null ? s.getTogetherCheckIns() : 0,
                        s.getTogetherCheckOuts() != null ? s.getTogetherCheckOuts() : 0,
                        s.getLastStreakDate()
                ))
                .orElse(FriendStreakStats.empty());
    }

    private void updatePairStreak(final Long memberIdA, final Long memberIdB, final LocalDate date) {
        FriendStreak streak = getOrCreate(memberIdA, memberIdB);
        LocalDate lastDate = streak.getLastStreakDate();
        if (lastDate != null && lastDate.isEqual(date)) {
            return;
        }

        int current = streak.getCurrentStreak() != null ? streak.getCurrentStreak() : 0;
        if (lastDate != null && lastDate.isEqual(date.minusDays(1))) {
            current += 1;
        } else {
            current = 1;
        }

        int longest = streak.getLongestStreak() != null ? streak.getLongestStreak() : 0;
        int togetherCheckIns = streak.getTogetherCheckIns() != null ? streak.getTogetherCheckIns() : 0;

        streak.setCurrentStreak(current);
        streak.setLastStreakDate(date);
        streak.setTogetherCheckIns(togetherCheckIns + 1);
        streak.setLongestStreak(Math.max(longest, current));

        friendStreakRepository.save(streak);
    }

    private void updatePairCheckout(final Long memberIdA, final Long memberIdB, final LocalDate date) {
        FriendStreak streak = getOrCreate(memberIdA, memberIdB);
        LocalDate lastCheckoutDate = streak.getLastCheckoutTogetherDate();
        if (lastCheckoutDate != null && lastCheckoutDate.isEqual(date)) {
            return;
        }

        int togetherCheckOuts = streak.getTogetherCheckOuts() != null ? streak.getTogetherCheckOuts() : 0;
        streak.setTogetherCheckOuts(togetherCheckOuts + 1);
        streak.setLastCheckoutTogetherDate(date);

        friendStreakRepository.save(streak);
    }

    private FriendStreak getOrCreate(final Long memberIdA, final Long memberIdB) {
        Long member1Id = Math.min(memberIdA, memberIdB);
        Long member2Id = Math.max(memberIdA, memberIdB);

        return friendStreakRepository.findByMember1IdAndMember2Id(member1Id, member2Id)
                .orElseGet(() -> FriendStreak.builder()
                        .member1(memberRepository.getReferenceById(member1Id))
                        .member2(memberRepository.getReferenceById(member2Id))
                        .currentStreak(0)
                        .longestStreak(0)
                        .togetherCheckIns(0)
                        .togetherCheckOuts(0)
                        .build());
    }
}
