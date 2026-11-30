package com.company.GymVerse.member.request.friendship;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Payload for {@code ADD_CUSTOM_NAME}.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CustomFriendNameRequest {

    private Long friendMemberId;
    private String customName;
}
