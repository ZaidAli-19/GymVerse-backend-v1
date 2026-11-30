package com.company.GymVerse.member.request.enums;

import com.fasterxml.jackson.annotation.JsonAlias;

/**
 * Discriminator enum for all tenant-scoped member operations dispatched via {@code POST /api/member}.
 */
public enum MemberRequestType {

    // Attendance operations (delegated to reusable /attendance module)
    CHECK_IN,
    CHECK_OUT,
    AUTO_CHECK_OUT,
    FETCH_ATTENDANCE_HISTORY,

    // Friendship operations (member-exclusive)
    SEARCH_MEMBER,
    SEND_FRIEND_REQUEST,
    ACCEPT_FRIEND_REQUEST,
    REJECT_FRIEND_REQUEST,
    @JsonAlias("REMOVE_FRIEND")
    REMOVED_FRIEND,
    ADD_CUSTOM_NAME,
    GET_FRIEND_REQUESTS,
    GET_MY_FRIENDS,
    GET_FRIEND_DETAIL,

    // Membership operations
    @JsonAlias("FECTH_CURRENT_MEMBERSHIP")
    FETCH_CURRENT_MEMBERSHIP,
    FETCH_PLANS,
    REQUEST_MEMBERSHIP
}
