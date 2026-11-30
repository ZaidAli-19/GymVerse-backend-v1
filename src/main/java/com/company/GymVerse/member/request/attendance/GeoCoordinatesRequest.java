package com.company.GymVerse.member.request.attendance;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Coordinates payload for {@code CHECK_IN}, {@code CHECK_OUT}, and {@code AUTO_CHECK_OUT}.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GeoCoordinatesRequest {

    private Double latitude;
    private Double longitude;
}
