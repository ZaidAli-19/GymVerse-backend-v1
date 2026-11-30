package com.company.GymVerse.member.validations;

import com.company.GymVerse.exceptions.common.BadRequestException;
import com.company.GymVerse.exceptions.common.ForbiddenException;
import com.company.GymVerse.exceptions.common.ResourceNotFoundException;
import com.company.GymVerse.member.helper.MemberContextHelper;
import com.company.GymVerse.member.request.MemberRequest;
import com.company.GymVerse.member.request.enums.MemberRequestType;
import com.company.GymVerse.models.tenant.Member;
import com.company.GymVerse.models.tenant.TenantUser;
import com.company.GymVerse.multitanancy.TenantContext;
import com.company.GymVerse.repositories.tenant.MemberRepository;
import com.company.GymVerse.repositories.tenant.TenantUserRepository;
import com.company.GymVerse.security.jwt.JwtUtil;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.lang.reflect.Proxy;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("Story 6.2: Member Validations, Context Helper & Request Aliases Unit Tests")
class MemberValidationsImplTest {

    private final MemberValidationsImpl validations = new MemberValidationsImpl();
    private final ObjectMapper objectMapper = new ObjectMapper();

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
        TenantContext.clear();
    }

    @Test
    @DisplayName("Enforces authentication, TenantContext, and ROLE_MEMBER authority")
    void validateMemberContext_Guards() {
        // Missing authentication
        assertThatThrownBy(validations::validateMemberContext)
                .isInstanceOf(BadCredentialsException.class);

        // Master token (authenticated, no TenantContext)
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("101", null, List.of())
        );
        assertThatThrownBy(validations::validateMemberContext)
                .isInstanceOf(ForbiddenException.class)
                .hasMessageContaining("Tenant-scoped member token required");

        // Wrong role inside tenant
        TenantContext.setCurrentTenant("gym_db_1");
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("101", null, List.of(new SimpleGrantedAuthority("ROLE_TENANT_ADMIN")))
        );
        assertThatThrownBy(validations::validateMemberContext)
                .isInstanceOf(ForbiddenException.class)
                .hasMessageContaining("ROLE_MEMBER");

        // Valid ROLE_MEMBER inside TenantContext
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("101", null, List.of(new SimpleGrantedAuthority("ROLE_MEMBER")))
        );
        assertThatCode(validations::validateMemberContext).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("Rejects null request or null memberRequestType")
    void validateRequest_Guards() {
        assertThatThrownBy(() -> validations.validateRequest(null))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> validations.validateRequest(new MemberRequest()))
                .isInstanceOf(BadRequestException.class);
        assertThatCode(() -> validations.validateRequest(
                MemberRequest.builder().memberRequestType(MemberRequestType.CHECK_IN).build()
        )).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("Deserializes legacy requestType key and FECTH_CURRENT_MEMBERSHIP / REMOVE_FRIEND aliases")
    void memberRequest_LegacyAliasesDeserializeCleanly() throws Exception {
        MemberRequest legacyReq = objectMapper.readValue(
                "{\"requestType\":\"FECTH_CURRENT_MEMBERSHIP\"}", MemberRequest.class
        );
        assertThat(legacyReq.getMemberRequestType()).isEqualTo(MemberRequestType.FETCH_CURRENT_MEMBERSHIP);

        MemberRequest removeAlias = objectMapper.readValue(
                "{\"memberRequestType\":\"REMOVE_FRIEND\"}", MemberRequest.class
        );
        assertThat(removeAlias.getMemberRequestType()).isEqualTo(MemberRequestType.REMOVED_FRIEND);
    }

    @Test
    @DisplayName("MemberContextHelper resolves centralUserId -> TenantUser -> Member cleanly")
    void memberContextHelper_TwoHopResolution() {
        TenantUser localUser = TenantUser.builder().id(11L).centralUserId(5001L).email("m@gym.com").build();
        Member localMember = Member.builder().id(22L).user(localUser).gymId("MEM-22").build();

        TenantUserRepository userRepo = (TenantUserRepository) Proxy.newProxyInstance(
                TenantUserRepository.class.getClassLoader(),
                new Class<?>[]{TenantUserRepository.class},
                (p, m, args) -> "findByCentralUserId".equals(m.getName()) && Long.valueOf(5001L).equals(args[0])
                        ? Optional.of(localUser)
                        : Optional.empty()
        );
        MemberRepository memberRepo = (MemberRepository) Proxy.newProxyInstance(
                MemberRepository.class.getClassLoader(),
                new Class<?>[]{MemberRepository.class},
                (p, m, args) -> "findByUserId".equals(m.getName()) && Long.valueOf(11L).equals(args[0])
                        ? Optional.of(localMember)
                        : Optional.empty()
        );

        MemberContextHelper helper = new MemberContextHelper(
                new JwtUtil(),
                new MockHttpServletRequest(),
                userRepo,
                memberRepo
        );

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("5001", null, List.of(new SimpleGrantedAuthority("ROLE_MEMBER")))
        );
        Member resolved = helper.resolveCurrentMember();
        assertThat(resolved.getId()).isEqualTo(22L);
        assertThat(resolved.getGymId()).isEqualTo("MEM-22");

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("9999", null, List.of(new SimpleGrantedAuthority("ROLE_MEMBER")))
        );
        assertThatThrownBy(helper::resolveCurrentMember)
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
