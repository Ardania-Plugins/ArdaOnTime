package de.ardania.ardaontime.commands;

import de.ardania.ardaontime.OnlineTimeTracker;
import de.ardania.ardaontime.domain.Constants;
import de.ardania.ardaontime.handlers.DatabaseHandler;
import de.ardania.ardaontime.handlers.MessageHandler;
import de.ardania.ardaontime.handlers.PermissionHandler;
import de.ardania.ardaontime.handlers.TimeHandler;
import org.bukkit.command.CommandSender;

/**
 * Handles {@code /ontime remove <player> <time>} to subtract playtime from a player record.
 */
public class RemoveTimeCommand {

    private final OnlineTimeTracker plugin;
    private final DatabaseHandler databaseHandler;
    private final TimeHandler timeHandler;

    /**
     * Creates a new {@link RemoveTimeCommand}.
     *
     * @param plugin          owning plugin instance
     * @param databaseHandler persistence handler
     * @param timeHandler     session time handler
     */
    public RemoveTimeCommand(OnlineTimeTracker plugin, DatabaseHandler databaseHandler, TimeHandler timeHandler) {
        this.plugin = plugin;
        this.databaseHandler = databaseHandler;
        this.timeHandler = timeHandler;
    }

    /**
     * Executes the remove-time command.
     *
     * @param sender command sender
     * @param args   command arguments
     */
    public void execute(CommandSender sender, String[] args) {
        if (!PermissionHandler.canRemove(sender)) {
            MessageHandler.sendError(sender, Constants.ERR_NO_PERMISSION);
            return;
        }

        if (args.length < 3 || args[1].isBlank()) {
            MessageHandler.sendError(sender, Constants.ERR_MISSING_ARGS);
            return;
        }

        long seconds = CommandUtils.parseTimeOrSendError(sender, args, 2);
        if (seconds <= 0L) {
            return;
        }

        // Database persistence is wired in a later commit; report unavailable in scaffolding
        MessageHandler.sendError(sender, Constants.ERR_NO_CONNECTION_TO_SQL);
    }
}
