package de.ardania.ardaontime.handlers;

import de.ardania.ardaontime.domain.Constants;
import org.bukkit.ChatColor;
import org.bukkit.configuration.file.FileConfiguration;

import javax.annotation.Nullable;

import static de.ardania.ardaontime.OnlineTimeTracker.PLUGIN;

/**
 * Provides centralized, validated access to {@code config.yml} settings and color-translated messages.
 * <p>
 * Returns safe defaults when the configuration is uninitialized or keys are null/blank,
 * and normalizes invalid numeric connection settings (such as malformed ports) to safe defaults.
 */
public class ConfigHandler {

    private static final int MIN_TCP_PORT = 1;
    private static final int MAX_TCP_PORT = 65535;
    private static final String DEFAULT_MYSQL_PORT = "3306";

    private static volatile @Nullable FileConfiguration config = null;

    /** Prevents instantiation of this static configuration utility. */
    private ConfigHandler() {
    }

    /**
     * Sets the active {@link FileConfiguration} used by all configuration lookups.
     *
     * @param configuration configuration instance to read from, or {@code null} to reset
     */
    public static void setConfig(@Nullable FileConfiguration configuration) {
        config = configuration;
    }

    /**
     * Refreshes the cached configuration reference from {@code OnlineTimeTracker.PLUGIN}
     * via {@link #setConfig(FileConfiguration)}.
     */
    public static void refreshConfig() {
        if (PLUGIN != null) {
            setConfig(PLUGIN.getConfig());
        }
    }

    /**
     * Reloads {@code config.yml} from disk and refreshes the cached configuration reference.
     */
    public static void reload() {
        if (PLUGIN != null) {
            PLUGIN.reloadConfig();
            refreshConfig();
        }
    }

    /**
     * Returns whether a requested configuration key is usable (non-null and non-blank).
     *
     * @param name configuration key to check
     * @return {@code true} if {@code name} is non-null and contains non-whitespace characters
     */
    private static boolean hasValidKey(@Nullable String name) {
        return name != null && !name.isBlank();
    }

    /**
     * Reads a raw string value from configuration, returning {@code ""} if missing, blank, or uninitialized.
     *
     * @param name configuration key
     * @return configured string or empty string
     */
    public static String getConfigText(@Nullable String name) {
        return getConfigText(name, "");
    }

    /**
     * Reads a raw string value from configuration with an explicit fallback default.
     *
     * @param name         configuration key
     * @param defaultValue fallback value returned when the key is invalid, missing, or config is uninitialized
     * @return configured string or {@code defaultValue}
     */
    public static String getConfigText(@Nullable String name, String defaultValue) {
        FileConfiguration current = config;
        if (!hasValidKey(name) || current == null) {
            return defaultValue;
        }
        String text = current.getString(name);
        return text == null ? defaultValue : text;
    }

    /**
     * Reads a message string and translates {@code &} color codes.
     *
     * @param name configuration key
     * @return color-translated message or empty string
     */
    public static String getConfigMessage(@Nullable String name) {
        return getConfigMessage(name, "");
    }

    /**
     * Reads a message string with a fallback default and translates {@code &} color codes.
     *
     * @param name         configuration key
     * @param defaultValue fallback value returned when the key is invalid or missing
     * @return color-translated message
     */
    public static String getConfigMessage(@Nullable String name, String defaultValue) {
        String message = getConfigText(name, defaultValue);
        return translateColorCodes(message);
    }

    /**
     * Reads a message string, replaces {@code variable} with {@code replacement}, and translates color codes.
     *
     * @param name        configuration key
     * @param variable    placeholder token to replace
     * @param replacement replacement value (treated as empty string if {@code null})
     * @return formatted and color-translated message
     */
    public static String getConfigMessage(@Nullable String name, @Nullable String variable, @Nullable String replacement) {
        if (!hasValidKey(name)) {
            return "";
        }
        String message = getConfigText(name);
        if (variable == null) {
            return translateColorCodes(message);
        }
        String safeReplacement = replacement == null ? "" : replacement;
        return translateColorCodes(message.replace(variable, safeReplacement));
    }

    /**
     * Translates alternate {@code &} color codes into Bukkit section-sign codes.
     *
     * @param message raw message text, or {@code null}
     * @return colorized text, or empty string if {@code message} is {@code null}
     */
    private static String translateColorCodes(@Nullable String message) {
        return message == null ? "" : ChatColor.translateAlternateColorCodes('&', message);
    }

    /**
     * Reads a double value from configuration, returning {@code 0.0} if uninitialized.
     *
     * @param name configuration key (must not be {@code null} or blank)
     * @return configured double value
     * @throws IllegalArgumentException if {@code name} is {@code null} or blank
     */
    public static double getConfigDouble(@Nullable String name) {
        FileConfiguration current = config;
        if (!hasValidKey(name) || current == null) {
            return 0.0;
        }
        return current.getDouble(name);
    }

    /**
     * Reads a boolean value from configuration, defaulting to {@code false}.
     *
     * @param name configuration key
     * @return configured boolean value
     */
    public static boolean getConfigBoolean(@Nullable String name) {
        return getConfigBoolean(name, false);
    }

    /**
     * Reads a boolean value from configuration with a fallback default.
     *
     * @param name         configuration key
     * @param defaultValue fallback value when invalid or missing
     * @return configured boolean value
     */
    public static boolean getConfigBoolean(@Nullable String name, boolean defaultValue) {
        FileConfiguration current = config;
        if (!hasValidKey(name) || current == null) {
            return defaultValue;
        }
        return current.getBoolean(name, defaultValue);
    }

    /**
     * Reads an integer value from configuration, defaulting to {@code 0}.
     *
     * @param name configuration key
     * @return configured integer value
     */
    public static int getConfigInt(@Nullable String name) {
        return getConfigInt(name, 0);
    }

    /**
     * Reads an integer value from configuration with a fallback default.
     *
     * @param name         configuration key
     * @param defaultValue fallback value when invalid or missing
     * @return configured integer value
     */
    public static int getConfigInt(@Nullable String name, int defaultValue) {
        FileConfiguration current = config;
        if (!hasValidKey(name) || current == null) {
            return defaultValue;
        }
        return current.getInt(name, defaultValue);
    }

    /**
     * Reads a long integer value from configuration with a fallback default.
     *
     * @param name         configuration key
     * @param defaultValue fallback value when invalid or missing
     * @return configured long value
     */
    public static long getConfigLong(@Nullable String name, long defaultValue) {
        FileConfiguration current = config;
        if (!hasValidKey(name) || current == null) {
            return defaultValue;
        }
        return current.getLong(name, defaultValue);
    }

    /**
     * Returns whether verbose debug logging is enabled.
     *
     * @return {@code true} if debug logging is enabled
     */
    public static boolean isDebugEnabled() {
        return getConfigBoolean(Constants.DEBUG, false);
    }

    /**
     * Returns whether AFK players should be excluded from playtime tracking.
     *
     * @return {@code true} if AFK checking is enabled
     */
    public static boolean isAfkPlayerCheckEnabled() {
        return getConfigBoolean(Constants.AFK_PLAYER_CHECK, true);
    }

    /**
     * Returns whether periodic background auto-saving is enabled.
     *
     * @return {@code true} if periodic auto-save is enabled
     */
    public static boolean isAutoSaveEnabled() {
        return getConfigBoolean(Constants.AUTO_SAVE, true);
    }

    /**
     * Returns the auto-save interval in minutes, clamped to at least 1 minute.
     *
     * @return positive auto-save interval in minutes
     */
    public static int getAutoSavePeriodMinutes() {
        return Math.max(1, getConfigInt(Constants.AUTO_SAVE_PERIOD, 5));
    }

    /**
     * Returns the maximum number of entries displayed in {@code /ontime top}, clamped to {@code [1, 1000]}.
     *
     * @return bounded maximum leaderboard size
     */
    public static int getTopListMax() {
        return Math.max(1, Math.min(1000, getConfigInt(Constants.TOP_LIST_MAX, 10)));
    }

    /**
     * Returns the maximum duration in years allowed per {@code /ontime add} command, clamped to {@code [1, 100]}.
     *
     * @return bounded maximum years per add operation
     */
    public static int getMaxAddYears() {
        return Math.max(1, Math.min(100, getConfigInt(Constants.MAX_ADD_YEARS, 1)));
    }

    /**
     * Returns the configured MySQL/MariaDB host, falling back to {@code 127.0.0.1} when blank.
     *
     * @return trimmed non-blank database host
     */
    public static String getMysqlHost() {
        String host = getConfigText(Constants.MYSQL_HOST, "127.0.0.1").trim();
        return host.isEmpty() ? "127.0.0.1" : host;
    }

    /**
     * Returns the configured MySQL/MariaDB TCP port validated into {@code [1, 65535]},
     * falling back to {@code 3306} with a warning if malformed or out of range.
     *
     * @return validated database port string
     */
    public static String getMysqlPort() {
        String rawPort = getConfigText(Constants.MYSQL_PORT, DEFAULT_MYSQL_PORT).trim();
        if (rawPort.isEmpty()) {
            return DEFAULT_MYSQL_PORT;
        }
        try {
            int parsedPort = Integer.parseInt(rawPort);
            if (parsedPort < MIN_TCP_PORT || parsedPort > MAX_TCP_PORT) {
                MessageHandler.getLogger().warning(
                        "Configured mysql.port '" + rawPort + "' is out of range [1..65535]; using 3306.");
                return DEFAULT_MYSQL_PORT;
            }
            return String.valueOf(parsedPort);
        } catch (NumberFormatException ex) {
            MessageHandler.getLogger().warning(
                    "Configured mysql.port '" + rawPort + "' is not a valid port number; using 3306.");
            return DEFAULT_MYSQL_PORT;
        }
    }

    /**
     * Returns the configured MySQL/MariaDB username.
     *
     * @return database user
     */
    public static String getMysqlUser() {
        return getConfigText(Constants.MYSQL_USER, "");
    }

    /**
     * Returns the configured MySQL/MariaDB password.
     *
     * @return database password
     */
    public static String getMysqlPassword() {
        return getConfigText(Constants.MYSQL_PASSWORD, "");
    }

    /**
     * Returns the configured MySQL/MariaDB database schema name.
     *
     * @return database name
     */
    public static String getMysqlDatabase() {
        return getConfigText(Constants.MYSQL_DATABASE, "");
    }

    /**
     * Returns the configured SQL table name, falling back to {@code ardaontime} if blank.
     *
     * @return trimmed table name
     */
    public static String getMysqlTable() {
        String table = getConfigText(Constants.MYSQL_TABLE, "ardaontime");
        return table.isBlank() ? "ardaontime" : table.trim();
    }
}
