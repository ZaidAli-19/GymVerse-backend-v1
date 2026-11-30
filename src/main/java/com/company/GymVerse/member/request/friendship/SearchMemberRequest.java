package com.company.GymVerse.member.request.friendship;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Payload for {@code SEARCH_MEMBER}.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SearchMemberRequest {

    private String query;
}
