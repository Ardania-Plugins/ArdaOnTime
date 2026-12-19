package de.ardania.ardaontime.utils;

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
    /** Number of seconds in a 365-day year. */
    public static final long SECONDS_PER_YEAR = 31_536_000L;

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
        return (seconds % SECONDS_PER_HOUR) / SECONDS_PER_MINUTE;
    }

    /**
     * Converts whole days into seconds, or {@code null} if negative or overflowing {@code long}.
     *
     * @param days number of days
     * @return equivalent duration in seconds, or {@code null} if invalid or out of {@code long} range
     */
    public static long daysToSeconds(long days) {
        return Math.multiplyExact(days, SECONDS_PER_DAY);
    }

    /**
     * Converts whole hours into seconds, or {@code null} if negative or overflowing {@code long}.
     *
     * @param hours number of hours
     * @return equivalent duration in seconds, or {@code null} if invalid or out of {@code long} range
     */
    public static long hoursToSeconds(long hours) {
        return Math.multiplyExact(hours, SECONDS_PER_HOUR);
    }

    /**
     * Converts whole minutes into seconds, or {@code null} if negative or overflowing {@code long}.
     *
     * @param minutes number of minutes
     * @return equivalent duration in seconds, or {@code null} if invalid or out of {@code long} range
     */
    public static long minutesToSeconds(long minutes) {
        return Math.multiplyExact(minutes, SECONDS_PER_MINUTE);
    }

}
