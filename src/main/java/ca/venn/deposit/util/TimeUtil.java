package ca.venn.deposit.util;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.TemporalAdjusters;
import java.util.Objects;

public class TimeUtil {

    private TimeUtil() {
    }

    public static LocalDate toUtcDay(Instant timeUtc) {
        Objects.requireNonNull(timeUtc, "timeUtc cannot be null");
        return timeUtc.atZone(ZoneOffset.UTC).toLocalDate();
    }

    public static LocalDate toUtcWeekStart(LocalDate utcDay) {
        Objects.requireNonNull(utcDay, "utcDay cannot be null");
        return utcDay.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
    }

    public static Instant startOfUtcDay(LocalDate utcDay) {
        Objects.requireNonNull(utcDay, "utcDay cannot be null");
        return utcDay.atStartOfDay(ZoneOffset.UTC).toInstant();
    }

    public static Instant endOfUtcDay(LocalDate utcDay) {
        Objects.requireNonNull(utcDay, "utcDay cannot be null");
        return startOfUtcDay(utcDay.plusDays(1));
    }

    public static Instant endOfUtcWeek(LocalDate weekStartUtc) {
        Objects.requireNonNull(weekStartUtc, "weekStartUtc cannot be null");
        return startOfUtcDay(weekStartUtc.plusDays(7));
    }
}
