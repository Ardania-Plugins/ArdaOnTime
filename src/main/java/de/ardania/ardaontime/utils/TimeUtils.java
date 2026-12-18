package de.ardania.ardaontime.utils;

import javax.annotation.Nullable;

/**
 * Pure, exception-free time unit conversion and saturating arithmetic helpers.
 * <p>
 * Out-of-range inputs return safe values ({@code 0L} for decompositions, {@code null} for overflowing
 * multiplications, {@link Long#MAX_VALUE} for saturating sums) instead of throwing exceptions.
 */
public final class TimeUtils {

    /** Number of seconds in one minute. */
    public static final long SECONDS_PER_MINUTE = 60L;
    /** Number of seconds in one hour. */
    public static final long SECONDS_PER_HOUR = 3600L;
    /** Number of seconds in one day (24 hours). */
    public static final long SECONDS_PER_DAY = 86400L;
    /** Number of days in a standard 365-day year used for bounds checks. */
    public static final long DAYS_PER_YEAR = 365L;
    /** Number of seconds in a standard 365-day year. */
    public static final long SECONDS_PER_YEAR = DAYS_PER_YEAR * SECONDS_PER_DAY;

    /** Prevents instantiation of this static utility class. */
    private TimeUtils() {
    }

    /**
     * Extracts whole days from a non-negative duration in seconds, returning {@code 0L} if non-positive.
     *
     * @param seconds duration in seconds
     * @return whole days ({@code >= 0})
     */
    public static long secondsToDays(long seconds) {
        if (seconds <= 0L) {
            return 0L;
        }
        return seconds / SECONDS_PER_DAY;
    }

    /**
     * Extracts remaining whole hours ({@code 0..23}) after subtracting whole days,
     * returning {@code 0L} if {@code seconds <= 0}.
     *
     * @param seconds duration in seconds
     * @return remaining hours within the day ({@code 0..23})
     */
    public static long secondsToHours(long seconds) {
        if (seconds <= 0L) {
            return 0L;
        }
        return (seconds % SECONDS_PER_DAY) / SECONDS_PER_HOUR;
    }

    /**
     * Extracts remaining whole minutes ({@code 0..59}) after subtracting whole hours,
     * returning {@code 0L} if {@code seconds <= 0}.
     *
     * @param seconds duration in seconds
     * @return remaining minutes within the hour ({@code 0..59})
     */
    public static long secondsToMinutes(long seconds) {
        if (seconds <= 0L) {
            return 0L;
        }
        return (seconds % SECONDS_PER_HOUR) / SECONDS_PER_MINUTE;
    }

    /**
     * Sums two durations without overflowing {@link Long#MAX_VALUE}, clamping negative operands to {@code 0L}.
     *
     * @param a first operand
     * @param b second operand
     * @return clamped sum in {@code [0, Long.MAX_VALUE]}
     */
    public static long addSaturating(long a, long b) {
        long safeA = Math.max(0L, a);
        long safeB = Math.max(0L, b);
        return (Long.MAX_VALUE - safeA < safeB) ? Long.MAX_VALUE : (safeA + safeB);
    }

    /**
     * Converts whole years (365 days each) into seconds, or {@code null} if negative or overflowing {@code long}.
     *
     * @param years number of years
     * @return equivalent duration in seconds, or {@code null} if invalid or out of {@code long} range
     */
    public static @Nullable Long yearsToSeconds(long years) {
        return multiplySafely(years, SECONDS_PER_YEAR);
    }

    /**
     * Converts whole days into seconds, or {@code null} if negative or overflowing {@code long}.
     *
     * @param days number of days
     * @return equivalent duration in seconds, or {@code null} if invalid or out of {@code long} range
     */
    public static @Nullable Long daysToSeconds(long days) {
        return multiplySafely(days, SECONDS_PER_DAY);
    }

    /**
     * Converts whole hours into seconds, or {@code null} if negative or overflowing {@code long}.
     *
     * @param hours number of hours
     * @return equivalent duration in seconds, or {@code null} if invalid or out of {@code long} range
     */
    public static @Nullable Long hoursToSeconds(long hours) {
        return multiplySafely(hours, SECONDS_PER_HOUR);
    }

    /**
     * Converts whole minutes into seconds, or {@code null} if negative or overflowing {@code long}.
     *
     * @param minutes number of minutes
     * @return equivalent duration in seconds, or {@code null} if invalid or out of {@code long} range
     */
    public static @Nullable Long minutesToSeconds(long minutes) {
        return multiplySafely(minutes, SECONDS_PER_MINUTE);
    }

    /**
     * Multiplies {@code value} by {@code factor} safely without throwing arithmetic exceptions.
     *
     * @param value  unit count
     * @param factor seconds per unit (positive)
     * @return product, or {@code null} if {@code value < 0} or multiplication overflows {@code long}
     */
    private static @Nullable Long multiplySafely(long value, long factor) {
        if (value < 0L || value > Long.MAX_VALUE / factor) {
            return null;
        }
        return value * factor;
    }
}
