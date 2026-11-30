package com.company.GymVerse.member.service.friendship;

import com.company.GymVerse.exceptions.common.ResourceNotFoundException;
import com.company.GymVerse.member.factory.MemberOperation;
import com.company.GymVerse.member.helper.MemberContextHelper;
import com.company.GymVerse.member.mapper.MemberMapper;
import com.company.GymVerse.member.request.MemberRequest;
import com.company.GymVerse.member.request.enums.MemberRequestType;
import com.company.GymVerse.member.request.friendship.CustomFriendNameRequest;
import com.company.GymVerse.member.response.MemberResponse;
import com.company.GymVerse.member.validations.MemberValidations;
import com.company.GymVerse.models.tenant.CustomFriend;
import com.company.GymVerse.models.tenant.Member;
import com.company.GymVerse.repositories.tenant.CustomFriendRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Orchestrates setting a custom nickname on an active friend entry.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UpdateCustomFriendNameService implements MemberOperation {

    private final CustomFriendRepository customFriendRepository;
    private final MemberContextHelper memberContextHelper;
    private final MemberValidations validations;
    private final MemberMapper mapper;

    @Override
    public MemberRequestType getRequestType() {
        return MemberRequestType.ADD_CUSTOM_NAME;
    }

    @Override
    @Transactional(transactionManager = "tenantTransactionManager")
    public MemberResponse execute(final MemberRequest request) {
        log.info("Processing ADD_CUSTOM_NAME operation");

        validations.validateMemberContext();
        validations.validateRequest(request);
        CustomFriendNameRequest payload = validations.validateCustomFriendName(request.getAddCustomNameRequest());

        Member loggedInMember = memberContextHelper.resolveCurrentMember();
        CustomFriend friendship = customFriendRepository
                .findByUserMemberIdAndFriendMemberId(loggedInMember.getId(), payload.getFriendMemberId())
                .orElseThrow(() -> new ResourceNotFoundException("Friend not found"));

        friendship.setCustomName(payload.getCustomName().trim());
        customFriendRepository.save(friendship);

        return mapper.toMessageResponse("Custom name updated successfully");
    }
}
