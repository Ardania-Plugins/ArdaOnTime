package de.ardania.ardaontime.handlers;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import de.ardania.ardaontime.domain.Constants;
import de.ardania.ardaontime.domain.TimeRecord;

import javax.annotation.Nullable;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.regex.Pattern;

/**
 * Manages MySQL/MariaDB persistence using a bounded HikariCP connection pool
 * and failure-resilient queries.
 */
public class DatabaseHandler {

    private static final Pattern VALID_TABLE_NAME = Pattern.compile("^[A-Za-z0-9_]+$");
    private static final long RECONNECT_COOLDOWN_MS = 10_000L;
    private static final long LOG_RATE_LIMIT_MS = 30_000L;

    /**
     * Represents an unsaved playtime increment for batch persistence.
     *
     * @param uuid          player UUID
     * @param name          current player name
     * @param firstJoinDate first join date, or {@code null} if unknown
     * @param deltaSeconds  positive seconds to add
     */
    public record PlaytimeDelta(UUID uuid, String name, @Nullable Date firstJoinDate, long deltaSeconds) {
    }

    private final Supplier<HikariConfig> hikariConfigSupplier;
    private final @Nullable String configuredTableName;
    private final Logger logger;
    private final Object poolLock = new Object();
    private final Map<String, Long> lastLogMsByKey = new ConcurrentHashMap<>();

    private volatile @Nullable HikariDataSource dataSource;
    private volatile long lastFailedInitMs = 0L;

    /**
     * Creates a {@link DatabaseHandler} configured via {@link ConfigHandler}.
     */
    public DatabaseHandler() {
        this.hikariConfigSupplier = DatabaseHandler::createMysqlHikariConfig;
        this.configuredTableName = null;
        this.logger = MessageHandler.getLogger();
    }

    /**
     * Creates a {@link DatabaseHandler} backed by an explicit {@link HikariConfig}.
     *
     * @param hikariConfig HikariCP pool configuration
     * @param tableName    SQL table name
     * @param logger       logger instance for diagnostics
     */
    public DatabaseHandler(HikariConfig hikariConfig, String tableName, Logger logger) {
        this(() -> hikariConfig, tableName, logger);
    }

    /**
     * Creates a {@link DatabaseHandler} backed by a {@link HikariConfig} supplier.
     *
     * @param hikariConfigSupplier supplier providing pool configuration on connect
     * @param tableName            SQL table name
     * @param logger               logger instance for diagnostics
     */
    public DatabaseHandler(Supplier<HikariConfig> hikariConfigSupplier, String tableName, Logger logger) {
        this.hikariConfigSupplier = hikariConfigSupplier;
        this.configuredTableName = sanitizeTableName(tableName);
        this.logger = logger == null ? Logger.getLogger("ArdaOnTime") : logger;
    }

    /**
     * Builds a {@link HikariConfig} from {@link ConfigHandler} MySQL settings with bounded timeouts.
     *
     * @return configured HikariCP pool configuration
     */
    private static HikariConfig createMysqlHikariConfig() {
        loadMysqlDriver();

        String host = ConfigHandler.getMysqlHost();
        String port = ConfigHandler.getMysqlPort();
        String database = ConfigHandler.getMysqlDatabase();
        String user = ConfigHandler.getMysqlUser();
        String password = ConfigHandler.getMysqlPassword();

        long connectionTimeoutMs = ConfigHandler.getMysqlPoolConnectionTimeoutMs();
        long socketTimeoutMs = ConfigHandler.getMysqlPoolSocketTimeoutMs();

        HikariConfig config = new HikariConfig();
        config.setPoolName("ArdaOnTime-Pool");
        config.setJdbcUrl("jdbc:mysql://" + host + ":" + port + "/" + database);
        config.setUsername(user);
        config.setPassword(password);
        config.setMaximumPoolSize(ConfigHandler.getMysqlPoolMaxSize());
        config.setMinimumIdle(ConfigHandler.getMysqlPoolMinIdle());
        config.setConnectionTimeout(connectionTimeoutMs);
        config.setMaxLifetime(ConfigHandler.getMysqlPoolMaxLifetimeMs());
        config.setKeepaliveTime(ConfigHandler.getMysqlPoolKeepaliveTimeMs());

        config.addDataSourceProperty("connectTimeout", String.valueOf(connectionTimeoutMs));
        config.addDataSourceProperty("socketTimeout", String.valueOf(socketTimeoutMs));
        config.addDataSourceProperty("cachePrepStmts", "true");
        config.addDataSourceProperty("prepStmtCacheSize", "100");
        config.addDataSourceProperty("prepStmtCacheSqlLimit", "2048");
        config.addDataSourceProperty("useServerPrepStmts", "true");
        config.addDataSourceProperty("rewriteBatchedStatements", "true");
        config.addDataSourceProperty("characterEncoding", "utf8");

        return config;
    }

    /**
     * Explicitly loads the MySQL JDBC driver (modern Connector/J first, legacy fallback second).
     */
    private static void loadMysqlDriver() {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException ignored) {
            try {
                // Fallback for older Spigot/Paper servers bundling Connector/J 5.x
                Class.forName("com.mysql.jdbc.Driver");
            } catch (ClassNotFoundException ignoredLegacy) {
                throw new IllegalStateException("No MySQL JDBC driver found on classpath", ignoredLegacy);
            }
        }
    }

    /**
     * Resolves the validated SQL table name from constructor override or configuration.
     *
     * @return sanitized SQL table name
     */
    private String getTableName() {
        if (configuredTableName != null) {
            return configuredTableName;
        }
        return sanitizeTableName(ConfigHandler.getMysqlTable());
    }

    /**
     * Validates that a configured SQL table name contains only safe identifier characters.
     *
     * @param rawTableName configured table name, or {@code null}/blank for default
     * @return sanitized table name
     */
    private static String sanitizeTableName(@Nullable String rawTableName) {
        if (rawTableName == null || rawTableName.isBlank()) {
            return "ardaontime";
        }
        String trimmed = rawTableName.trim();
        // Reject characters outside [A-Za-z0-9_] to prevent SQL injection via table identifiers
        if (!VALID_TABLE_NAME.matcher(trimmed).matches()) {
            throw new IllegalArgumentException("Invalid SQL table name: " + rawTableName);
        }
        return trimmed;
    }

    /**
     * Returns the backtick-quoted SQL table identifier.
     *
     * @return quoted table name
     */
    private String quotedTable() {
        return "`" + getTableName() + "`";
    }

    /**
     * Initializes the database connection pool and ensures the playtime table exists.
     *
     * @return {@code true} if the pool is ready and table initialization succeeded
     */
    public boolean init() {
        return connect();
    }

    /**
     * Opens the HikariCP pool and creates the database table if it does not exist yet.
     *
     * @return {@code true} if the connection pool started successfully
     */
    public boolean connect() {
        synchronized (poolLock) {
            if (dataSource != null && !dataSource.isClosed()) {
                return true;
            }

            HikariDataSource newPool = null;
            try {
                HikariConfig config = hikariConfigSupplier.get();
                if (config == null) {
                    lastFailedInitMs = System.currentTimeMillis();
                    return false;
                }
                newPool = new HikariDataSource(config);
                try (Connection conn = newPool.getConnection()) {
                    createTableIfNotExists(conn);
                }
                this.dataSource = newPool;
                this.lastFailedInitMs = 0L;
                return true;
            } catch (RuntimeException | SQLException e) {
                this.lastFailedInitMs = System.currentTimeMillis();
                closeDataSourceQuietly(newPool);
                this.dataSource = null;
                logRateLimited("connect", "Failed to initialize database pool: " + e.getMessage(), e);
                return false;
            }
        }
    }

    /**
     * Creates the playtime table if absent.
     *
     * @param conn active SQL connection
     * @throws SQLException if DDL execution fails
     */
    private void createTableIfNotExists(Connection conn) throws SQLException {
        String createSql = "CREATE TABLE IF NOT EXISTS " + quotedTable() + " ("
                + "uuid VARCHAR(50) NOT NULL PRIMARY KEY, "
                + "name VARCHAR(50) NOT NULL, "
                + "playtime BIGINT NOT NULL DEFAULT 0, "
                + "first_join_date TIMESTAMP NULL DEFAULT NULL, "
                + "UNIQUE (name)"
                + ")";
        try (Statement statement = conn.createStatement()) {
            statement.execute(createSql);
        }
    }

    /**
     * Borrows a pooled connection, attempting lazy reconnection outside the outage cooldown window.
     *
     * @return open SQL connection, or {@code null} if the database is unreachable
     */
    private @Nullable Connection getConnection() {
        HikariDataSource ds = this.dataSource;
        if (ds == null || ds.isClosed()) {
            // Avoid hammering an unreachable DB on every event/command during an outage
            long failedAt = this.lastFailedInitMs;
            if (failedAt > 0L && (System.currentTimeMillis() - failedAt) < RECONNECT_COOLDOWN_MS) {
                return null;
            }
            if (!connect()) {
                return null;
            }
            ds = this.dataSource;
            if (ds == null || ds.isClosed()) {
                return null;
            }
        }

        try {
            return ds.getConnection();
        } catch (SQLException e) {
            logRateLimited("borrow", "Database connection unavailable: " + e.getMessage(), e);
            return null;
        }
    }

    /**
     * Checks non-blockingly whether the connection pool is currently initialized and open.
     *
     * @return {@code true} if the pool is open
     */
    public boolean isAvailable() {
        HikariDataSource ds = this.dataSource;
        return ds != null && !ds.isClosed();
    }

    /**
     * Validates that a connection can be borrowed from the pool and responds within 2 seconds.
     *
     * @return {@code true} if the database is reachable
     */
    public boolean checkConnection() {
        try (Connection conn = getConnection()) {
            if (conn != null && conn.isValid(2)) {
                return true;
            }
        } catch (SQLException e) {
            logRateLimited("check", "Database health check failed: " + e.getMessage(), e);
        }

        String noConnMsg = ConfigHandler.getConfigText(
                Constants.ERR_NO_CONNECTION_TO_SQL,
                "Could not connect to the database."
        );
        logRateLimited("no_sql_warning", noConnMsg, null);
        return false;
    }

    /**
     * Shuts down the HikariCP pool if it is open.
     */
    public void closeConnection() {
        synchronized (poolLock) {
            HikariDataSource ds = this.dataSource;
            this.dataSource = null;
            this.lastFailedInitMs = 0L;
            if (ds != null) {
                boolean wasOpen = !ds.isClosed();
                closeDataSourceQuietly(ds);
                if (wasOpen) {
                    String closedMsg = ConfigHandler.getConfigText(
                            Constants.INFO_CONNECTION_CLOSED,
                            "The connection to the database has been disconnected."
                    );
                    logger.info(closedMsg);
                }
            }
        }
    }

    /**
     * Closes a HikariCP data source without propagating runtime shutdown errors.
     *
     * @param ds data source to close, or {@code null}
     */
    private static void closeDataSourceQuietly(@Nullable HikariDataSource ds) {
        if (ds != null) {
            try {
                if (!ds.isClosed()) {
                    ds.close();
                }
            } catch (RuntimeException ignored) {
                Logger.getLogger("ArdaOnTime").log(Level.FINE, "Ignored error closing HikariDataSource", ignored);
            }
        }
    }

    /**
     * Emits a warning log at most once per {@link #LOG_RATE_LIMIT_MS} window for a given category key
     * so sustained DB outages do not flood server logs.
     *
     * @param key       rate-limit bucket identifier
     * @param message   warning message
     * @param throwable optional exception cause
     */
    private void logRateLimited(String key, String message, @Nullable Throwable throwable) {
        long now = System.currentTimeMillis();
        Long last = lastLogMsByKey.get(key);
        if (last != null && (now - last) < LOG_RATE_LIMIT_MS) {
            return;
        }
        lastLogMsByKey.put(key, now);
        if (throwable != null) {
            logger.log(Level.WARNING, message, throwable);
        } else {
            logger.warning(message);
        }
    }

    /**
     * Looks up a player's time record by case-insensitive player name.
     *
     * @param name player name
     * @return matching {@link TimeRecord}, or {@code null} if not found or unavailable
     */
    public @Nullable TimeRecord getEntryByPlayerName(String name) {
        if (name == null || name.isBlank()) {
            return null;
        }

        try (Connection conn = getConnection()) {
            if (conn == null) {
                return null;
            }
            String sql = "SELECT uuid, name, playtime, first_join_date FROM " + quotedTable()
                    + " WHERE LOWER(name) = LOWER(?)";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, name.trim());
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        return mapRow(rs);
                    }
                }
            }
        } catch (SQLException e) {
            logRateLimited("read_name", "Failed to query entry by player name (" + name + "): " + e.getMessage(), e);
        }
        return null;
    }

    /**
     * Looks up a player's time record by UUID.
     *
     * @param id player UUID
     * @return matching {@link TimeRecord}, or {@code null} if not found or unavailable
     */
    public @Nullable TimeRecord getEntryByPlayerId(UUID id) {
        if (id == null) {
            return null;
        }

        try (Connection conn = getConnection()) {
            if (conn == null) {
                return null;
            }
            return getEntryByPlayerId(conn, id);
        } catch (SQLException e) {
            logRateLimited("read_uuid", "Failed to query entry by player id (" + id + "): " + e.getMessage(), e);
            return null;
        }
    }

    /**
     * Queries a player record by UUID on an already-borrowed SQL connection.
     *
     * @param conn active SQL connection
     * @param id   player UUID
     * @return matching {@link TimeRecord}, or {@code null} if absent
     * @throws SQLException if query execution fails
     */
    private @Nullable TimeRecord getEntryByPlayerId(Connection conn, UUID id) throws SQLException {
        String sql = "SELECT uuid, name, playtime, first_join_date FROM " + quotedTable() + " WHERE uuid = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, id.toString());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
            }
        }
        return null;
    }

    /**
     * Fetches up to {@code limit} records ordered by descending playtime.
     *
     * @param limit maximum number of rows to fetch
     * @return ordered list of {@link TimeRecord} entries
     */
    public List<TimeRecord> getTopEntries(int limit) {
        List<TimeRecord> results = new ArrayList<>();
        if (limit <= 0) {
            return results;
        }

        try (Connection conn = getConnection()) {
            if (conn == null) {
                return results;
            }
            String sql = "SELECT uuid, name, playtime, first_join_date FROM " + quotedTable()
                    + " ORDER BY playtime DESC LIMIT ?";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, limit);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        results.add(mapRow(rs));
                    }
                }
            }
        } catch (SQLException e) {
            logRateLimited("read_top", "Failed to query top entries: " + e.getMessage(), e);
        }
        return results;
    }

    /**
     * Creates an initial time record for the player if none exists yet.
     *
     * @param id       player UUID
     * @param name     player name
     * @param joinDate first join timestamp, or {@code null}
     * @return {@code true} if the row exists or was created
     */
    public boolean createEntry(UUID id, String name, @Nullable Date joinDate) {
        if (id == null || name == null || name.isBlank()) {
            return false;
        }

        try (Connection conn = getConnection()) {
            if (conn == null) {
                return false;
            }
            return createEntryOnConnection(conn, id, name, joinDate);
        } catch (SQLException e) {
            logRateLimited("create_entry", "Failed to create entry for " + name + " (" + id + "): " + e.getMessage(), e);
            return false;
        }
    }

    /**
     * Inserts a new player row if none exists for {@code id}, disambiguating any stale name owner.
     *
     * @param conn     active SQL connection
     * @param id       player UUID
     * @param name     player name
     * @param joinDate first join timestamp, or {@code null}
     * @return {@code true} if the row already existed or was inserted
     * @throws SQLException if SQL execution fails
     */
    private boolean createEntryOnConnection(Connection conn, UUID id, String name, @Nullable Date joinDate)
            throws SQLException {
        if (getEntryByPlayerId(conn, id) != null) {
            return true;
        }
        disambiguateConflictingName(conn, name, id);
        String sql = "INSERT INTO " + quotedTable() + " (uuid, name, playtime, first_join_date) VALUES (?, ?, 0, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, id.toString());
            ps.setString(2, name);
            if (joinDate != null) {
                ps.setTimestamp(3, new Timestamp(joinDate.getTime()));
            } else {
                ps.setNull(3, Types.TIMESTAMP);
            }
            ps.executeUpdate();
            return true;
        }
    }

    /**
     * Ensures a player row exists and synchronizes name changes or missing join dates.
     *
     * @param id          player UUID
     * @param name        current player name
     * @param firstPlayed first played date, or {@code null}
     * @return {@code true} if the record was initialized or updated
     */
    public boolean initPlayer(UUID id, String name, @Nullable Date firstPlayed) {
        if (id == null || name == null || name.isBlank()) {
            return false;
        }

        try (Connection conn = getConnection()) {
            if (conn == null) {
                return false;
            }
            return initPlayerOnConnection(conn, id, name, firstPlayed);
        } catch (SQLException e) {
            logRateLimited("init_player", "Failed to initialize player " + name + " (" + id + "): " + e.getMessage(), e);
            return false;
        }
    }

    /**
     * Creates or updates a player row on an already-borrowed SQL connection.
     *
     * @param conn        active SQL connection
     * @param id          player UUID
     * @param name        current player name
     * @param firstPlayed first played date, or {@code null}
     * @return {@code true} if initialized or updated
     * @throws SQLException if SQL execution fails
     */
    private boolean initPlayerOnConnection(Connection conn, UUID id, String name, @Nullable Date firstPlayed)
            throws SQLException {
        TimeRecord existing = getEntryByPlayerId(conn, id);
        if (existing == null) {
            return createEntryOnConnection(conn, id, name, firstPlayed);
        }

        if (!existing.getPlayerName().equals(name)) {
            disambiguateConflictingName(conn, name, id);
            String updateNameSql = "UPDATE " + quotedTable() + " SET name = ? WHERE uuid = ?";
            try (PreparedStatement ps = conn.prepareStatement(updateNameSql)) {
                ps.setString(1, name);
                ps.setString(2, id.toString());
                ps.executeUpdate();
            }
        }

        if (existing.getJoinDate() == null && firstPlayed != null) {
            String updateJoinDateSql = "UPDATE " + quotedTable() + " SET first_join_date = ? WHERE uuid = ?";
            try (PreparedStatement ps = conn.prepareStatement(updateJoinDateSql)) {
                ps.setTimestamp(1, new Timestamp(firstPlayed.getTime()));
                ps.setString(2, id.toString());
                ps.executeUpdate();
            }
        }
        return true;
    }

    /**
     * Renames any older row holding {@code name} (case-insensitively) for a different UUID
     * so Mojang username reuse never violates the {@code UNIQUE (name)} constraint.
     *
     * @param conn      active SQL connection
     * @param name      new player name being claimed
     * @param currentId UUID of the player claiming {@code name}
     * @throws SQLException if lookup or update fails
     */
    private void disambiguateConflictingName(Connection conn, String name, UUID currentId) throws SQLException {
        String findSql = "SELECT uuid FROM " + quotedTable() + " WHERE LOWER(name) = LOWER(?) AND uuid <> ?";
        List<String> conflictingUuids = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(findSql)) {
            ps.setString(1, name);
            ps.setString(2, currentId.toString());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    conflictingUuids.add(rs.getString("uuid"));
                }
            }
        }

        for (String otherUuid : conflictingUuids) {
            String renamed = disambiguatedName(name, otherUuid);
            String updateSql = "UPDATE " + quotedTable() + " SET name = ? WHERE uuid = ?";
            try (PreparedStatement ps = conn.prepareStatement(updateSql)) {
                ps.setString(1, renamed);
                ps.setString(2, otherUuid);
                ps.executeUpdate();
            }
        }
    }

    /**
     * Builds a unique 50-char-bounded fallback name by appending an 8-character UUID prefix.
     *
     * @param baseName original player name
     * @param uuid     UUID string of the displaced row
     * @return disambiguated name fitting within {@code VARCHAR(50)}
     */
    private static String disambiguatedName(String baseName, String uuid) {
        String suffix = "_" + (uuid.length() >= 8 ? uuid.substring(0, 8) : uuid);
        int maxBaseLength = 50 - suffix.length();
        String trimmedBase = baseName.length() > maxBaseLength ? baseName.substring(0, maxBaseLength) : baseName;
        return trimmedBase + suffix;
    }

    /**
     * Atomically applies a batch of playtime increments using a single pooled connection,
     * creating missing player rows if necessary.
     *
     * @param deltas pending playtime increments
     * @return map of player UUIDs to confirmed persisted seconds
     */
    public Map<UUID, Long> saveTimesBatch(List<PlaytimeDelta> deltas) {
        if (deltas == null || deltas.isEmpty()) {
            return Collections.emptyMap();
        }

        List<PlaytimeDelta> validDeltas = new ArrayList<>(deltas.size());
        for (PlaytimeDelta delta : deltas) {
            if (delta != null && delta.uuid() != null && delta.deltaSeconds() > 0L) {
                validDeltas.add(delta);
            }
        }
        if (validDeltas.isEmpty()) {
            return Collections.emptyMap();
        }

        Map<UUID, Long> succeeded = new HashMap<>();
        try (Connection conn = getConnection()) {
            if (conn == null) {
                return succeeded;
            }

            String sql = "UPDATE " + quotedTable() + " SET playtime = playtime + ? WHERE uuid = ?";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                for (PlaytimeDelta delta : validDeltas) {
                    ps.setLong(1, delta.deltaSeconds());
                    ps.setString(2, delta.uuid().toString());
                    ps.addBatch();
                }

                int[] counts = ps.executeBatch();
                for (int i = 0; i < validDeltas.size() && i < counts.length; i++) {
                    PlaytimeDelta delta = validDeltas.get(i);
                    int count = counts[i];
                    // rewriteBatchedStatements=true may report SUCCESS_NO_INFO (-2) on MySQL batch updates
                    if (count > 0 || count == Statement.SUCCESS_NO_INFO) {
                        succeeded.put(delta.uuid(), delta.deltaSeconds());
                    } else if (count == 0) {
                        // Row did not exist yet (e.g. DB outage during join init); upsert and apply delta
                        ensureRowAndAddTime(conn, delta, succeeded);
                    }
                }
            }
        } catch (SQLException e) {
            logRateLimited("batch_save", "Failed to save playtime batch: " + e.getMessage(), e);
        }
        return succeeded;
    }

    /**
     * Fallback upsert for a batch entry whose row did not exist yet during {@link #saveTimesBatch(List)}.
     *
     * @param conn      active SQL connection
     * @param delta     pending playtime increment
     * @param succeeded result map updated when persistence succeeds
     */
    private void ensureRowAndAddTime(Connection conn, PlaytimeDelta delta, Map<UUID, Long> succeeded) {
        if (delta.name() == null || delta.name().isBlank()) {
            return;
        }
        try {
            if (!initPlayerOnConnection(conn, delta.uuid(), delta.name(), delta.firstJoinDate())) {
                return;
            }
            String sql = "UPDATE " + quotedTable() + " SET playtime = playtime + ? WHERE uuid = ?";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setLong(1, delta.deltaSeconds());
                ps.setString(2, delta.uuid().toString());
                if (ps.executeUpdate() > 0) {
                    succeeded.put(delta.uuid(), delta.deltaSeconds());
                }
            }
        } catch (SQLException e) {
            logRateLimited("batch_upsert", "Failed to upsert playtime for " + delta.name() + ": " + e.getMessage(), e);
        }
    }

    /**
     * Atomically adjusts a player's playtime by player name.
     *
     * @param name  player name
     * @param delta signed delta in seconds
     * @return {@code true} if an entry was updated
     */
    public boolean updateTime(String name, long delta) {
        if (name == null || name.isBlank()) {
            return false;
        }

        try (Connection conn = getConnection()) {
            if (conn == null) {
                return false;
            }
            String sql = "UPDATE " + quotedTable() + " SET playtime = playtime + ? WHERE LOWER(name) = LOWER(?)";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setLong(1, delta);
                ps.setString(2, name.trim());
                return ps.executeUpdate() > 0;
            }
        } catch (SQLException e) {
            logRateLimited("update_name", "Failed to update playtime for player name (" + name + "): " + e.getMessage(), e);
            return false;
        }
    }

    /**
     * Atomically adjusts a player's playtime by UUID.
     *
     * @param id    player UUID
     * @param delta signed delta in seconds
     * @return {@code true} if an entry was updated
     */
    public boolean updateTime(UUID id, long delta) {
        if (id == null) {
            return false;
        }

        try (Connection conn = getConnection()) {
            if (conn == null) {
                return false;
            }
            String sql = "UPDATE " + quotedTable() + " SET playtime = playtime + ? WHERE uuid = ?";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setLong(1, delta);
                ps.setString(2, id.toString());
                return ps.executeUpdate() > 0;
            }
        } catch (SQLException e) {
            logRateLimited("update_uuid", "Failed to update playtime for player id (" + id + "): " + e.getMessage(), e);
            return false;
        }
    }

    /**
     * Deletes a player's playtime record by case-insensitive name.
     *
     * @param name player name
     * @return {@code true} if an entry was deleted
     */
    public boolean clearEntry(String name) {
        if (name == null || name.isBlank()) {
            return false;
        }

        try (Connection conn = getConnection()) {
            if (conn == null) {
                return false;
            }
            String sql = "DELETE FROM " + quotedTable() + " WHERE LOWER(name) = LOWER(?)";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, name.trim());
                return ps.executeUpdate() > 0;
            }
        } catch (SQLException e) {
            logRateLimited("clear_name", "Failed to delete entry for player name (" + name + "): " + e.getMessage(), e);
            return false;
        }
    }

    /**
     * Deletes a player's playtime record by UUID.
     *
     * @param id player UUID
     * @return {@code true} if an entry was deleted
     */
    public boolean clearEntry(UUID id) {
        if (id == null) {
            return false;
        }

        try (Connection conn = getConnection()) {
            if (conn == null) {
                return false;
            }
            String sql = "DELETE FROM " + quotedTable() + " WHERE uuid = ?";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, id.toString());
                return ps.executeUpdate() > 0;
            }
        } catch (SQLException e) {
            logRateLimited("clear_uuid", "Failed to delete entry for player id (" + id + "): " + e.getMessage(), e);
            return false;
        }
    }

    /**
     * Maps the current {@link ResultSet} row to an immutable {@link TimeRecord}.
     *
     * @param rs positioned result set containing {@code uuid}, {@code name}, {@code playtime}, and {@code first_join_date}
     * @return mapped {@link TimeRecord}
     * @throws SQLException if column reading fails
     */
    private static TimeRecord mapRow(ResultSet rs) throws SQLException {
        UUID uuid = UUID.fromString(rs.getString("uuid"));
        String name = rs.getString("name");
        long playtime = rs.getLong("playtime");
        Timestamp timestamp = rs.getTimestamp("first_join_date");
        Date joinDate = timestamp != null ? new Date(timestamp.getTime()) : null;
        return new TimeRecord(uuid, name, playtime, joinDate);
    }
}
