package de.ardania.ardaontime.commands;

import de.ardania.ardaontime.OnlineTimeTracker;
import de.ardania.ardaontime.domain.Constants;
import de.ardania.ardaontime.handlers.DatabaseHandler;
import de.ardania.ardaontime.handlers.MessageHandler;
import de.ardania.ardaontime.handlers.PermissionHandler;
import de.ardania.ardaontime.handlers.TimeHandler;
import org.bukkit.command.CommandSender;

/**
 * Handles {@code /ontime top} to display the playtime leaderboard.
 */
public class TopCommand {

    private final OnlineTimeTracker plugin;
    private final DatabaseHandler databaseHandler;
    private final TimeHandler timeHandler;

    /**
     * Creates a new {@link TopCommand}.
     *
     * @param plugin          owning plugin instance
     * @param databaseHandler persistence handler
     * @param timeHandler     session time handler
     */
    public TopCommand(OnlineTimeTracker plugin, DatabaseHandler databaseHandler, TimeHandler timeHandler) {
        this.plugin = plugin;
        this.databaseHandler = databaseHandler;
        this.timeHandler = timeHandler;
    }

    /**
     * Executes the leaderboard command.
     *
     * @param sender command sender
     */
    public void execute(CommandSender sender) {
        if (!PermissionHandler.canTop(sender)) {
            MessageHandler.sendError(sender, Constants.ERR_NO_PERMISSION);
            return;
        }

        // Database persistence is wired in a later commit; report unavailable in scaffolding
        MessageHandler.sendError(sender, Constants.ERR_NO_CONNECTION_TO_SQL);
    }
}
