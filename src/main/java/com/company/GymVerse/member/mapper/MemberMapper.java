package com.company.GymVerse.member.mapper;

import com.company.GymVerse.member.response.MemberResponse;

/**
 * Handwritten mapper contract for converting member domain entities and results into {@link MemberResponse}.
 */
public interface MemberMapper {

    MemberResponse toMessageResponse(String message);

    MemberResponse toMessageResponse(String message, int httpStatus);
}
