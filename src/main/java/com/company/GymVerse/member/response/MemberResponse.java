package com.company.GymVerse.member.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * Unified response envelope for all tenant-scoped member operations on {@code /api/member}.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class MemberResponse {

    private String message;

    @Builder.Default
    private int status = 200;

    @Builder.Default
    private Instant timestamp = Instant.now();
}
