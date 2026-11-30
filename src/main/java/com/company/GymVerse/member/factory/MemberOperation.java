package com.company.GymVerse.member.factory;

import com.company.GymVerse.member.request.MemberRequest;
import com.company.GymVerse.member.request.enums.MemberRequestType;
import com.company.GymVerse.member.response.MemberResponse;

/**
 * Strategy interface representing an executable tenant-scoped member operation.
 */
public interface MemberOperation {

    /**
     * Identifies the request type discriminator handled by this operation bean.
     */
    MemberRequestType getRequestType();

    /**
     * Executes the domain logic for this member operation.
     */
    MemberResponse execute(MemberRequest request);
}
