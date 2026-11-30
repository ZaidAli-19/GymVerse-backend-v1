package com.company.GymVerse.attendance.validations;

import com.company.GymVerse.util.GeoUtil;
import com.company.GymVerse.exceptions.common.BadRequestException;
import com.company.GymVerse.exceptions.common.ConflictException;
import com.company.GymVerse.exceptions.common.ResourceNotFoundException;
import com.company.GymVerse.models.tenant.Attendance;
import com.company.GymVerse.models.tenant.GymConfig;
import com.company.GymVerse.models.tenant.enums.AttendanceStatus;
import com.company.GymVerse.repositories.tenant.AttendanceRepository;
import com.company.GymVerse.repositories.tenant.GymConfigRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.DateTimeException;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.Optional;

/**
 * Default geofence and active attendance session validation implementation.
 */
@Component
@RequiredArgsConstructor
public class AttendanceGeofenceValidationsImpl implements AttendanceGeofenceValidations {

    private final GymConfigRepository gymConfigRepository;
    private final AttendanceRepository attendanceRepository;
    private final GeoUtil geoUtil;

    @Override
    public GymConfig validateInsideGym(
            final Double latitude,
            final Double longitude,
            final String outsideMessage
    ) {
        validateCoordinates(latitude, longitude);
        GymConfig gymConfig = requireGymConfig();
        boolean inside = geoUtil.isInsideGym(
                latitude,
                longitude,
                gymConfig.getLatitude(),
                gymConfig.getLongitude(),
                gymConfig.getRadius()
        );
        if (!inside) {
            throw new BadRequestException(outsideMessage);
        }
        return gymConfig;
    }

    @Override
    public GymConfig validateOutsideGym(
            final Double latitude,
            final Double longitude,
            final String insideMessage
    ) {
        validateCoordinates(latitude, longitude);
        GymConfig gymConfig = requireGymConfig();
        boolean inside = geoUtil.isInsideGym(
                latitude,
                longitude,
                gymConfig.getLatitude(),
                gymConfig.getLongitude(),
                gymConfig.getRadius()
        );
        if (inside) {
            throw new BadRequestException(insideMessage);
        }
        return gymConfig;
    }

    @Override
    public void validateNoActiveSession(final Long memberId) {
        if (memberId == null) {
            throw new BadRequestException("Member ID is required");
        }
        Optional<Attendance> activeSession = attendanceRepository
                .findTopByMemberIdAndStatusOrderByCheckInTimeDesc(memberId, AttendanceStatus.PRESENT);
        if (activeSession.isPresent()) {
            throw new ConflictException("User already checked in. Please checkout first.");
        }
    }

    @Override
    public Attendance validateActiveSession(final Long memberId) {
        if (memberId == null) {
            throw new BadRequestException("Member ID is required");
        }
        return attendanceRepository
                .findTopByMemberIdAndStatusOrderByCheckInTimeDesc(memberId, AttendanceStatus.PRESENT)
                .orElseThrow(() -> new BadRequestException("No active session found"));
    }

    @Override
    public ZoneId resolveGymZoneId() {
        return gymConfigRepository.findTopByOrderByIdAsc()
                .map(this::resolveZoneId)
                .orElse(ZoneOffset.UTC);
    }

    @Override
    public ZoneId resolveZoneId(final GymConfig gymConfig) {
        if (gymConfig == null || gymConfig.getTimeZone() == null || gymConfig.getTimeZone().isBlank()) {
            return ZoneOffset.UTC;
        }
        try {
            return ZoneId.of(gymConfig.getTimeZone().trim());
        } catch (DateTimeException ex) {
            return ZoneOffset.UTC;
        }
    }

    private void validateCoordinates(final Double latitude, final Double longitude) {
        if (latitude == null || longitude == null || !Double.isFinite(latitude) || !Double.isFinite(longitude)) {
            throw new BadRequestException("Coordinates must not be null");
        }
    }

    private GymConfig requireGymConfig() {
        GymConfig gymConfig = gymConfigRepository.findTopByOrderByIdAsc()
                .orElseThrow(() -> new ResourceNotFoundException("Gym config not found"));
        if (gymConfig.getLatitude() == null || gymConfig.getLongitude() == null || gymConfig.getRadius() == null) {
            throw new BadRequestException("Gym geofence configuration is incomplete");
        }
        return gymConfig;
    }
}
