package com.company.GymVerse.member.response.friendship;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/**
 * Friend summary item returned by {@code GET_MY_FRIENDS} and {@code GET_FRIEND_REQUESTS}.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FriendDto {

    private String name;
    private Long memberId;
    private Long userId;
    private String gymId;
    private boolean inGymNow;
    private int togetherCheckIns;
    private int togetherCheckOuts;
    private int currentStreak;
    private int bestStreak;
    private LocalDate lastTogether;
}
