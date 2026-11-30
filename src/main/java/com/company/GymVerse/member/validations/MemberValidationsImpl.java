package com.company.GymVerse.member.validations;

import com.company.GymVerse.exceptions.common.BadRequestException;
import com.company.GymVerse.exceptions.common.ForbiddenException;
import com.company.GymVerse.member.request.MemberRequest;
import com.company.GymVerse.multitanancy.TenantContext;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/**
 * Concrete implementation of {@link MemberValidations} enforcing tenant boundary,
 * {@code ROLE_MEMBER} authorization, and request envelope invariants.
 */
@Component
public class MemberValidationsImpl implements MemberValidations {

    @Override
    public void validateMemberContext() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || authentication.getName() == null || authentication.getName().isBlank()
                || "anonymousUser".equalsIgnoreCase(String.valueOf(authentication.getPrincipal()))) {
            throw new BadCredentialsException("Full authentication is required to access member endpoints");
        }

        if (TenantContext.getCurrentTenant() == null) {
            throw new ForbiddenException(
                    "Tenant-scoped member token required; master account tokens cannot access member endpoints"
            );
        }

        boolean hasMemberRole = authentication.getAuthorities().stream()
                .anyMatch(a -> "ROLE_MEMBER".equalsIgnoreCase(a.getAuthority()));

        if (!hasMemberRole) {
            throw new ForbiddenException("Access denied: caller does not possess ROLE_MEMBER authority");
        }
    }

    @Override
    public void validateRequest(final MemberRequest request) {
        if (request == null || request.getMemberRequestType() == null) {
            throw new BadRequestException("memberRequestType must not be null");
        }
    }
}
