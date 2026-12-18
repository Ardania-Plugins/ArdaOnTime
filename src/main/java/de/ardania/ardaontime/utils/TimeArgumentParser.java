package de.ardania.ardaontime.utils;

import de.ardania.ardaontime.domain.ArgumentOutOfRangeException;
import de.ardania.ardaontime.domain.Constants;
import de.ardania.ardaontime.handlers.TimeHandler;

import javax.annotation.Nullable;
import java.util.Objects;

/**
 * Utility adapter that parses command-line duration arguments by invoking
 * {@link TimeHandler#parseTimeArguments(String[])} inside a {@code try/catch} block
 * and returning a structured {@link TimeParseResult} containing either the validated
 * positive seconds or the corresponding localized error key and diagnostic detail.
 */
public final class TimeArgumentParser {

    /**
     * Immutable outcome of parsing duration command arguments.
     *
     * @param seconds        parsed positive seconds when valid, otherwise {@code 0L}
     * @param errorConfigKey configuration key of the localized error message when invalid, otherwise {@code null}
     * @param errorDetail    diagnostic explanation of why parsing failed, or {@code null} when valid
     */
    public record TimeParseResult(long seconds, @Nullable String errorConfigKey, @Nullable String errorDetail) {

        /**
         * Returns whether parsing succeeded with a strictly positive duration and no error key.
         *
         * @return {@code true} if parsing succeeded
         */
        public boolean isValid() {
            return errorConfigKey == null && seconds > 0L;
        }

        /**
         * Creates a successful parse result for a strictly positive duration.
         *
         * @param seconds positive duration in seconds
         * @return valid {@link TimeParseResult}
         * @throws ArgumentOutOfRangeException if {@code seconds <= 0}
         */
        public static TimeParseResult success(long seconds) {
            if (seconds <= 0L) {
                throw new ArgumentOutOfRangeException("Parsed duration must be positive: " + seconds);
            }
            return new TimeParseResult(seconds, null, null);
        }

        /**
         * Creates a failed parse result carrying a non-null error config key and diagnostic reason.
         *
         * @param errorConfigKey configuration key for the error message (must not be {@code null})
         * @param errorDetail    diagnostic detail from the caught exception, or {@code null}
         * @return invalid {@link TimeParseResult}
         * @throws NullPointerException if {@code errorConfigKey} is {@code null}
         */
        public static TimeParseResult error(String errorConfigKey, @Nullable String errorDetail) {
            return new TimeParseResult(
                    0L,
                    Objects.requireNonNull(errorConfigKey, "errorConfigKey must not be null"),
                    errorDetail
            );
        }
    }

    /** Prevents instantiation of this parser utility. */
    private TimeArgumentParser() {
    }

    /**
     * Parses duration tokens (e.g. {@code ["1d", "2h", "30m", "15s"]}) via
     * {@link TimeHandler#parseTimeArguments(String[])} and maps validation exceptions into a
     * structured {@link TimeParseResult} so callers decide how to report errors.
     *
     * @param timeArgs slice containing only duration tokens (or {@code null}/empty)
     * @return {@link TimeParseResult} holding parsed positive seconds or localized error key and detail
     */
    public static TimeParseResult parse(@Nullable String[] timeArgs) {
        try {
            long seconds = TimeHandler.parseTimeArguments(timeArgs);
            return TimeParseResult.success(seconds);
        } catch (ArgumentOutOfRangeException ex) {
            return TimeParseResult.error(Constants.ERR_NOT_AN_INTEGER, ex.getMessage());
        } catch (IllegalArgumentException ex) {
            return TimeParseResult.error(Constants.ERR_MISSING_ARGS, ex.getMessage());
        }
    }
}
