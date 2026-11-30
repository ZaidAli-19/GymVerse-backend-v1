package com.company.GymVerse.member.request.membership;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Payload for {@code REQUEST_MEMBERSHIP}.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RequestMembershipRequest {

    private Long planId;
    private String note;
}
