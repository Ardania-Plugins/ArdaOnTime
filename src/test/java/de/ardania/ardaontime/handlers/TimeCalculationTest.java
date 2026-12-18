package de.ardania.ardaontime.handlers;

import de.ardania.ardaontime.commands.AddTimeCommand;
import de.ardania.ardaontime.commands.ReloadCommand;
import de.ardania.ardaontime.domain.Constants;
import de.ardania.ardaontime.domain.TimeRecord;
import de.ardania.ardaontime.handlers.TimeHandler.TimeParseResult;
import de.ardania.ardaontime.utils.PlayerNameUtils;
import de.ardania.ardaontime.utils.TimeUtils;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link TimeUtils} conversions, {@link TimeHandler} formatting and duration parsing,
 * {@link TimeRecord}, {@link ConfigHandler}, and implemented command-guard behavior.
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
        ConfigHandler.setConfig(config);
    }

    /** Verifies {@link TimeUtils} conversions and exception-free fallback values for negative or overflowing inputs. */
    @Test
    void timeConversionsWorkAndHandleInvalidInputsWithoutExceptions() {
        long total = 2L * 86400L + 5L * 3600L + 37L * 60L + 42L;
        assertEquals(2L, TimeUtils.secondsToDays(total));
        assertEquals(5L, TimeUtils.secondsToHours(total));
        assertEquals(37L, TimeUtils.secondsToMinutes(total));

        assertEquals(31_536_000L, TimeUtils.yearsToSeconds(1L));
        assertEquals(172800L, TimeUtils.daysToSeconds(2L));
        assertEquals(18000L, TimeUtils.hoursToSeconds(5L));
        assertEquals(2220L, TimeUtils.minutesToSeconds(37L));
        assertEquals("seconds", TimeHandler.getSecondsUnit(0L));
        assertEquals("second", TimeHandler.getSecondsUnit(1L));
        assertEquals("seconds", TimeHandler.getSecondsUnit(2L));
        assertEquals("seconds", TimeHandler.getSecondsUnit(null));
        assertEquals("seconds", TimeHandler.getSecondsUnit(-1L));
        assertEquals(Long.MAX_VALUE, TimeUtils.addSaturating(Long.MAX_VALUE - 5L, 10L));
        assertEquals(5L, TimeUtils.addSaturating(-3L, 5L));

        assertEquals(0L, TimeUtils.secondsToDays(-1L));
        assertEquals(0L, TimeUtils.secondsToHours(-10L));
        assertEquals(0L, TimeUtils.secondsToMinutes(-5L));
        assertNull(TimeUtils.yearsToSeconds(-1L));
        assertNull(TimeUtils.yearsToSeconds(Long.MAX_VALUE));
        assertNull(TimeUtils.daysToSeconds(-1L));
        assertNull(TimeUtils.hoursToSeconds(-1L));
        assertNull(TimeUtils.minutesToSeconds(-1L));
        assertNull(TimeUtils.daysToSeconds(Long.MAX_VALUE));
    }

    /** Verifies formatted playtime strings handle valid, zero, negative, and {@code null} durations. */
    @Test
    void formatPlaytimeFormatsDaysHoursMinutesAndHandlesNullOrNegative() {
        long seconds = 1L * 86400L + 3L * 3600L + 15L * 60L + 59L;
        assertEquals("1 Days 3 Hours 15 Minutes", TimeHandler.formatPlaytime(seconds));
        assertEquals("0 Days 0 Hours 0 Minutes", TimeHandler.formatPlaytime(null));
        assertEquals("0 Days 0 Hours 0 Minutes", TimeHandler.formatPlaytime(-1L));
    }

    /** Verifies join date formatting and {@code null} fallback handling. */
    @Test
    void formatJoinDateHandlesDateAndNull() {
        assertEquals("Unknown", TimeHandler.formatJoinDate(null));

        LocalDateTime ldt = LocalDateTime.of(2026, 12, 16, 9, 5);
        Date date = Date.from(ldt.atZone(ZoneId.systemDefault()).toInstant());
        assertEquals("16.12.2026 09:05", TimeHandler.formatJoinDate(date));
    }

    /** Verifies {@link TimeHandler#parseTime(String[])} sums valid unit tokens and returns structured errors cleanly. */
    @Test
    void parseTimeSupportsUnitTokensAndReportsInvalidInputsCleanly() {
        TimeParseResult single = TimeHandler.parseTime(new String[]{"3600s"});
        assertTrue(single.isValid());
        assertEquals(3600L, single.seconds());
        assertNull(single.errorConfigKey());

        TimeParseResult combined = TimeHandler.parseTime(new String[]{"1d", "2h", "30m", "15s"});
        assertTrue(combined.isValid());
        assertEquals(95415L, combined.seconds());

        assertEquals(3660L, TimeHandler.parseTime(new String[]{"1H", "1M"}).seconds());
        assertEquals(300L, TimeHandler.parseTime(new String[]{"0d", "5m"}).seconds());

        assertEquals(Constants.ERR_MISSING_ARGS, TimeHandler.parseTime(null).errorConfigKey());
        assertEquals(Constants.ERR_MISSING_ARGS, TimeHandler.parseTime(new String[]{}).errorConfigKey());

        String[][] invalidInputs = {
                {null},
                {"3600"},
                {"360s", "3600"},
                {"vv"},
                {"v"},
                {"0s"},
                {"-10s"},
                {"-0s"},
                {"+5s"},
                {"1.5h"},
                {"10x"},
                {"1h", "2h"},
                {"1d", "2h", "3m", "4s", "5s"},
                {"999999999999999d"}
        };
        for (String[] invalid : invalidInputs) {
            TimeParseResult result = TimeHandler.parseTime(invalid);
            assertFalse(result.isValid());
            assertEquals(Constants.ERR_NOT_AN_INTEGER, result.errorConfigKey());
        }
    }

    /** Verifies domain validation, config fallbacks, and clamped limits. */
    @Test
    void domainAndConfigValidationWorksSafely() {
        UUID id = UUID.randomUUID();
        assertThrows(NullPointerException.class, () -> new TimeRecord(null, "Steve", 10L, null));
        assertThrows(IllegalArgumentException.class, () -> new TimeRecord(id, "  ", 10L, null));
        assertThrows(IllegalArgumentException.class, () -> new TimeRecord(id, "Steve", -1L, null));

        assertEquals("", ConfigHandler.getConfigText(" "));
        assertEquals(5, ConfigHandler.getConfigInt(null, 5));

        YamlConfiguration portCfg = new YamlConfiguration();
        portCfg.set(Constants.MYSQL_PORT, "not-a-port");
        ConfigHandler.setConfig(portCfg);
        assertEquals("3306", ConfigHandler.getMysqlPort());

        portCfg.set(Constants.MYSQL_PORT, "99999");
        assertEquals("3306", ConfigHandler.getMysqlPort());

        portCfg.set(Constants.TOP_LIST_MAX, 0);
        assertEquals(1, ConfigHandler.getTopListMax());

        portCfg.set(Constants.TOP_LIST_MAX, 50000);
        assertEquals(1000, ConfigHandler.getTopListMax());

        assertEquals(1, ConfigHandler.getMaxAddYears());
        portCfg.set(Constants.MAX_ADD_YEARS, 0);
        assertEquals(1, ConfigHandler.getMaxAddYears());
        portCfg.set(Constants.MAX_ADD_YEARS, 500);
        assertEquals(100, ConfigHandler.getMaxAddYears());
    }

    /** Verifies implemented {@link AddTimeCommand} maxAddYears guard and null-dependency constructor guard. */
    @Test
    void addTimeCommandEnforcesMaxAddYearsLimit() {
        assertThrows(NullPointerException.class, () -> new ReloadCommand(null));

        de.ardania.ardaontime.OnlineTimeTracker pluginMock = Mockito.mock(de.ardania.ardaontime.OnlineTimeTracker.class);
        DatabaseHandler dbStub = new DatabaseHandler();
        TimeHandler timeStub = new TimeHandler(dbStub);
        CommandSender opSender = Mockito.mock(CommandSender.class);
        when(opSender.isOp()).thenReturn(true);

        AddTimeCommand addCmd = new AddTimeCommand(pluginMock, dbStub, timeStub);
        addCmd.execute(opSender, new String[]{"add", "Steve", "366d"});
        verify(opSender).sendMessage(contains(Constants.ERR_AMOUNT_HIGHER_THAN_MAX_ADD));
    }

    /** Verifies {@link PlayerNameUtils#sanitizePlayerName} accepts Java/Bedrock names and rejects invalid input. */
    @Test
    void sanitizePlayerNameAcceptsJavaAndBedrockAndRejectsInvalid() {
        assertEquals("Steve", PlayerNameUtils.sanitizePlayerName("Steve"));
        assertEquals("Player_123", PlayerNameUtils.sanitizePlayerName("Player_123"));
        assertEquals(".Walli86", PlayerNameUtils.sanitizePlayerName(".Walli86"));
        assertEquals(".Yasmin_5376", PlayerNameUtils.sanitizePlayerName(".Yasmin_5376"));
        assertEquals(".MyNameIsJan1184", PlayerNameUtils.sanitizePlayerName(".MyNameIsJan1184"));
        assertEquals(".BigDave1909", PlayerNameUtils.sanitizePlayerName(" .BigDave1909 "));

        assertNull(PlayerNameUtils.sanitizePlayerName(null));
        assertNull(PlayerNameUtils.sanitizePlayerName(""));
        assertNull(PlayerNameUtils.sanitizePlayerName("   "));
        assertNull(PlayerNameUtils.sanitizePlayerName("."));
        assertNull(PlayerNameUtils.sanitizePlayerName("..Walli86"));
        assertNull(PlayerNameUtils.sanitizePlayerName("Walli.86"));
        assertNull(PlayerNameUtils.sanitizePlayerName("Steve; DROP TABLE"));
        assertNull(PlayerNameUtils.sanitizePlayerName("' OR 1=1"));
        assertNull(PlayerNameUtils.sanitizePlayerName("foo%bar"));
        assertNull(PlayerNameUtils.sanitizePlayerName("TooLongPlayerName123"));
    }
}
