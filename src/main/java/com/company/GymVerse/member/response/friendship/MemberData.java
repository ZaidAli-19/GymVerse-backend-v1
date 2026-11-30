package com.company.GymVerse.member.response.friendship;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Member search item returned by {@code SEARCH_MEMBER}.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MemberData {

    private String name;
    private String memberId;
    private String gymId;
    private String userId;
    private String email;
}
