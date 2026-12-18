package de.ardania.ardaontime.handlers;

import de.ardania.ardaontime.domain.ArgumentOutOfRangeException;
import de.ardania.ardaontime.domain.Constants;
import de.ardania.ardaontime.domain.DatabaseException;
import de.ardania.ardaontime.domain.TimeRecord;
import de.ardania.ardaontime.utils.TimeArgumentParser;
import de.ardania.ardaontime.utils.TimeArgumentParser.TimeParseResult;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for {@link TimeHandler} conversions, strict negative/overflow checks, formatting,
 * duration parsing, {@link TimeArgumentParser}, {@link TimeRecord}, {@link ConfigHandler}, and {@link DatabaseException}.
 */
class TimeCalculationTest {

    /**
     * Initializes an in-memory YAML configuration with English unit labels before each test.
     */
    @BeforeEach
    void setUp() {
        YamlConfiguration config = new YamlConfiguration();
        config.set(Constants.DAYS, "Days");
        config.set(Constants.HOURS, "Hours");
        config.set(Constants.MINUTES, "Minutes");
        config.set(Constants.SECONDS, "seconds");
        config.set(Constants.SECOND, "second");
        config.set(Constants.UNKNOWN_JOIN_DATE, "Unknown");
        ConfigHandler.init(config);
    }

    /** Verifies conversions between seconds and days/hours/minutes, and negative rejection. */
    @Test
    void timeConversionsWorkAndRejectNegativesOrOverflows() {
        long total = 2L * 86400L + 5L * 3600L + 37L * 60L + 42L;
        assertEquals(2L, TimeHandler.secondsToDays(total));
        assertEquals(5L, TimeHandler.secondsToHours(total));
        assertEquals(37L, TimeHandler.secondsToMinutes(total));

        assertEquals(172800L, TimeHandler.daysToSeconds(2L));
        assertEquals(18000L, TimeHandler.hoursToSeconds(5L));
        assertEquals(2220L, TimeHandler.minutesToSeconds(37L));
        assertEquals("second", TimeHandler.getSecondsUnit(1L));
        assertEquals("seconds", TimeHandler.getSecondsUnit(2L));

        assertThrows(ArgumentOutOfRangeException.class, () -> TimeHandler.secondsToDays(-1L));
        assertThrows(ArgumentOutOfRangeException.class, () -> TimeHandler.secondsToHours(-10L));
        assertThrows(ArgumentOutOfRangeException.class, () -> TimeHandler.secondsToMinutes(-5L));
        assertThrows(ArgumentOutOfRangeException.class, () -> TimeHandler.daysToSeconds(-1L));
        assertThrows(ArgumentOutOfRangeException.class, () -> TimeHandler.hoursToSeconds(-1L));
        assertThrows(ArgumentOutOfRangeException.class, () -> TimeHandler.minutesToSeconds(-1L));
        assertThrows(ArgumentOutOfRangeException.class, () -> TimeHandler.formatPlaytime(-1L));
        assertThrows(ArgumentOutOfRangeException.class, () -> TimeHandler.getSecondsUnit(-1L));
        assertThrows(ArgumentOutOfRangeException.class, () -> TimeHandler.daysToSeconds(Long.MAX_VALUE));
    }

    /** Verifies formatted playtime strings use configured day, hour, and minute labels. */
    @Test
    void formatPlaytimeFormatsDaysHoursMinutes() {
        long seconds = 1L * 86400L + 3L * 3600L + 15L * 60L + 59L;
        assertEquals("1 Days 3 Hours 15 Minutes", TimeHandler.formatPlaytime(seconds));
    }

    /** Verifies join date formatting and {@code null} fallback handling. */
    @Test
    void formatJoinDateHandlesDateAndNull() {
        assertEquals("Unknown", TimeHandler.formatJoinDate(null));

        LocalDateTime ldt = LocalDateTime.of(2026, 12, 16, 9, 5);
        Date date = Date.from(ldt.atZone(ZoneId.systemDefault()).toInstant());
        assertEquals("16.12.2026 09:05", TimeHandler.formatJoinDate(date));
    }

    /** Verifies valid case-insensitive unit tokens ({@code d/h/m/s}) are summed accurately. */
    @Test
    void parseTimeArgumentsSupportsUnitTokens() {
        assertEquals(3600L, TimeHandler.parseTimeArguments(new String[]{"3600s"}));
        assertEquals(95415L, TimeHandler.parseTimeArguments(new String[]{"1d", "2h", "30m", "15s"}));
        assertEquals(3660L, TimeHandler.parseTimeArguments(new String[]{"1H", "1M"}));
        assertEquals(300L, TimeHandler.parseTimeArguments(new String[]{"0d", "5m"}));
    }

    /** Verifies missing/null arrays, unitless numbers, invalid formats, negatives, duplicates, and overflows throw exact exceptions. */
    @Test
    void parseTimeArgumentsRejectsInvalidInputsWithProperExceptions() {
        assertThrows(IllegalArgumentException.class, () -> TimeHandler.parseTimeArguments(null));
        assertThrows(IllegalArgumentException.class, () -> TimeHandler.parseTimeArguments(new String[]{}));
        assertThrows(ArgumentOutOfRangeException.class, () -> TimeHandler.parseTimeArguments(new String[]{null}));
        assertThrows(ArgumentOutOfRangeException.class, () -> TimeHandler.parseTimeArguments(new String[]{"3600"}));
        assertThrows(ArgumentOutOfRangeException.class, () -> TimeHandler.parseTimeArguments(new String[]{"360s", "3600"}));
        assertThrows(ArgumentOutOfRangeException.class, () -> TimeHandler.parseTimeArguments(new String[]{"vv"}));
        assertThrows(ArgumentOutOfRangeException.class, () -> TimeHandler.parseTimeArguments(new String[]{"v"}));
        assertThrows(ArgumentOutOfRangeException.class, () -> TimeHandler.parseTimeArguments(new String[]{"0s"}));
        assertThrows(ArgumentOutOfRangeException.class, () -> TimeHandler.parseTimeArguments(new String[]{"-10s"}));
        assertThrows(ArgumentOutOfRangeException.class, () -> TimeHandler.parseTimeArguments(new String[]{"-0s"}));
        assertThrows(ArgumentOutOfRangeException.class, () -> TimeHandler.parseTimeArguments(new String[]{"+5s"}));
        assertThrows(ArgumentOutOfRangeException.class, () -> TimeHandler.parseTimeArguments(new String[]{"1.5h"}));
        assertThrows(ArgumentOutOfRangeException.class, () -> TimeHandler.parseTimeArguments(new String[]{"10x"}));
        assertThrows(ArgumentOutOfRangeException.class, () -> TimeHandler.parseTimeArguments(new String[]{"1h", "2h"}));
        assertThrows(ArgumentOutOfRangeException.class,
                () -> TimeHandler.parseTimeArguments(new String[]{"1d", "2h", "3m", "4s", "5s"}));
        assertThrows(ArgumentOutOfRangeException.class,
                () -> TimeHandler.parseTimeArguments(new String[]{"999999999999999d"}));
    }

    /** Verifies {@link TimeArgumentParser} returns parsed seconds or structured error key and detail. */
    @Test
    void timeArgumentParserReturnsResultOrStructuredError() {
        TimeParseResult valid = TimeArgumentParser.parse(new String[]{"1h", "30m"});
        assertTrue(valid.isValid());
        assertEquals(5400L, valid.seconds());

        TimeParseResult missing = TimeArgumentParser.parse(new String[]{});
        assertFalse(missing.isValid());
        assertEquals(Constants.ERR_MISSING_ARGS, missing.errorConfigKey());
        assertNotNull(missing.errorDetail());

        TimeParseResult invalid = TimeArgumentParser.parse(new String[]{"3600"});
        assertFalse(invalid.isValid());
        assertEquals(Constants.ERR_NOT_AN_INTEGER, invalid.errorConfigKey());
        assertNotNull(invalid.errorDetail());

        assertThrows(ArgumentOutOfRangeException.class, () -> TimeParseResult.success(0L));
    }

    /** Verifies domain and config input guards throw appropriate exceptions or normalize safely. */
    @Test
    void domainAndConfigValidationThrowsExpectedExceptions() {
        UUID id = UUID.randomUUID();
        assertThrows(NullPointerException.class, () -> new TimeRecord(null, "Steve", 10L, null));
        assertThrows(IllegalArgumentException.class, () -> new TimeRecord(id, "  ", 10L, null));
        assertThrows(ArgumentOutOfRangeException.class, () -> new TimeRecord(id, "Steve", -1L, null));

        assertThrows(IllegalArgumentException.class, () -> ConfigHandler.getConfigText(" "));
        assertThrows(IllegalArgumentException.class, () -> ConfigHandler.getConfigInt(null, 5));

        YamlConfiguration portCfg = new YamlConfiguration();
        portCfg.set(Constants.MYSQL_PORT, "not-a-port");
        ConfigHandler.init(portCfg);
        assertEquals("3306", ConfigHandler.getMysqlPort());

        portCfg.set(Constants.MYSQL_PORT, "99999");
        assertEquals("3306", ConfigHandler.getMysqlPort());

        DatabaseException dbEx = new DatabaseException(DatabaseException.ErrorType.CONNECTION_UNAVAILABLE, "offline");
        assertEquals(Constants.ERR_NO_CONNECTION_TO_SQL, dbEx.toErrorConfigKey());
    }
}
