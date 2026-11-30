package com.company.GymVerse.member.response.friendship;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Response payload for {@code SEARCH_MEMBER}.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SearchMembersResponse {

    private List<MemberData> members;
}
