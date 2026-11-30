package com.company.GymVerse.member.response.friendship;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Response payload for {@code GET_FRIEND_REQUESTS}.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FriendRequestsResponse {

    private List<FriendDto> receivedRequestsList;
    private List<FriendDto> sentRequestsList;
}
