package com.company.GymVerse.attendance.util;

import com.company.GymVerse.attendance.dto.AttendanceHistoryData;
import com.company.GymVerse.attendance.dto.DailyAttendanceData;
import com.company.GymVerse.attendance.dto.MonthlyAttendanceData;
import com.company.GymVerse.attendance.dto.WeeklyAttendanceData;
import com.company.GymVerse.attendance.enums.AttendanceHistoryRange;
import com.company.GymVerse.models.tenant.Attendance;
import org.springframework.stereotype.Component;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.TextStyle;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Pure calculator producing WEEK / MONTH / YEAR attendance analytics and breakdowns
 * from {@link Attendance} rows while converting {@link Instant} timestamps in the gym's timezone.
 */
@Component
public class AttendanceHistoryCalculator {

    /**
     * Resolves inclusive [startDate, endDate] bounds for the given reporting range.
     */
    public DateWindow resolveWindow(final AttendanceHistoryRange range, final LocalDate today) {
        if (range == AttendanceHistoryRange.WEEK) {
            return new DateWindow(today.with(DayOfWeek.MONDAY), today.with(DayOfWeek.SUNDAY));
        }
        if (range == AttendanceHistoryRange.MONTH) {
            return new DateWindow(today.withDayOfMonth(1), today.withDayOfMonth(today.lengthOfMonth()));
        }
        return new DateWindow(today.withDayOfYear(1), today.withDayOfYear(today.lengthOfYear()));
    }

    /**
     * Builds the complete attendance history summary and corresponding breakdown list.
     */
    public AttendanceHistoryData buildHistory(
            final AttendanceHistoryRange range,
            final LocalDate startDate,
            final LocalDate endDate,
            final LocalDate today,
            final ZoneId zoneId,
            final List<Attendance> attendances
    ) {
        Map<LocalDate, Attendance> attendanceByDate = attendances.stream()
                .collect(Collectors.toMap(
                        Attendance::getDate,
                        attendance -> attendance,
                        (first, second) -> second
                ));

        LocalDate countedEndDate = endDate.isAfter(today) ? today : endDate;

        long totalCountedDays = Math.max(0L, ChronoUnit.DAYS.between(startDate, countedEndDate) + 1);
        long present = attendanceByDate.keySet().stream()
                .filter(date -> !date.isAfter(countedEndDate))
                .count();

        long absent = Math.max(0L, totalCountedDays - present);
        long fullPeriodDays = ChronoUnit.DAYS.between(startDate, endDate) + 1;
        long restDays = Math.max(0L, fullPeriodDays - totalCountedDays);

        int percentage = totalCountedDays == 0L
                ? 0
                : (int) Math.round((present * 100.0) / totalCountedDays);

        Duration totalDuration = attendances.stream()
                .map(this::durationOf)
                .reduce(Duration.ZERO, Duration::plus);

        String totalHours = formatDuration(totalDuration);
        String averageSession = present == 0L
                ? "0m"
                : formatDuration(totalDuration.dividedBy(present));

        long bestStreak = calculateBestStreak(startDate, countedEndDate, attendanceByDate);
        long currentStreak = calculateCurrentStreak(countedEndDate, attendanceByDate);

        AttendanceHistoryData.AttendanceHistoryDataBuilder builder = AttendanceHistoryData.builder()
                .range(range.name())
                .percentage(percentage)
                .present(present)
                .absent(absent)
                .restDays(restDays)
                .averageSession(averageSession)
                .totalHours(totalHours)
                .currentStreak(currentStreak)
                .bestStreak(bestStreak);

        if (range == AttendanceHistoryRange.WEEK) {
            builder.dailyBreakdown(buildDailyBreakdown(startDate, endDate, today, zoneId, attendanceByDate));
        } else if (range == AttendanceHistoryRange.MONTH) {
            builder.weeklyBreakdown(buildWeeklyBreakdown(startDate, endDate, today, attendanceByDate));
        } else if (range == AttendanceHistoryRange.YEAR) {
            builder.monthlyBreakdown(buildMonthlyBreakdown(startDate, today, attendanceByDate));
        }

        return builder.build();
    }

    private List<DailyAttendanceData> buildDailyBreakdown(
            final LocalDate startDate,
            final LocalDate endDate,
            final LocalDate today,
            final ZoneId zoneId,
            final Map<LocalDate, Attendance> attendanceByDate
    ) {
        List<DailyAttendanceData> data = new ArrayList<>();
        LocalDate date = startDate;

        while (!date.isAfter(endDate)) {
            Attendance attendance = attendanceByDate.get(date);
            String status;
            if (date.isAfter(today)) {
                status = "REST";
            } else if (attendance != null) {
                status = "PRESENT";
            } else {
                status = "ABSENT";
            }

            data.add(DailyAttendanceData.builder()
                    .day(date.getDayOfWeek().getDisplayName(TextStyle.SHORT, Locale.ENGLISH))
                    .date(date.toString())
                    .status(status)
                    .checkInTime(attendance == null ? null : formatTime(attendance.getCheckInTime(), zoneId))
                    .checkOutTime(attendance == null ? null : formatTime(attendance.getCheckOutTime(), zoneId))
                    .duration(attendance == null ? null : formatDuration(durationOf(attendance)))
                    .build());

            date = date.plusDays(1);
        }

        return data;
    }

    private List<WeeklyAttendanceData> buildWeeklyBreakdown(
            final LocalDate monthStart,
            final LocalDate monthEnd,
            final LocalDate today,
            final Map<LocalDate, Attendance> attendanceByDate
    ) {
        List<WeeklyAttendanceData> data = new ArrayList<>();
        LocalDate weekStart = monthStart;
        int weekNumber = 1;

        while (!weekStart.isAfter(monthEnd)) {
            LocalDate weekEnd = weekStart.plusDays(6);
            if (weekEnd.isAfter(monthEnd)) {
                weekEnd = monthEnd;
            }

            LocalDate countedEnd = weekEnd.isAfter(today) ? today : weekEnd;
            long countedDays = countedEnd.isBefore(weekStart)
                    ? 0L
                    : ChronoUnit.DAYS.between(weekStart, countedEnd) + 1;

            long present = countPresent(weekStart, countedEnd, attendanceByDate);
            long absent = Math.max(0L, countedDays - present);
            long fullDays = ChronoUnit.DAYS.between(weekStart, weekEnd) + 1;
            long restDays = Math.max(0L, fullDays - countedDays);

            int percentage = countedDays == 0L
                    ? 0
                    : (int) Math.round((present * 100.0) / countedDays);

            Duration totalDuration = totalDuration(weekStart, weekEnd, attendanceByDate);

            data.add(WeeklyAttendanceData.builder()
                    .weekName("Week " + weekNumber)
                    .present(present)
                    .absent(absent)
                    .restDays(restDays)
                    .percentage(percentage)
                    .averageSession(present == 0L ? "0m" : formatDuration(totalDuration.dividedBy(present)))
                    .build());

            weekStart = weekEnd.plusDays(1);
            weekNumber++;
        }

        return data;
    }

    private List<MonthlyAttendanceData> buildMonthlyBreakdown(
            final LocalDate yearStart,
            final LocalDate today,
            final Map<LocalDate, Attendance> attendanceByDate
    ) {
        List<MonthlyAttendanceData> data = new ArrayList<>();

        for (int month = 1; month <= 12; month++) {
            LocalDate monthStart = yearStart.withMonth(month).withDayOfMonth(1);
            LocalDate monthEnd = monthStart.withDayOfMonth(monthStart.lengthOfMonth());
            LocalDate countedEnd = monthEnd.isAfter(today) ? today : monthEnd;

            long countedDays = countedEnd.isBefore(monthStart)
                    ? 0L
                    : ChronoUnit.DAYS.between(monthStart, countedEnd) + 1;

            long present = countPresent(monthStart, countedEnd, attendanceByDate);
            int percentage = countedDays == 0L
                    ? 0
                    : (int) Math.round((present * 100.0) / countedDays);

            data.add(MonthlyAttendanceData.builder()
                    .month(monthStart.getMonth().getDisplayName(TextStyle.SHORT, Locale.ENGLISH))
                    .present(present)
                    .totalDays(countedDays)
                    .percentage(percentage)
                    .build());
        }

        return data;
    }

    private long countPresent(
            final LocalDate start,
            final LocalDate end,
            final Map<LocalDate, Attendance> attendanceByDate
    ) {
        if (end.isBefore(start)) {
            return 0L;
        }
        long count = 0L;
        LocalDate date = start;
        while (!date.isAfter(end)) {
            if (attendanceByDate.containsKey(date)) {
                count++;
            }
            date = date.plusDays(1);
        }
        return count;
    }

    private Duration totalDuration(
            final LocalDate start,
            final LocalDate end,
            final Map<LocalDate, Attendance> attendanceByDate
    ) {
        Duration total = Duration.ZERO;
        LocalDate date = start;
        while (!date.isAfter(end)) {
            Attendance attendance = attendanceByDate.get(date);
            if (attendance != null) {
                total = total.plus(durationOf(attendance));
            }
            date = date.plusDays(1);
        }
        return total;
    }

    private Duration durationOf(final Attendance attendance) {
        if (attendance.getCheckInTime() == null || attendance.getCheckOutTime() == null) {
            return Duration.ZERO;
        }
        Duration between = Duration.between(attendance.getCheckInTime(), attendance.getCheckOutTime());
        return between.isNegative() ? Duration.ZERO : between;
    }

    private String formatDuration(final Duration duration) {
        long minutes = Math.max(0L, duration.toMinutes());
        long hours = minutes / 60;
        long remainingMinutes = minutes % 60;

        if (hours <= 0) {
            return remainingMinutes + "m";
        }
        if (remainingMinutes == 0) {
            return hours + "h";
        }
        return hours + "h " + remainingMinutes + "m";
    }

    private String formatTime(final Instant time, final ZoneId zoneId) {
        if (time == null) {
            return null;
        }
        return LocalDateTime.ofInstant(time, zoneId).toLocalTime().toString();
    }

    private long calculateBestStreak(
            final LocalDate start,
            final LocalDate end,
            final Map<LocalDate, Attendance> attendanceByDate
    ) {
        long best = 0L;
        long current = 0L;
        LocalDate date = start;
        while (!date.isAfter(end)) {
            if (attendanceByDate.containsKey(date)) {
                current++;
                best = Math.max(best, current);
            } else {
                current = 0L;
            }
            date = date.plusDays(1);
        }
        return best;
    }

    private long calculateCurrentStreak(
            final LocalDate end,
            final Map<LocalDate, Attendance> attendanceByDate
    ) {
        long streak = 0L;
        LocalDate date = end;
        while (attendanceByDate.containsKey(date)) {
            streak++;
            date = date.minusDays(1);
        }
        return streak;
    }

    /**
     * Inclusive date window for a reporting range.
     */
    public record DateWindow(LocalDate startDate, LocalDate endDate) {
    }
}
