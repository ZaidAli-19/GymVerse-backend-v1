package com.company.GymVerse.member.response.membership;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Current trial or paid membership summary returned by {@code FETCH_CURRENT_MEMBERSHIP}.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CurrentMembershipResponse {

    private String type;
    private String title;
    private Long daysLeft;
    private Long totalDays;
    private Boolean expired;
}
