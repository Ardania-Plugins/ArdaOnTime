package de.ardania.ardaontime.handlers;

import de.ardania.ardaontime.domain.TimeRecord;

import javax.annotation.Nullable;
import java.util.Date;
import java.util.UUID;

public class DatabaseHandler {

    /// Initializes the database handler
    protected void init() {

    }

    /// Initializes the database connection
    /// and creates the database if if doesn't exist yet
    /// @return A database connection
    protected void connect() {

    }

    /// Gets the time record from the database by player name if it exists
    /// @return The {@link TimeRecord} or null
    protected TimeRecord getEntryByPlayerName(String name) {

        return null;
    }


    /// Gets the time record from the database by player id if it exists
    /// @return The {@link TimeRecord} or null
    protected TimeRecord getEntryByPlayerId(UUID id) {

        return null;
    }

    /// Creates the time record for the specified player if it doesn't exist already
    protected void createEntry(UUID id, String name, @Nullable Date joinDate) {

    }

    /// Updates the time of the specified player by name
    protected void updateTime(String name, long delta) {

    }

    /// Updates the time of the specified player by id
    protected void updateTime(UUID id, long delta) {

    }

    /// Deletes the time record of the specified player by name
    protected void clearEntry(String name) {

    }

    /// Deletes the time record of the specified player by id
    protected void ClearEntry(UUID id) {

    }


}
