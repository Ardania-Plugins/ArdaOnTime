package de.ardania.ardaontime.handlers;

import de.ardania.ardaontime.domain.Constants;
import org.bukkit.ChatColor;
import org.bukkit.configuration.file.FileConfiguration;

import static de.ardania.ardaontime.OnlineTimeTracker.PLUGIN;

/**
 * Provides centralized, null-safe access to plugin configuration values and translated messages.
 */
public class ConfigHandler {

    private static FileConfiguration config = null;

    /** Prevents instantiation of this static configuration utility. */
    private ConfigHandler() {
    }

    /**
     * Initializes the configuration handler with an explicit {@link FileConfiguration}.
     *
     * @param configuration configuration instance to read from
     */
    public static void init(FileConfiguration configuration) {
        config = configuration;
    }

    /**
     * Refreshes the cached configuration reference from {@code OnlineTimeTracker.PLUGIN}.
     */
    public static void refreshConfig() {
        if (PLUGIN != null) {
            config = PLUGIN.getConfig();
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
     * Reads a raw string value from the configuration, returning {@code ""} if missing.
     *
     * @param name configuration key
     * @return configured string or empty string
     */
    public static String getConfigText(String name) {
        return getConfigText(name, "");
    }

    /**
     * Reads a raw string value from the configuration with a fallback default.
     *
     * @param name         configuration key
     * @param defaultValue fallback value when missing or uninitialized
     * @return configured string or {@code defaultValue}
     */
    public static String getConfigText(String name, String defaultValue) {
        if (config == null) {
            return defaultValue;
        }
        String text = config.getString(name);
        return text == null ? defaultValue : text;
    }

    /**
     * Reads a message string and translates {@code &} color codes.
     *
     * @param name configuration key
     * @return color-translated message or empty string
     */
    public static String getConfigMessage(String name) {
        return getConfigMessage(name, "");
    }

    /**
     * Reads a message string with a fallback default and translates {@code &} color codes.
     *
     * @param name         configuration key
     * @param defaultValue fallback value when missing
     * @return color-translated message
     */
    public static String getConfigMessage(String name, String defaultValue) {
        String message = getConfigText(name, defaultValue);
        return translateColorCodes(message);
    }

    /**
     * Reads a message string, replaces {@code variable} with {@code replacement}, and translates color codes.
     *
     * @param name        configuration key
     * @param variable    placeholder token to replace
     * @param replacement replacement value
     * @return formatted and color-translated message
     */
    public static String getConfigMessage(String name, String variable, String replacement) {
        String message = getConfigText(name);
        return translateColorCodes(message.replace(variable, replacement));
    }

    /**
     * Translates alternate {@code &} color codes into Bukkit section-sign codes.
     *
     * @param message raw message text
     * @return colorized text
     */
    private static String translateColorCodes(String message) {
        return ChatColor.translateAlternateColorCodes('&', message);
    }

    /**
     * Reads a double value from configuration, returning {@code 0.0} if uninitialized.
     *
     * @param name configuration key
     * @return configured double value
     */
    public static double getConfigDouble(String name) {
        if (config == null) {
            return 0.0;
        }
        return config.getDouble(name);
    }

    /**
     * Reads a boolean value from configuration, defaulting to {@code false}.
     *
     * @param name configuration key
     * @return configured boolean value
     */
    public static boolean getConfigBoolean(String name) {
        return getConfigBoolean(name, false);
    }

    /**
     * Reads a boolean value from configuration with a fallback default.
     *
     * @param name         configuration key
     * @param defaultValue fallback value when missing
     * @return configured boolean value
     */
    public static boolean getConfigBoolean(String name, boolean defaultValue) {
        if (config == null) {
            return defaultValue;
        }
        return config.getBoolean(name, defaultValue);
    }

    /**
     * Reads an integer value from configuration, defaulting to {@code 0}.
     *
     * @param name configuration key
     * @return configured integer value
     */
    public static int getConfigInt(String name) {
        return getConfigInt(name, 0);
    }

    /**
     * Reads an integer value from configuration with a fallback default.
     *
     * @param name         configuration key
     * @param defaultValue fallback value when missing
     * @return configured integer value
     */
    public static int getConfigInt(String name, int defaultValue) {
        if (config == null) {
            return defaultValue;
        }
        return config.getInt(name, defaultValue);
    }

    /**
     * Reads a long integer value from configuration with a fallback default.
     *
     * @param name         configuration key
     * @param defaultValue fallback value when missing
     * @return configured long value
     */
    public static long getConfigLong(String name, long defaultValue) {
        if (config == null) {
            return defaultValue;
        }
        return config.getLong(name, defaultValue);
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
     * @return auto-save interval in minutes
     */
    public static int getAutoSavePeriodMinutes() {
        return Math.max(1, getConfigInt(Constants.AUTO_SAVE_PERIOD, 5));
    }

    /**
     * Returns the maximum number of entries displayed in {@code /ontime top}, at least 1.
     *
     * @return maximum leaderboard size
     */
    public static int getTopListMax() {
        return Math.max(1, getConfigInt(Constants.TOP_LIST_MAX, 10));
    }

    /**
     * Returns the configured MySQL/MariaDB host.
     *
     * @return database host (defaults to {@code 127.0.0.1})
     */
    public static String getMysqlHost() {
        return getConfigText(Constants.MYSQL_HOST, "127.0.0.1");
    }

    /**
     * Returns the configured MySQL/MariaDB port, falling back to {@code 3306} if blank.
     *
     * @return database port string
     */
    public static String getMysqlPort() {
        String port = getConfigText(Constants.MYSQL_PORT, "3306");
        return port.isBlank() ? "3306" : port;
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

    /**
     * Returns the maximum HikariCP connection pool size, clamped to {@code [1, 20]}.
     *
     * @return bounded maximum pool size
     */
    public static int getMysqlPoolMaxSize() {
        int value = getConfigInt(Constants.MYSQL_POOL_MAX_SIZE, 3);
        return Math.max(1, Math.min(20, value));
    }

    /**
     * Returns the minimum number of idle HikariCP connections, clamped to {@code [0, maxPoolSize]}.
     *
     * @return bounded minimum idle connection count
     */
    public static int getMysqlPoolMinIdle() {
        int maxSize = getMysqlPoolMaxSize();
        int value = getConfigInt(Constants.MYSQL_POOL_MIN_IDLE, 1);
        return Math.max(0, Math.min(maxSize, value));
    }

    /**
     * Returns the HikariCP connection timeout in milliseconds, at least {@code 1000ms}.
     *
     * @return connection timeout in milliseconds
     */
    public static long getMysqlPoolConnectionTimeoutMs() {
        return Math.max(1000L, getConfigLong(Constants.MYSQL_POOL_CONNECTION_TIMEOUT_MS, 3000L));
    }

    /**
     * Returns the JDBC socket read timeout in milliseconds, at least {@code 1000ms}.
     *
     * @return socket timeout in milliseconds
     */
    public static long getMysqlPoolSocketTimeoutMs() {
        return Math.max(1000L, getConfigLong(Constants.MYSQL_POOL_SOCKET_TIMEOUT_MS, 5000L));
    }

    /**
     * Returns the maximum lifetime of a pooled connection in milliseconds, at least {@code 30000ms}.
     *
     * @return maximum connection lifetime in milliseconds
     */
    public static long getMysqlPoolMaxLifetimeMs() {
        return Math.max(30000L, getConfigLong(Constants.MYSQL_POOL_MAX_LIFETIME_MS, 1800000L));
    }

    /**
     * Returns the HikariCP keepalive interval in milliseconds ({@code 0} disables keepalive).
     *
     * @return keepalive interval in milliseconds
     */
    public static long getMysqlPoolKeepaliveTimeMs() {
        return Math.max(0L, getConfigLong(Constants.MYSQL_POOL_KEEPALIVE_TIME_MS, 300000L));
    }
}
