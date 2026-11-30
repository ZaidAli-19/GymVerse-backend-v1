package com.company.GymVerse.member.helper;

import java.time.LocalDate;

/**
 * Value object summarizing shared workout streak and joint session metrics for a friend pair.
 */
public record FriendStreakStats(
        int currentStreak,
        int longestStreak,
        int togetherCheckIns,
        int togetherCheckOuts,
        LocalDate lastTogetherDate
) {
    public static FriendStreakStats empty() {
        return new FriendStreakStats(0, 0, 0, 0, null);
    }
}
