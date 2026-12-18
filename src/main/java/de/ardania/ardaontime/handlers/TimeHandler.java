package de.ardania.ardaontime.handlers;

import de.ardania.ardaontime.domain.ArgumentOutOfRangeException;
import de.ardania.ardaontime.domain.Constants;
import org.bukkit.plugin.java.JavaPlugin;

import javax.annotation.Nullable;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Date;
import java.util.Objects;
import java.util.UUID;

/**
 * Handles playtime unit conversions, display formatting, unit-suffixed duration parsing,
 * and active session time tracking.
 * <p>
 * Session tracking and asynchronous database flushing are implemented in a later commit.
 */
public class TimeHandler {

    private static final long SECONDS_PER_MINUTE = 60L;
    private static final long SECONDS_PER_HOUR = 3600L;
    private static final long SECONDS_PER_DAY = 86400L;
    private static final DateTimeFormatter JOIN_DATE_FORMATTER =
            DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm").withZone(ZoneId.systemDefault());

    /**
     * Parsed single duration token consisting of a lowercase unit ({@code d/h/m/s}) and non-negative magnitude.
     *
     * @param unit  duration unit character
     * @param value parsed non-negative magnitude
     */
    private record ParsedTimeToken(char unit, long value) {
    }

    /**
     * Creates a new {@link TimeHandler} scaffolding instance.
     *
     * @param databaseHandler persistence handler (must not be {@code null})
     * @throws NullPointerException if {@code databaseHandler} is {@code null}
     */
    public TimeHandler(DatabaseHandler databaseHandler) {
        Objects.requireNonNull(databaseHandler, "databaseHandler must not be null");
        // TODO: Store databaseHandler and initialize session state + async writer
    }

    /**
     * Extracts the whole-day component from a non-negative duration in seconds.
     *
     * @param seconds duration in seconds (must be {@code >= 0})
     * @return whole days
     * @throws ArgumentOutOfRangeException if {@code seconds} is negative
     */
    public static long secondsToDays(long seconds) {
        requireNonNegative(seconds, "seconds");
        return seconds / SECONDS_PER_DAY;
    }

    /**
     * Extracts the remaining whole-hour component ({@code 0..23}) after subtracting whole days.
     *
     * @param seconds duration in seconds (must be {@code >= 0})
     * @return remaining hours within the day
     * @throws ArgumentOutOfRangeException if {@code seconds} is negative
     */
    public static long secondsToHours(long seconds) {
        requireNonNegative(seconds, "seconds");
        return (seconds % SECONDS_PER_DAY) / SECONDS_PER_HOUR;
    }

    /**
     * Extracts the remaining whole-minute component ({@code 0..59}) after subtracting whole hours.
     *
     * @param seconds duration in seconds (must be {@code >= 0})
     * @return remaining minutes within the hour
     * @throws ArgumentOutOfRangeException if {@code seconds} is negative
     */
    public static long secondsToMinutes(long seconds) {
        requireNonNegative(seconds, "seconds");
        return (seconds % SECONDS_PER_HOUR) / SECONDS_PER_MINUTE;
    }

    /**
     * Converts whole days into seconds with strict bounds and overflow checking.
     *
     * @param days number of days (must be {@code >= 0})
     * @return equivalent duration in seconds
     * @throws ArgumentOutOfRangeException if {@code days} is negative or overflows {@code long}
     */
    public static long daysToSeconds(long days) {
        return multiplyChecked(days, SECONDS_PER_DAY, "days");
    }

    /**
     * Converts whole hours into seconds with strict bounds and overflow checking.
     *
     * @param hours number of hours (must be {@code >= 0})
     * @return equivalent duration in seconds
     * @throws ArgumentOutOfRangeException if {@code hours} is negative or overflows {@code long}
     */
    public static long hoursToSeconds(long hours) {
        return multiplyChecked(hours, SECONDS_PER_HOUR, "hours");
    }

    /**
     * Converts whole minutes into seconds with strict bounds and overflow checking.
     *
     * @param minutes number of minutes (must be {@code >= 0})
     * @return equivalent duration in seconds
     * @throws ArgumentOutOfRangeException if {@code minutes} is negative or overflows {@code long}
     */
    public static long minutesToSeconds(long minutes) {
        return multiplyChecked(minutes, SECONDS_PER_MINUTE, "minutes");
    }

    /**
     * Validates that {@code value} is non-negative before conversion or formatting.
     *
     * @param value     numeric value to validate
     * @param fieldName parameter name for diagnostics
     * @throws ArgumentOutOfRangeException if {@code value} is negative
     */
    private static void requireNonNegative(long value, String fieldName) {
        if (value < 0L) {
            throw new ArgumentOutOfRangeException(fieldName + " must not be negative: " + value);
        }
    }

    /**
     * Multiplies {@code value} by {@code factor} after verifying {@code value >= 0} and catching arithmetic overflow.
     *
     * @param value     non-negative unit count
     * @param factor    seconds per unit
     * @param fieldName unit name for diagnostic messages
     * @return equivalent duration in seconds
     * @throws ArgumentOutOfRangeException if {@code value} is negative or the product overflows {@code long}
     */
    private static long multiplyChecked(long value, long factor, String fieldName) {
        requireNonNegative(value, fieldName);
        try {
            return Math.multiplyExact(value, factor);
        } catch (ArithmeticException ex) {
            throw new ArgumentOutOfRangeException(fieldName + " overflows seconds range: " + value, ex);
        }
    }

    /**
     * Formats a non-negative duration in seconds into days, hours, and minutes using configured labels.
     *
     * @param totalSeconds total playtime in seconds (must be {@code >= 0})
     * @return human-readable duration string
     * @throws ArgumentOutOfRangeException if {@code totalSeconds} is negative
     */
    public static String formatPlaytime(long totalSeconds) {
        long days = secondsToDays(totalSeconds);
        long hours = secondsToHours(totalSeconds);
        long minutes = secondsToMinutes(totalSeconds);

        String daysLabel = ConfigHandler.getConfigMessage(Constants.DAYS, "Days");
        String hoursLabel = ConfigHandler.getConfigMessage(Constants.HOURS, "Hours");
        String minutesLabel = ConfigHandler.getConfigMessage(Constants.MINUTES, "Minutes");

        return days + " " + daysLabel + " " + hours + " " + hoursLabel + " " + minutes + " " + minutesLabel;
    }

    /**
     * Formats a join date or falls back to the configured unknown-date label when {@code joinDate} is {@code null}.
     *
     * @param joinDate first join timestamp, or {@code null}
     * @return formatted {@code dd.MM.yyyy HH:mm} string or configured fallback label
     */
    public static String formatJoinDate(@Nullable Date joinDate) {
        if (joinDate == null) {
            return ConfigHandler.getConfigMessage(Constants.UNKNOWN_JOIN_DATE, "Unknown");
        }
        return JOIN_DATE_FORMATTER.format(joinDate.toInstant());
    }

    /**
     * Returns the localized singular or plural seconds unit label for the given non-negative amount.
     *
     * @param seconds number of seconds (must be {@code >= 0})
     * @return localized unit label ({@code Second} for 0/1, {@code Seconds} for &gt; 1)
     * @throws ArgumentOutOfRangeException if {@code seconds} is negative
     */
    public static String getSecondsUnit(long seconds) {
        requireNonNegative(seconds, "seconds");
        return seconds > 1L
                ? ConfigHandler.getConfigMessage(Constants.SECONDS, "seconds")
                : ConfigHandler.getConfigMessage(Constants.SECOND, "second");
    }

    /**
     * Parses up to 4 unit-suffixed duration tokens (e.g. {@code "1d", "2h", "30m", "15s"}).
     * <p>
     * All tokens are validated before any multiplication is performed: bare numbers without a unit
     * suffix, negative or signed values, decimal numbers, duplicate units, zero totals, and overflows
     * are rejected deterministically.
     *
     * @param timeArgs slice containing only duration tokens (must contain 1 to 4 tokens)
     * @return strictly positive duration in seconds
     * @throws IllegalArgumentException    if {@code timeArgs} is {@code null} or empty
     * @throws ArgumentOutOfRangeException if more than 4 tokens are passed, or any token is null, malformed,
     *                                     missing a unit, negative, duplicated, sums to zero, or overflows {@code long}
     */
    public static long parseTimeArguments(@Nullable String[] timeArgs) {
        if (timeArgs == null || timeArgs.length == 0) {
            throw new IllegalArgumentException("Expected at least 1 time unit argument");
        }
        if (timeArgs.length > 4) {
            throw new ArgumentOutOfRangeException("Expected at most 4 time unit arguments, got " + timeArgs.length);
        }

        // Index order: 0 = days, 1 = hours, 2 = minutes, 3 = seconds
        long[] units = new long[4];
        boolean[] seen = new boolean[4];

        // Parse and validate every token first before running unit conversions at the end
        for (String rawToken : timeArgs) {
            ParsedTimeToken parsed = parseSingleToken(rawToken);
            int idx = unitIndex(parsed.unit());
            if (seen[idx]) {
                throw new ArgumentOutOfRangeException("Duplicate time unit: " + parsed.unit());
            }
            seen[idx] = true;
            units[idx] = parsed.value();
        }

        if (units[0] == 0L && units[1] == 0L && units[2] == 0L && units[3] == 0L) {
            throw new ArgumentOutOfRangeException("Total time must be greater than 0");
        }
        return computeTotalSeconds(units[0], units[1], units[2], units[3]);
    }

    /**
     * Maps a validated lowercase duration unit character ({@code d/h/m/s}) to its slot index.
     *
     * @param unit lowercase unit character
     * @return slot index in {@code [0, 3]}
     * @throws ArgumentOutOfRangeException if {@code unit} is unsupported
     */
    private static int unitIndex(char unit) {
        return switch (unit) {
            case 'd' -> 0;
            case 'h' -> 1;
            case 'm' -> 2;
            case 's' -> 3;
            default -> throw new ArgumentOutOfRangeException("Unknown time unit: " + unit);
        };
    }

    /**
     * Parses a single unit-suffixed duration token such as {@code "30m"} into its unit and magnitude.
     *
     * @param rawToken raw token from command input
     * @return validated {@link ParsedTimeToken}
     * @throws ArgumentOutOfRangeException if {@code rawToken} is null, too short, negative, non-digit,
     *                                     missing a supported unit ({@code d/h/m/s}), or overflows {@code long}
     */
    private static ParsedTimeToken parseSingleToken(@Nullable String rawToken) {
        if (rawToken == null) {
            throw new ArgumentOutOfRangeException("Time argument must not be null");
        }
        String token = rawToken.trim();
        if (token.length() < 2) {
            throw new ArgumentOutOfRangeException("Missing numeric value or unit in token: " + token);
        }

        char unit = Character.toLowerCase(token.charAt(token.length() - 1));
        if (unit != 'd' && unit != 'h' && unit != 'm' && unit != 's') {
            throw new ArgumentOutOfRangeException("Missing or invalid time unit in token: " + token);
        }

        String numberPart = token.substring(0, token.length() - 1);
        if (numberPart.startsWith("-")) {
            throw new ArgumentOutOfRangeException("Negative time value is not allowed: " + token);
        }
        // Reject signs (+5s), underscores, and non-ASCII digits strictly
        if (!isAllAsciiDigits(numberPart)) {
            throw new ArgumentOutOfRangeException("Invalid numeric value in time token: " + token);
        }

        try {
            return new ParsedTimeToken(unit, Long.parseLong(numberPart));
        } catch (NumberFormatException ex) {
            throw new ArgumentOutOfRangeException("Time token magnitude exceeds long bounds: " + token, ex);
        }
    }

    /**
     * Returns whether {@code text} is non-empty and contains only ASCII decimal digits ({@code '0'..'9'}).
     *
     * @param text numeric substring to inspect
     * @return {@code true} if every character is an ASCII digit
     */
    private static boolean isAllAsciiDigits(String text) {
        if (text.isEmpty()) {
            return false;
        }
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c < '0' || c > '9') {
                return false;
            }
        }
        return true;
    }

    /**
     * Converts validated day, hour, minute, and second counts into total seconds using overflow-checked math.
     *
     * @param days    non-negative days
     * @param hours   non-negative hours
     * @param minutes non-negative minutes
     * @param seconds non-negative seconds
     * @return summed total seconds
     * @throws ArgumentOutOfRangeException if any product or sum overflows {@code long}
     */
    private static long computeTotalSeconds(long days, long hours, long minutes, long seconds) {
        try {
            long totalSeconds = Math.addExact(daysToSeconds(days), hoursToSeconds(hours));
            totalSeconds = Math.addExact(totalSeconds, minutesToSeconds(minutes));
            return Math.addExact(totalSeconds, seconds);
        } catch (ArithmeticException ex) {
            throw new ArgumentOutOfRangeException("Total duration overflows long range", ex);
        }
    }

    /**
     * Registers a joining player in the session cache.
     *
     * @param uuid         player UUID
     * @param name         player name
     * @param firstPlayed  first join date, or {@code null}
     * @param initiallyAfk {@code true} if the player is AFK on join
     */
    public void handlePlayerJoin(UUID uuid, String name, @Nullable Date firstPlayed, boolean initiallyAfk) {
        // TODO: Track joining player in RAM cache and initialize database record asynchronously
    }

    /**
     * Pauses active session tracking when a player becomes AFK.
     *
     * @param uuid player UUID
     */
    public void handleAfkStart(UUID uuid) {
        // TODO: Accrue active seconds, clear active timestamp, and flush asynchronously
    }

    /**
     * Resumes active session tracking when a player leaves AFK state.
     *
     * @param uuid player UUID
     */
    public void handleAfkEnd(UUID uuid) {
        // TODO: Restore active timestamp in RAM cache
    }

    /**
     * Finalizes a disconnecting player's active session.
     *
     * @param uuid player UUID
     */
    public void handlePlayerQuit(UUID uuid) {
        // TODO: Accrue active seconds, mark player offline, and flush pending time asynchronously
    }

    /**
     * Flushes accrued seconds for a single player.
     *
     * @param uuid player UUID
     * @return number of persisted seconds
     */
    public long savePlayerTime(UUID uuid) {
        // TODO: Persist pending playtime for the given player
        return 0L;
    }

    /**
     * Flushes accrued playtime for all active players.
     */
    public void saveAllActivePlayers() {
        // TODO: Flush all pending session seconds in a database batch
    }

    /**
     * Flushes all pending seconds immediately.
     *
     * @return total number of persisted seconds
     */
    public long flushPendingNow() {
        // TODO: Accrue active intervals and persist batch via DatabaseHandler
        return 0L;
    }

    /**
     * Triggers an asynchronous flush of pending playtime.
     */
    public void triggerAsyncFlush() {
        // TODO: Queue flushPendingNow on background writer
    }

    /**
     * Submits a write operation to the background database writer.
     *
     * @param task write task to execute
     */
    public void submitWrite(Runnable task) {
        // TODO: Execute on single-threaded daemon DB writer once implemented
        if (task != null) {
            task.run();
        }
    }

    /**
     * Saves all pending playtime and clears in-memory session state.
     */
    public void saveAllAndClear() {
        // TODO: Stop auto-save, drain pending writes, and clear cache on disable
    }

    /**
     * Returns unsaved in-memory playtime seconds for the specified player.
     *
     * @param uuid player UUID
     * @return unsaved seconds
     */
    public long getUnsavedSeconds(UUID uuid) {
        // TODO: Sum pending, in-flight, and active elapsed seconds
        return 0L;
    }

    /**
     * Removes a player's tracking entry from the in-memory cache.
     *
     * @param uuid player UUID
     */
    public void resetCacheEntry(UUID uuid) {
        // TODO: Remove cached player state after /ontime clear
    }

    /**
     * Checks whether a player is currently tracked as online.
     *
     * @param uuid player UUID
     * @return {@code true} if tracked
     */
    public boolean isTracked(UUID uuid) {
        // TODO: Return tracked online state from session map
        return false;
    }

    /**
     * Returns the start timestamp of the player's current active interval.
     *
     * @param uuid player UUID
     * @return active interval start instant, or {@code null}
     */
    public @Nullable Instant getCachedTimestamp(UUID uuid) {
        // TODO: Return activeSince instant from session cache
        return null;
    }

    /**
     * Starts or restarts the periodic auto-save task.
     *
     * @param plugin owning plugin instance
     */
    public void startAutoSaveTask(JavaPlugin plugin) {
        // TODO: Schedule async repeating auto-save task from ConfigHandler
    }

    /**
     * Stops the periodic auto-save task if scheduled.
     */
    public void stopAutoSaveTask() {
        // TODO: Cancel active auto-save BukkitTask
    }
}
