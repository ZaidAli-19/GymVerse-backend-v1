package com.company.GymVerse.member.factory;

import com.company.GymVerse.exceptions.common.BadRequestException;
import com.company.GymVerse.member.request.enums.MemberRequestType;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Factory dispatching incoming {@link MemberRequestType} operations to their corresponding handler beans.
 */
@Component
public class MemberFactory {

    private final Map<MemberRequestType, MemberOperation> operations = new EnumMap<>(MemberRequestType.class);

    public MemberFactory(final List<MemberOperation> operationList) {
        if (operationList != null) {
            for (MemberOperation op : operationList) {
                operations.put(op.getRequestType(), op);
            }
        }
    }

    /**
     * Resolves the handler bean associated with the requested operation type.
     */
    public MemberOperation getOperation(final MemberRequestType requestType) {
        return Optional.ofNullable(operations.get(requestType))
                .orElseThrow(() -> new BadRequestException("Unsupported MemberRequestType: " + requestType));
    }
}
