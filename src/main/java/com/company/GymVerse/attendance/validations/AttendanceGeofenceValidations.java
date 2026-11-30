package com.company.GymVerse.attendance.validations;

import com.company.GymVerse.models.tenant.Attendance;
import com.company.GymVerse.models.tenant.GymConfig;

import java.time.ZoneId;

/**
 * Reusable geofencing and active attendance session validations.
 */
public interface AttendanceGeofenceValidations {

    GymConfig validateInsideGym(Double latitude, Double longitude, String outsideMessage);

    GymConfig validateOutsideGym(Double latitude, Double longitude, String insideMessage);

    void validateNoActiveSession(Long memberId);

    Attendance validateActiveSession(Long memberId);

    ZoneId resolveGymZoneId();

    ZoneId resolveZoneId(GymConfig gymConfig);
}
