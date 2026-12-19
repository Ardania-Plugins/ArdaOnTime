package de.ardania.ardaontime.utils;

import de.ardania.ardaontime.domain.Constants;
import de.ardania.ardaontime.domain.TimeUnit;

/**
 * Parses unit-suffixed command-line duration arguments (e.g. {@code "1d", "2h", "30m", "15s"})
 * into a {@link TimeParseResult} without exception-based control flow.
 * <p>
 */
public class TimeArgumentParser {
    /**
     * Immutable outcome of parsing command-line duration arguments.
     *
     * @param seconds parsed positive seconds when valid, otherwise {@code 0L}
     * @param errorConfigKey configuration key of the localized error message when invalid, otherwise {@code null}
     */
    public record TimeParseResult(long seconds, String errorConfigKey) {

        /**
         * Returns whether parsing succeeded with a strictly positive duration and no error key.
         *
         * @return {@code true} if parsing succeeded
         */
        public boolean hasError() {
            return errorConfigKey != null;
        }
    }

    /**
     * Parsed single duration token consisting of a lowercase unit suffix ({@code d/h/m/s})
     * and non-negative magnitude.
     *
     * @param value parsed non-negative magnitude
     * @param unit lowercase unit suffix ({@code d}, {@code h}, {@code m}, or {@code s})
     */
    private record ParsedTimeToken(long value, TimeUnit unit) {
    }

    /** Prevents instantiation of this parser utility. */
    private TimeArgumentParser() {
    }

    /**
     * Parses up to 4 unique unit-suffixed duration tokens (e.g. {@code ["1d", "2h", "30m", "15s"]})
     *
     * @param timeArgs slice containing only duration tokens, or {@code null}/empty
     * @return {@link TimeParseResult} with parsed positive seconds or localized error config key
     */
    public static TimeParseResult parse(String[] timeArgs) {
        if (timeArgs == null || timeArgs.length == 0) {
            return new TimeParseResult(0L, Constants.ERR_MISSING_ARGS);
        }
        if (timeArgs.length > 4) {
            // TODO: New config value that says that this is the wrong number of parameters
            return new TimeParseResult(0L, Constants.ERR_INVALID_COMMAND);
        }

        Long days = null;
        Long hours = null;
        Long minutes = null;
        Long seconds = null;

        for (String rawToken : timeArgs) {
            ParsedTimeToken token = parseSingleToken(rawToken);
            if (token == null) {
                return new TimeParseResult(0L, Constants.ERR_NOT_AN_INTEGER);
            }
            switch (token.unit()) {
                case DAYS -> {
                    if (days != null) {
                        // TODO: New config value that says that this is a wrong parameter and NOT "not an integer"
                        return new TimeParseResult(0L, Constants.ERR_INVALID_COMMAND);
                    }
                    if (token.value() <= 0L) {
                        return new TimeParseResult(0L, Constants.ERR_INVALID_COMMAND);
                    }
                    days = token.value();
                }
                case HOURS -> {
                    if (hours != null) {
                        return new TimeParseResult(0L, Constants.ERR_INVALID_COMMAND);
                    }
                    if (token.value() <= 0L) {
                        return new TimeParseResult(0L, Constants.ERR_INVALID_COMMAND);
                    }
                    hours = token.value();
                }
                case MINUTES -> {
                    if (minutes != null) {
                        return new TimeParseResult(0L, Constants.ERR_INVALID_COMMAND);
                    }
                    if (token.value() <= 0L) {
                        return new TimeParseResult(0L, Constants.ERR_INVALID_COMMAND);
                    }
                    minutes = token.value();
                }
                case SECONDS -> {
                    if (seconds != null) {
                        return new TimeParseResult(0L, Constants.ERR_INVALID_COMMAND);
                    }
                    if (token.value() <= 0L) {
                        return new TimeParseResult(0L, Constants.ERR_INVALID_COMMAND);
                    }
                    seconds = token.value();
                }
                default -> {
                    return new TimeParseResult(0L, Constants.ERR_INVALID_COMMAND);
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
    private static ParsedTimeToken parseSingleToken(String rawToken) {

        if (rawToken == null || rawToken.isEmpty()) {
            return null;
        }

        String token = rawToken.trim();
        if (token.length() < 2) {
            return null;
        }

        char unit = Character.toLowerCase(token.charAt(token.length() - 1));
        TimeUnit timeUnit = switch (unit) {
            case 'd' -> TimeUnit.DAYS;
            case 'h' -> TimeUnit.HOURS;
            case 'm' -> TimeUnit.MINUTES;
            case 's' -> TimeUnit.SECONDS;
            default -> TimeUnit.ERROR;
        };

        if (timeUnit == TimeUnit.ERROR) {
            return null;
        }

        String numberPart = token.substring(0, token.length() - 1);
        long value;
        try {
            value = Long.parseLong(numberPart);
        } catch (NumberFormatException e) {
            return null;
        }
        return new ParsedTimeToken(value, timeUnit);
    }

    /**
     * Combines optional non-negative day, hour, minute, and second components into total seconds
     * via {@link TimeUtils} with overflow checking.
     *
     * @param days optional days component
     * @param hours optional hours component
     * @param minutes optional minutes component
     * @param seconds optional seconds component
     * @return {@link TimeParseResult} containing strictly positive seconds or error key
     */
    private static TimeParseResult computeTotalSeconds(Long days, Long hours, Long minutes, Long seconds) {
        long totalSeconds = 0L;
        // TODO: Correct error message
        if (seconds != null) {
            if(seconds <= 0L) {
                return new TimeParseResult(0L, Constants.ERR_NOT_AN_INTEGER);
            }
            totalSeconds = Math.addExact(totalSeconds, seconds);
        }

        if (minutes != null) {
            if(minutes <= 0L) {
                return new TimeParseResult(0L, Constants.ERR_NOT_AN_INTEGER);
            }
            long minuteSeconds = TimeUtils.minutesToSeconds(minutes);
            totalSeconds = Math.addExact(totalSeconds, minuteSeconds);
        }

        if (hours != null) {
            if(hours <= 0L) {
                return new TimeParseResult(0L, Constants.ERR_NOT_AN_INTEGER);
            }
            long hourSeconds = TimeUtils.hoursToSeconds(hours);
            totalSeconds = Math.addExact(totalSeconds, hourSeconds);
        }

        if (days != null) {
            if(days <= 0L) {
                return new TimeParseResult(0L, Constants.ERR_NOT_AN_INTEGER);
            }
            long daySeconds = TimeUtils.daysToSeconds(days);
            totalSeconds = Math.addExact(totalSeconds, daySeconds);
        }

        if (totalSeconds <= 0L) {
            return new TimeParseResult(0L, Constants.ERR_NOT_AN_INTEGER);
        }

        return new TimeParseResult(totalSeconds, null);
    }
}
