package de.ardania.ardaontime.handlers;

import de.ardania.ardaontime.domain.Constants;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Unit tests for {@link MessageHandler} time conversions, formatting, and argument parsing.
 */
class MessageHandlerTest {

    /**
     * Initializes an in-memory YAML configuration with English unit labels before each test.
     */
    @BeforeEach
    void setUp() {
        YamlConfiguration config = new YamlConfiguration();
        config.set(Constants.DAYS, "Days");
        config.set(Constants.HOURS, "Hours");
        config.set(Constants.MINUTES, "Minutes");
        config.set(Constants.UNKNOWN_JOIN_DATE, "Unknown");
        ConfigHandler.init(config);
    }

    /** Verifies conversions between seconds and days/hours/minutes, including negative clamping. */
    @Test
    void timeConversionsWorkAsExpected() {
        long total = 2L * 86400L + 5L * 3600L + 37L * 60L + 42L;
        assertEquals(2L, MessageHandler.secondsToDays(total));
        assertEquals(5L, MessageHandler.secondsToHours(total));
        assertEquals(37L, MessageHandler.secondsToMinutes(total));

        assertEquals(172800L, MessageHandler.daysToSeconds(2L));
        assertEquals(18000L, MessageHandler.hoursToSeconds(5L));
        assertEquals(2220L, MessageHandler.minutesToSeconds(37L));

        assertEquals(0L, MessageHandler.secondsToDays(-10L));
        assertEquals(0L, MessageHandler.secondsToHours(-10L));
        assertEquals(0L, MessageHandler.secondsToMinutes(-10L));
    }

    /** Verifies formatted playtime strings use configured day, hour, and minute labels. */
    @Test
    void formatPlaytimeFormatsDaysHoursMinutes() {
        long seconds = 1L * 86400L + 3L * 3600L + 15L * 60L + 59L;
        assertEquals("1 Days 3 Hours 15 Minutes", MessageHandler.formatPlaytime(seconds));
    }

    /** Verifies join date formatting and {@code null} fallback handling. */
    @Test
    void formatJoinDateHandlesDateAndNull() {
        assertEquals("Unknown", MessageHandler.formatJoinDate(null));

        LocalDateTime ldt = LocalDateTime.of(2026, 12, 16, 9, 5);
        Date date = Date.from(ldt.atZone(ZoneId.systemDefault()).toInstant());
        assertEquals("16.12.2026 09:05", MessageHandler.formatJoinDate(date));
    }

    /** Verifies parsing of plain seconds and case-insensitive unit tokens ({@code d/h/m/s}). */
    @Test
    void parseTimeArgumentsSupportsPlainSecondsAndUnitTokens() {
        assertEquals(3600L, MessageHandler.parseTimeArguments(new String[]{"add", "Steve", "3600"}, 2));
        assertEquals(95415L, MessageHandler.parseTimeArguments(new String[]{"add", "Steve", "1d", "2h", "30m", "15s"}, 2));
        assertEquals(3660L, MessageHandler.parseTimeArguments(new String[]{"remove", "Steve", "1H", "1M"}, 2));
    }

    /** Verifies invalid, zero, negative, duplicated, and unknown-unit duration inputs throw expected exceptions. */
    @Test
    void parseTimeArgumentsRejectsInvalidInputs() {
        assertThrows(NumberFormatException.class,
                () -> MessageHandler.parseTimeArguments(new String[]{"add", "Steve", "0"}, 2));
        assertThrows(NumberFormatException.class,
                () -> MessageHandler.parseTimeArguments(new String[]{"add", "Steve", "-10"}, 2));
        assertThrows(NumberFormatException.class,
                () -> MessageHandler.parseTimeArguments(new String[]{"add", "Steve", "0s"}, 2));
        assertThrows(NumberFormatException.class,
                () -> MessageHandler.parseTimeArguments(new String[]{"add", "Steve", "-5m"}, 2));
        assertThrows(NumberFormatException.class,
                () -> MessageHandler.parseTimeArguments(new String[]{"add", "Steve", "abcm"}, 2));

        assertThrows(IllegalArgumentException.class,
                () -> MessageHandler.parseTimeArguments(new String[]{"add", "Steve"}, 2));
        assertThrows(IllegalArgumentException.class,
                () -> MessageHandler.parseTimeArguments(new String[]{"add", "Steve", "abc"}, 2));
        assertThrows(IllegalArgumentException.class,
                () -> MessageHandler.parseTimeArguments(new String[]{"add", "Steve", "10x"}, 2));
        assertThrows(IllegalArgumentException.class,
                () -> MessageHandler.parseTimeArguments(new String[]{"add", "Steve", "1h", "2h"}, 2));
        assertThrows(IllegalArgumentException.class,
                () -> MessageHandler.parseTimeArguments(new String[]{"add", "Steve", "1d", "2h", "3m", "4s", "5s"}, 2));
    }
}
