package com.company.GymVerse.member.mapper;

import com.company.GymVerse.member.response.MemberResponse;
import org.springframework.stereotype.Component;

import java.time.Instant;

/**
 * Handwritten mapper implementation for the Tenant Member gateway.
 */
@Component
public class MemberMapperImpl implements MemberMapper {

    @Override
    public MemberResponse toMessageResponse(final String message) {
        return toMessageResponse(message, 200);
    }

    @Override
    public MemberResponse toMessageResponse(final String message, final int httpStatus) {
        return MemberResponse.builder()
                .message(message)
                .status(httpStatus)
                .timestamp(Instant.now())
                .build();
    }
}
