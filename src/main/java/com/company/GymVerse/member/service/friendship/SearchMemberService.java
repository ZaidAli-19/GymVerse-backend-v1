package com.company.GymVerse.member.service.friendship;

import com.company.GymVerse.member.factory.MemberOperation;
import com.company.GymVerse.member.mapper.MemberMapper;
import com.company.GymVerse.member.request.MemberRequest;
import com.company.GymVerse.member.request.enums.MemberRequestType;
import com.company.GymVerse.member.response.MemberResponse;
import com.company.GymVerse.member.response.friendship.MemberData;
import com.company.GymVerse.member.validations.MemberValidations;
import com.company.GymVerse.models.tenant.Member;
import com.company.GymVerse.repositories.tenant.MemberRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * Orchestrates member discovery by exact {@code gymId} or top-10 case-insensitive first/last name search.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SearchMemberService implements MemberOperation {

    private final MemberRepository memberRepository;
    private final MemberValidations validations;
    private final MemberMapper mapper;

    @Override
    public MemberRequestType getRequestType() {
        return MemberRequestType.SEARCH_MEMBER;
    }

    @Override
    @Transactional(readOnly = true, transactionManager = "tenantTransactionManager")
    public MemberResponse execute(final MemberRequest request) {
        log.info("Processing SEARCH_MEMBER operation");

        validations.validateMemberContext();
        validations.validateRequest(request);
        String query = validations.validateSearchQuery(request.getSearchMemberRequest());

        Optional<Member> exactGymIdMatch = memberRepository.findByGymId(query);
        List<MemberData> members = exactGymIdMatch.isPresent()
                ? exactGymIdMatch.stream().map(mapper::toMemberData).toList()
                : memberRepository
                        .findTop10ByUserFirstNameContainingIgnoreCaseOrUserLastNameContainingIgnoreCase(query, query)
                        .stream()
                        .map(mapper::toMemberData)
                        .toList();

        return mapper.toSearchMembersResponse("Members fetched successfully", members);
    }
}
