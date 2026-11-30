package com.company.GymVerse.member.request.friendship;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Target member identifier payload for friend request and friendship detail operations.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FriendTargetRequest {

    private Long receiverMemberId;
    private Long senderMemberId;
    private Long friendMemberId;
}
