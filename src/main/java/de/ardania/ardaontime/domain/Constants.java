package de.ardania.ardaontime.domain;

/**
 * Configuration key constants corresponding to {@code config.yml}.
 */
public final class Constants {

    /** Prevents instantiation of this constants holder. */
    private Constants() {
    }

    // General behavior settings
    /** Config key enabling verbose debug logging. */
    public static final String DEBUG = "debug";
    /** Config key enabling EssentialsX AFK exclusion from playtime. */
    public static final String AFK_PLAYER_CHECK = "afkPlayerCheck";
    /** Config key toggling periodic background auto-saves. */
    public static final String AUTO_SAVE = "autoSave";
    /** Config key specifying the auto-save interval in minutes. */
    public static final String AUTO_SAVE_PERIOD = "autoSavePeriod";
    /** Config key defining the maximum number of entries in {@code /ontime top}. */
    public static final String TOP_LIST_MAX = "topListMax";

    // MySQL / MariaDB connection settings
    /** Config key for the database host. */
    public static final String MYSQL_HOST = "mysql.host";
    /** Config key for the database port. */
    public static final String MYSQL_PORT = "mysql.port";
    /** Config key for the database user name. */
    public static final String MYSQL_USER = "mysql.user";
    /** Config key for the playtime SQL table name. */
    public static final String MYSQL_TABLE = "mysql.table";
    /** Config key for the database password. */
    public static final String MYSQL_PASSWORD = "mysql.password";
    /** Config key for the target database schema name. */
    public static final String MYSQL_DATABASE = "mysql.database";
    /** Config key for the maximum HikariCP pool size. */
    public static final String MYSQL_POOL_MAX_SIZE = "mysql.pool.maximumPoolSize";
    /** Config key for the minimum number of idle HikariCP connections. */
    public static final String MYSQL_POOL_MIN_IDLE = "mysql.pool.minimumIdle";
    /** Config key for the HikariCP connection borrow/connect timeout in milliseconds. */
    public static final String MYSQL_POOL_CONNECTION_TIMEOUT_MS = "mysql.pool.connectionTimeoutMs";
    /** Config key for the JDBC socket read timeout in milliseconds. */
    public static final String MYSQL_POOL_SOCKET_TIMEOUT_MS = "mysql.pool.socketTimeoutMs";
    /** Config key for the maximum lifetime of a pooled connection in milliseconds. */
    public static final String MYSQL_POOL_MAX_LIFETIME_MS = "mysql.pool.maxLifetimeMs";
    /** Config key for the periodic keepalive ping interval in milliseconds. */
    public static final String MYSQL_POOL_KEEPALIVE_TIME_MS = "mysql.pool.keepaliveTimeMs";

    // Display labels and time unit strings
    /** Config key for the chat prefix label. */
    public static final String PLUGIN_PREFIX = "PluginPrefix";
    /** Config key for the player name field label. */
    public static final String NAME = "Name";
    /** Config key for the playtime field label. */
    public static final String PLAYTIME = "Playtime";
    /** Config key for the first-join field label. */
    public static final String JOINED = "Joined";
    /** Config key for the singular "Player" placeholder label. */
    public static final String PLAYER = "Player";
    /** Config key for the plural "Days" unit label. */
    public static final String DAYS = "Days";
    /** Config key for the plural "Hours" unit label. */
    public static final String HOURS = "Hours";
    /** Config key for the plural "Minutes" unit label. */
    public static final String MINUTES = "Minutes";
    /** Config key for the plural "seconds" unit label. */
    public static final String SECONDS = "Seconds";
    /** Config key for the singular "second" unit label. */
    public static final String SECOND = "Second";
    /** Config key for the "Time" placeholder label in help output. */
    public static final String TIME = "Time";
    /** Config key for the leaderboard header title. */
    public static final String STATISTIC = "Statistic";
    /** Config key for the help page header title. */
    public static final String HELP_PAGE = "HelpPage";
    /** Config key for the fallback text when a join date is unknown. */
    public static final String UNKNOWN_JOIN_DATE = "UnknownJoinDate";

    // Informational message templates
    /** Config key logged when the SQL pool shuts down. */
    public static final String INFO_CONNECTION_CLOSED = "ConnectionToSQLClosed";
    /** Config key sent after deleting a player record. */
    public static final String INFO_CLEAR_MESSAGE = "ClearMessage";
    /** Config key sent after adding playtime to a player. */
    public static final String INFO_ADD_TIME_MESSAGE = "AddTimeMessage";
    /** Config key sent after removing playtime from a player. */
    public static final String INFO_REMOVE_TIME_MESSAGE = "RemoveTimeMessage";
    /** Config key sent after reloading the configuration. */
    public static final String INFO_CONFIG_RELOADED = "ConfigReloaded";

    // Error message templates
    /** Config key sent when console invokes a player-only command. */
    public static final String ERR_CONSOLE = "ConsoleError";
    /** Config key sent when a duration argument is not a valid positive integer. */
    public static final String ERR_NOT_AN_INTEGER = "NotAnIntegerError";
    /** Config key sent when required command arguments are missing. */
    public static final String ERR_MISSING_ARGS = "CommandIsMissingArgsError";
    /** Config key sent when no record exists for the requested player. */
    public static final String ERR_PLAYER_NOT_FOUND = "PlayerNotFoundError";
    /** Config key sent when command execution fails unexpectedly. */
    public static final String ERR_EXECUTE = "ExecuteError";
    /** Config key sent when removing more playtime than a player has accrued. */
    public static final String ERR_AMOUNT_HIGHER_THAN_PLAYTIME = "AmountHigherThanPlaytimeError";
    /** Config key sent when the database cannot be reached. */
    public static final String ERR_NO_CONNECTION_TO_SQL = "NoConnectionToSQLError";
    /** Config key sent when the sender lacks the required permission. */
    public static final String ERR_NO_PERMISSION = "NoPermissionError";
    /** Config key sent when an unknown subcommand is entered. */
    public static final String ERR_INVALID_COMMAND = "InvalidCommandError";

    // Debug log message templates
    /** Config key logged when a player joins. */
    public static final String DEBUG_PLAYER_JOIN = "PlayerJoin";
    /** Config key logged when a player disconnects. */
    public static final String DEBUG_PLAYER_QUIT = "PlayerQuit";
    /** Config key logged when a player record is cleared. */
    public static final String DEBUG_CLEAR = "Clear";
    /** Config key logged when playtime is removed from a player. */
    public static final String DEBUG_REMOVE = "Remove";
    /** Config key logged when playtime is added to a player. */
    public static final String DEBUG_ADD_TIME = "AddTime";
    /** Config key logged when a player enters AFK state. */
    public static final String DEBUG_PLAYER_AFK = "PlayerAFK";
    /** Config key logged when a player leaves AFK state. */
    public static final String DEBUG_PLAYER_NOT_AFK = "PlayerNotAFK";

    // Help page descriptions
    /** Config key for the {@code /ontime} help description. */
    public static final String HELP_CHECK = "CheckCommandHelpMessage";
    /** Config key for the {@code /ontime check} help description. */
    public static final String HELP_CHECK_OTHERS = "CheckOthersCommandHelpMessage";
    /** Config key for the {@code /ontime top} help description. */
    public static final String HELP_TOP = "TopCommandHelpMessage";
    /** Config key for the {@code /ontime add} help description. */
    public static final String HELP_ADD_TIME = "AddTimeCommandHelpMessage";
    /** Config key for the {@code /ontime remove} help description. */
    public static final String HELP_REMOVE_TIME = "RemoveTimeCommandHelpMessage";
    /** Config key for the {@code /ontime clear} help description. */
    public static final String HELP_CLEAR = "ClearCommandHelpMessage";
    /** Config key for the {@code /ontime reload} help description. */
    public static final String HELP_RELOAD = "ReloadHelpMessage";

    // Warning messages
    /** Config key warning that {@code /ontime clear} cannot be undone. */
    public static final String WARN_NO_UNDO = "NoUndoWarning";
}
