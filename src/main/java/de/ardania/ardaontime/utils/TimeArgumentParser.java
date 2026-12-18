package de.ardania.ardaontime.utils;

import de.ardania.ardaontime.domain.Constants;
import de.ardania.ardaontime.handlers.TimeHandler.TimeParseResult;

import javax.annotation.Nullable;

/**
 * Parses unit-suffixed command-line duration arguments (e.g. {@code "1d", "2h", "30m", "15s"})
 * into a {@link TimeParseResult} without exception-based control flow.
 * <p>
 * Intended to be called exclusively via {@link de.ardania.ardaontime.handlers.TimeHandler#parseTime(String[])}.
 */
public final class TimeArgumentParser {

    /**
     * Parsed single duration token consisting of a lowercase unit suffix ({@code d/h/m/s})
     * and non-negative magnitude.
     *
     * @param unit  lowercase unit suffix ({@code d}, {@code h}, {@code m}, or {@code s})
     * @param value parsed non-negative magnitude
     */
    private record ParsedTimeToken(char unit, long value) {
    }

    /** Prevents instantiation of this parser utility. */
    private TimeArgumentParser() {
    }

    /**
     * Parses up to 4 unique unit-suffixed duration tokens (e.g. {@code ["1d", "2h", "30m", "15s"]})
     * using four nullable {@link Long} accumulators without exception-driven control flow.
     *
     * @param timeArgs slice containing only duration tokens, or {@code null}/empty
     * @return {@link TimeParseResult} with parsed positive seconds or localized error config key
     */
    public static TimeParseResult parse(@Nullable String[] timeArgs) {
        if (timeArgs == null || timeArgs.length == 0) {
            return new TimeParseResult(0L, Constants.ERR_MISSING_ARGS);
        }
        if (timeArgs.length > 4) {
            return new TimeParseResult(0L, Constants.ERR_NOT_AN_INTEGER);
        }

        @Nullable Long days = null;
        @Nullable Long hours = null;
        @Nullable Long minutes = null;
        @Nullable Long seconds = null;

        for (String rawToken : timeArgs) {
            ParsedTimeToken token = parseSingleToken(rawToken);
            if (token == null) {
                return new TimeParseResult(0L, Constants.ERR_NOT_AN_INTEGER);
            }
            switch (token.unit()) {
                case 'd' -> {
                    if (days != null) {
                        return new TimeParseResult(0L, Constants.ERR_NOT_AN_INTEGER);
                    }
                    days = token.value();
                }
                case 'h' -> {
                    if (hours != null) {
                        return new TimeParseResult(0L, Constants.ERR_NOT_AN_INTEGER);
                    }
                    hours = token.value();
                }
                case 'm' -> {
                    if (minutes != null) {
                        return new TimeParseResult(0L, Constants.ERR_NOT_AN_INTEGER);
                    }
                    minutes = token.value();
                }
                case 's' -> {
                    if (seconds != null) {
                        return new TimeParseResult(0L, Constants.ERR_NOT_AN_INTEGER);
                    }
                    seconds = token.value();
                }
                default -> {
                    return new TimeParseResult(0L, Constants.ERR_NOT_AN_INTEGER);
                }
            }
        }

        return computeTotalSeconds(days, hours, minutes, seconds);
    }

    /**
     * Parses a single unit-suffixed token such as {@code "30m"} into unit and unsigned magnitude
     * without throwing exceptions on malformed input or numeric overflow.
     *
     * @param rawToken raw command argument token
     * @return parsed {@link ParsedTimeToken}, or {@code null} if invalid, negative, missing unit, or overflowing
     */
    private static @Nullable ParsedTimeToken parseSingleToken(@Nullable String rawToken) {
        if (rawToken == null) {
            return null;
        }
        String token = rawToken.trim();
        if (token.length() < 2) {
            return null;
        }
        char unit = Character.toLowerCase(token.charAt(token.length() - 1));
        if (unit != 'd' && unit != 'h' && unit != 'm' && unit != 's') {
            return null;
        }
        long value = 0L;
        for (int i = 0; i < token.length() - 1; i++) {
            char ch = token.charAt(i);
            if (!Character.isDigit(ch)) {
                return null;
            }
            int digit = ch - '0';
            if (value > (Long.MAX_VALUE - digit) / 10L) {
                return null;
            }
            value = value * 10L + digit;
        }
        return new ParsedTimeToken(unit, value);
    }

    /**
     * Combines optional non-negative day, hour, minute, and second components into total seconds
     * via {@link TimeUtils} with overflow checking.
     *
     * @param days    optional days component
     * @param hours   optional hours component
     * @param minutes optional minutes component
     * @param seconds optional seconds component
     * @return {@link TimeParseResult} containing strictly positive seconds or error key
     */
    private static TimeParseResult computeTotalSeconds(
            @Nullable Long days,
            @Nullable Long hours,
            @Nullable Long minutes,
            @Nullable Long seconds
    ) {
        long totalSeconds = 0L;
        if (days != null && days > 0L) {
            Long daySeconds = TimeUtils.daysToSeconds(days);
            if (daySeconds == null) {
                return new TimeParseResult(0L, Constants.ERR_NOT_AN_INTEGER);
            }
            totalSeconds = daySeconds;
        }
        if (hours != null && hours > 0L) {
            Long hourSeconds = TimeUtils.hoursToSeconds(hours);
            if (hourSeconds == null || Long.MAX_VALUE - totalSeconds < hourSeconds) {
                return new TimeParseResult(0L, Constants.ERR_NOT_AN_INTEGER);
            }
            totalSeconds += hourSeconds;
        }
        if (minutes != null && minutes > 0L) {
            Long minuteSeconds = TimeUtils.minutesToSeconds(minutes);
            if (minuteSeconds == null || Long.MAX_VALUE - totalSeconds < minuteSeconds) {
                return new TimeParseResult(0L, Constants.ERR_NOT_AN_INTEGER);
            }
            totalSeconds += minuteSeconds;
        }
        if (seconds != null && seconds > 0L) {
            if (Long.MAX_VALUE - totalSeconds < seconds) {
                return new TimeParseResult(0L, Constants.ERR_NOT_AN_INTEGER);
            }
            totalSeconds += seconds;
        }
        if (totalSeconds <= 0L) {
            return new TimeParseResult(0L, Constants.ERR_NOT_AN_INTEGER);
        }
        return new TimeParseResult(totalSeconds, null);
    }
}
