package com.company.GymVerse.member.request.membership;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Optional filter request for {@code FETCH_PLANS} member plan catalog queries.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class FetchMemberPlansRequest {

    private String tier;
    private Boolean hasOffer;
    private String search;
}
