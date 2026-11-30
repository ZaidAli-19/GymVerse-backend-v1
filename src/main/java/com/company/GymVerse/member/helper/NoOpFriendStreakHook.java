package com.company.GymVerse.member.helper;

import org.springframework.stereotype.Component;

import java.time.LocalDate;

/**
 * Default no-op {@link FriendStreakHook} active until Story 6.5 introduces {@code FriendStreakService}.
 */
@Component
public class NoOpFriendStreakHook implements FriendStreakHook {

    @Override
    public void onMemberCheckIn(final Long memberId, final LocalDate date) {
        // No-op until Story 6.5 FriendStreakService is registered as @Primary
    }

    @Override
    public void onMemberCheckOut(final Long memberId, final LocalDate date) {
        // No-op until Story 6.5 FriendStreakService is registered as @Primary
    }
}
