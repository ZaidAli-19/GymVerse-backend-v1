package com.company.GymVerse.member.controller;

import com.company.GymVerse.exceptions.common.BadRequestException;
import com.company.GymVerse.member.factory.MemberFactory;
import com.company.GymVerse.member.factory.MemberOperation;
import com.company.GymVerse.member.request.MemberRequest;
import com.company.GymVerse.member.response.MemberResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * Unified controller gateway exposing all tenant-scoped member workflows on {@code /api/member}.
 * Role enforcement ({@code ROLE_MEMBER}) is handled by the Spring Security filter chain.
 */
@Slf4j
@RestController
@RequiredArgsConstructor
@CrossOrigin("*")
public class MemberController {

    private final MemberFactory memberFactory;

    /**
     * Dispatches member operations based on the {@code memberRequestType} (or legacy {@code requestType}) discriminator.
     */
    @PostMapping("/api/member")
    public ResponseEntity<MemberResponse> handleMemberOperation(
            @RequestBody final MemberRequest request
    ) {
        log.info("Received /api/member operation request: type={}",
                request != null ? request.getMemberRequestType() : null);
        if (request == null || request.getMemberRequestType() == null) {
            throw new BadRequestException("memberRequestType must not be null");
        }
        MemberOperation operation = memberFactory.getOperation(request.getMemberRequestType());
        MemberResponse response = operation.execute(request);
        return ResponseEntity.status(response.getStatus() > 0 ? response.getStatus() : 200).body(response);
    }
}
