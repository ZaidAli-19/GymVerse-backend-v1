package com.company.GymVerse.member.helper;

import java.time.LocalDate;

/**
 * Decoupled hook notified when a member completes attendance check-in or check-out
 * so member-exclusive friend streak tracking stays outside {@code com.company.GymVerse.attendance}.
 */
public interface FriendStreakHook {

    void onMemberCheckIn(Long memberId, LocalDate date);

    void onMemberCheckOut(Long memberId, LocalDate date);
}
