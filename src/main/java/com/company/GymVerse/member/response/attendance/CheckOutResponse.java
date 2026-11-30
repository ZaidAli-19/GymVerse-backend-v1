package com.company.GymVerse.member.response.attendance;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * Response payload for {@code CHECK_OUT} and {@code AUTO_CHECK_OUT}.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CheckOutResponse {

    private Instant checkOutTime;
    private Boolean autoCheckedOut;
}
