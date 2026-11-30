package com.company.GymVerse.member.response.friendship;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Response payload for {@code GET_MY_FRIENDS}.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FriendsDashboardResponse {

    private Long totalFriends;
    private Long receivedRequests;
    private Long sentRequests;
    private List<FriendDto> friends;
}
