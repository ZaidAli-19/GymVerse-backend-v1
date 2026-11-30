package com.company.GymVerse.member.request;

import com.company.GymVerse.member.request.enums.MemberRequestType;
import com.fasterxml.jackson.annotation.JsonAlias;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Unified request envelope for all tenant-scoped member operations on {@code /api/member}.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MemberRequest {

    @JsonAlias({"requestType", "memberRequestType"})
    private MemberRequestType memberRequestType;
}
