package de.ardania.ardaontime.handlers;

import com.zaxxer.hikari.HikariConfig;
import de.ardania.ardaontime.domain.TimeRecord;
import de.ardania.ardaontime.handlers.DatabaseHandler.PlaytimeDelta;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Integration tests for {@link DatabaseHandler} using an in-memory H2 database in MySQL mode.
 */
class DatabaseHandlerTest {

    private String jdbcUrl;
    private DatabaseHandler databaseHandler;

    /** Creates an isolated H2 in-memory database and {@link DatabaseHandler} before each test. */
    @BeforeEach
    void setUp() {
        String dbName = "ardaontime_test_" + UUID.randomUUID().toString().replace("-", "");
        jdbcUrl = "jdbc:h2:mem:" + dbName + ";MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1";
        databaseHandler = new DatabaseHandler(
                createH2HikariConfig(jdbcUrl),
                "ardaontime",
                Logger.getLogger("DatabaseHandlerTest")
        );
    }

    /** Closes the HikariCP pool and shuts down the H2 database instance after each test. */
    @AfterEach
    void tearDown() throws SQLException {
        databaseHandler.closeConnection();
        try (Connection conn = DriverManager.getConnection(jdbcUrl, "sa", "");
             Statement st = conn.createStatement()) {
            st.execute("SHUTDOWN");
        }
    }

    /**
     * Builds a small {@link HikariConfig} targeting an in-memory H2 JDBC URL for tests.
     *
     * @param url H2 JDBC URL
     * @return configured {@link HikariConfig}
     */
    static HikariConfig createH2HikariConfig(String url) {
        HikariConfig config = new HikariConfig();
        config.setJdbcUrl(url);
        config.setUsername("sa");
        config.setPassword("");
        config.setMaximumPoolSize(3);
        config.setMinimumIdle(1);
        config.setConnectionTimeout(1000L);
        return config;
    }

    /** Verifies CRUD operations, top-N ordering, and case-insensitive name lookups. */
    @Test
    void crudAndTopListAndCaseInsensitiveLookupWork() {
        assertTrue(databaseHandler.init());
        assertTrue(databaseHandler.isAvailable());

        UUID aliceId = UUID.randomUUID();
        UUID bobId = UUID.randomUUID();
        Date aliceJoined = new Date(1_700_000_000_000L);

        assertTrue(databaseHandler.createEntry(aliceId, "Alice", aliceJoined));
        assertTrue(databaseHandler.createEntry(bobId, "Bob", null));

        assertTrue(databaseHandler.updateTime(aliceId, 120L));
        assertTrue(databaseHandler.updateTime("bob", 300L));
        assertTrue(databaseHandler.updateTime("ALICE", -20L));

        TimeRecord alice = databaseHandler.getEntryByPlayerName("aLiCe");
        assertNotNull(alice);
        assertEquals(aliceId, alice.getPlayerId());
        assertEquals("Alice", alice.getPlayerName());
        assertEquals(100L, alice.getPlaytime());
        assertEquals(aliceJoined, alice.getJoinDate());

        TimeRecord bob = databaseHandler.getEntryByPlayerId(bobId);
        assertNotNull(bob);
        assertEquals(300L, bob.getPlaytime());
        assertNull(bob.getJoinDate());

        List<TimeRecord> top = databaseHandler.getTopEntries(10);
        assertEquals(2, top.size());
        assertEquals("Bob", top.get(0).getPlayerName());
        assertEquals("Alice", top.get(1).getPlayerName());

        assertTrue(databaseHandler.clearEntry("ALICE"));
        assertNull(databaseHandler.getEntryByPlayerId(aliceId));
        assertTrue(databaseHandler.clearEntry(bobId));
        assertNull(databaseHandler.getEntryByPlayerName("Bob"));
    }

    /** Verifies {@code initPlayer} handles join-date backfilling, renames, and Mojang name reuse. */
    @Test
    void initPlayerHandlesNameChangeNameReuseAndJoinDateBackfill() {
        assertTrue(databaseHandler.init());

        UUID oldOwner = UUID.randomUUID();
        UUID newOwner = UUID.randomUUID();
        Date joinDate = new Date(1_710_000_000_000L);

        databaseHandler.initPlayer(oldOwner, "Alex", null);
        databaseHandler.initPlayer(oldOwner, "Alex", joinDate);

        TimeRecord updatedOld = databaseHandler.getEntryByPlayerId(oldOwner);
        assertNotNull(updatedOld);
        assertEquals(joinDate, updatedOld.getJoinDate());

        databaseHandler.initPlayer(oldOwner, "AlexRenamed", joinDate);
        assertNull(databaseHandler.getEntryByPlayerName("Alex"));
        assertEquals("AlexRenamed", databaseHandler.getEntryByPlayerId(oldOwner).getPlayerName());

        databaseHandler.initPlayer(newOwner, "AlexRenamed", joinDate);

        TimeRecord newRecord = databaseHandler.getEntryByPlayerId(newOwner);
        TimeRecord disambiguatedOldRecord = databaseHandler.getEntryByPlayerId(oldOwner);
        assertNotNull(newRecord);
        assertNotNull(disambiguatedOldRecord);
        assertEquals("AlexRenamed", newRecord.getPlayerName());
        assertTrue(disambiguatedOldRecord.getPlayerName().startsWith("AlexRenamed_"));
    }

    /** Verifies {@code saveTimesBatch} increments existing rows and auto-creates missing ones. */
    @Test
    void saveTimesBatchUpdatesExistingAndAutoCreatesMissingRows() {
        assertTrue(databaseHandler.init());

        UUID aliceId = UUID.randomUUID();
        UUID bobId = UUID.randomUUID();
        Date bobJoin = new Date(1_720_000_000_000L);

        assertTrue(databaseHandler.createEntry(aliceId, "Alice", null));
        assertTrue(databaseHandler.updateTime(aliceId, 100L));

        Map<UUID, Long> saved = databaseHandler.saveTimesBatch(List.of(
                new PlaytimeDelta(aliceId, "Alice", null, 50L),
                new PlaytimeDelta(bobId, "Bob", bobJoin, 200L)
        ));

        assertEquals(2, saved.size());
        assertEquals(50L, saved.get(aliceId));
        assertEquals(200L, saved.get(bobId));

        TimeRecord alice = databaseHandler.getEntryByPlayerId(aliceId);
        TimeRecord bob = databaseHandler.getEntryByPlayerId(bobId);
        assertNotNull(alice);
        assertNotNull(bob);
        assertEquals(150L, alice.getPlaytime());
        assertEquals(200L, bob.getPlaytime());
        assertEquals(bobJoin, bob.getJoinDate());
    }

    /** Verifies all {@link DatabaseHandler} operations fail fast and safely when DB is unreachable. */
    @Test
    void unreachableDatabaseFailsFastWithoutExceptions() {
        HikariConfig unreachableConfig = new HikariConfig();
        unreachableConfig.setJdbcUrl("jdbc:h2:tcp://127.0.0.1:1/nonexistent");
        unreachableConfig.setUsername("sa");
        unreachableConfig.setPassword("");
        unreachableConfig.setMaximumPoolSize(1);
        unreachableConfig.setConnectionTimeout(250L);
        unreachableConfig.setInitializationFailTimeout(1L);

        DatabaseHandler failingDb = new DatabaseHandler(
                unreachableConfig,
                "ardaontime",
                Logger.getLogger("UnreachableDbTest")
        );

        UUID id = UUID.randomUUID();
        assertFalse(failingDb.init());
        assertFalse(failingDb.isAvailable());
        assertFalse(failingDb.checkConnection());
        assertNull(failingDb.getEntryByPlayerId(id));
        assertNull(failingDb.getEntryByPlayerName("Nobody"));
        assertTrue(failingDb.getTopEntries(10).isEmpty());
        assertFalse(failingDb.createEntry(id, "Nobody", new Date()));
        assertFalse(failingDb.initPlayer(id, "Nobody", new Date()));
        assertFalse(failingDb.updateTime(id, 10L));
        assertFalse(failingDb.updateTime("Nobody", 10L));
        assertTrue(failingDb.saveTimesBatch(List.of(new PlaytimeDelta(id, "Nobody", null, 10L))).isEmpty());
        assertFalse(failingDb.clearEntry(id));
        assertFalse(failingDb.clearEntry("Nobody"));
        failingDb.closeConnection();
    }
}
