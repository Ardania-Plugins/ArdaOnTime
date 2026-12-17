package de.ardania.ardaontime.commands;

import de.ardania.ardaontime.domain.Constants;
import de.ardania.ardaontime.domain.TimeRecord;
import de.ardania.ardaontime.handlers.ConfigHandler;
import de.ardania.ardaontime.handlers.DatabaseHandler;
import de.ardania.ardaontime.handlers.MessageHandler;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import javax.annotation.Nullable;
import java.util.UUID;

/**
 * Shared validation and lookup helpers used across ArdaOnTime command handlers.
 */
final class CommandUtils {

    /** Prevents instantiation of this utility class. */
    private CommandUtils() {
    }

    /**
     * Resolves the UUID of an online player matching the exact name, if currently connected.
     *
     * @param playerName exact player name
     * @return online player's UUID, or {@code null} if offline
     */
    static @Nullable UUID resolveOnlineUuid(String playerName) {
        Player onlineTarget = Bukkit.getPlayerExact(playerName);
        return onlineTarget != null ? onlineTarget.getUniqueId() : null;
    }

    /**
     * Looks up a {@link TimeRecord} by name and falls back to an online UUID lookup if needed.
     *
     * @param databaseHandler    database handler to query
     * @param playerName         target player name
     * @param onlineUuidFallback optional UUID fallback if the name changed since last DB sync
     * @return matching {@link TimeRecord}, or {@code null} if none was found
     */
    static @Nullable TimeRecord findRecord(
            DatabaseHandler databaseHandler,
            String playerName,
            @Nullable UUID onlineUuidFallback
    ) {
        TimeRecord record = databaseHandler.getEntryByPlayerName(playerName);
        // Fall back to UUID for online players whose name update hasn't persisted yet
        if (record == null && onlineUuidFallback != null) {
            record = databaseHandler.getEntryByPlayerId(onlineUuidFallback);
        }
        return record;
    }

    /**
     * Parses duration arguments starting at {@code startIndex} and notifies the sender on failure.
     *
     * @param sender     command sender to inform on parse error
     * @param args       command arguments
     * @param startIndex index of the first duration token
     * @return parsed positive seconds, or {@code -1L} if invalid (error already sent)
     */
    static long parseTimeOrSendError(CommandSender sender, String[] args, int startIndex) {
        try {
            return MessageHandler.parseTimeArguments(args, startIndex);
        } catch (NumberFormatException ex) {
            MessageHandler.sendError(sender, Constants.ERR_NOT_AN_INTEGER);
            return -1L;
        } catch (IllegalArgumentException ex) {
            MessageHandler.sendError(sender, Constants.ERR_EXECUTE);
            return -1L;
        }
    }

    /**
     * Returns the singular or plural localized seconds label for the given amount.
     *
     * @param seconds positive number of seconds
     * @return localized unit label
     */
    static String getSecondsUnit(long seconds) {
        return seconds > 1L
                ? ConfigHandler.getConfigMessage(Constants.SECONDS, "seconds")
                : ConfigHandler.getConfigMessage(Constants.SECOND, "second");
    }

    /**
     * Sends either a missing-player error or a database-unavailable error depending on DB state.
     *
     * @param sender      command sender
     * @param dbAvailable {@code true} if the database connection is healthy
     */
    static void sendMissingRecordError(CommandSender sender, boolean dbAvailable) {
        MessageHandler.sendError(
                sender,
                dbAvailable ? Constants.ERR_PLAYER_NOT_FOUND : Constants.ERR_NO_CONNECTION_TO_SQL
        );
    }
}
