package de.ardania.ardaontime.commands;

import de.ardania.ardaontime.OnlineTimeTracker;
import de.ardania.ardaontime.domain.Constants;
import de.ardania.ardaontime.handlers.DatabaseHandler;
import de.ardania.ardaontime.handlers.MessageHandler;
import de.ardania.ardaontime.handlers.PermissionHandler;
import de.ardania.ardaontime.handlers.TimeHandler;
import org.bukkit.command.CommandSender;

/**
 * Handles {@code /ontime clear <player>} to delete a player's stored playtime record.
 */
public class ClearCommand {

    private final OnlineTimeTracker plugin;
    private final DatabaseHandler databaseHandler;
    private final TimeHandler timeHandler;

    /**
     * Creates a new {@link ClearCommand}.
     *
     * @param plugin          owning plugin instance
     * @param databaseHandler persistence handler
     * @param timeHandler     session time handler
     */
    public ClearCommand(OnlineTimeTracker plugin, DatabaseHandler databaseHandler, TimeHandler timeHandler) {
        this.plugin = plugin;
        this.databaseHandler = databaseHandler;
        this.timeHandler = timeHandler;
    }

    /**
     * Executes the clear-record command.
     *
     * @param sender command sender
     * @param args   command arguments
     */
    public void execute(CommandSender sender, String[] args) {
        if (!PermissionHandler.canClear(sender)) {
            MessageHandler.sendError(sender, Constants.ERR_NO_PERMISSION);
            return;
        }

        if (args.length < 2 || args[1].isBlank()) {
            MessageHandler.sendError(sender, Constants.ERR_MISSING_ARGS);
            return;
        }

        // Database persistence is wired in a later commit; report unavailable in scaffolding
        MessageHandler.sendError(sender, Constants.ERR_NO_CONNECTION_TO_SQL);
    }
}
