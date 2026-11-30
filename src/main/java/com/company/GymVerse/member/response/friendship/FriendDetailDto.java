package com.company.GymVerse.member.response.friendship;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/**
 * Detailed friend gym-together stats returned by {@code GET_FRIEND_DETAIL}.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FriendDetailDto {

    private String name;
    private String customName;
    private Long memberId;
    private Long userId;
    private String gymId;
    private boolean inGymNow;
    private int togetherCheckIns;
    private int togetherCheckOuts;
    private int currentStreak;
    private int bestStreak;
    private double avgPerWeek;
    private LocalDate friendsSince;
    private LocalDate lastTogether;
}
