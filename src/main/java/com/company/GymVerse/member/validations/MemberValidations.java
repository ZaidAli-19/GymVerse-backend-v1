package com.company.GymVerse.member.validations;

import com.company.GymVerse.member.request.MemberRequest;

/**
 * Validation and RBAC boundary for tenant-scoped member gateway operations.
 */
public interface MemberValidations {

    void validateMemberContext();

    void validateRequest(MemberRequest request);
}
