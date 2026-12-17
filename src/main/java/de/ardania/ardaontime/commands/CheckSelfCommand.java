package de.ardania.ardaontime.commands;

import de.ardania.ardaontime.OnlineTimeTracker;
import de.ardania.ardaontime.domain.Constants;
import de.ardania.ardaontime.handlers.DatabaseHandler;
import de.ardania.ardaontime.handlers.MessageHandler;
import de.ardania.ardaontime.handlers.PermissionHandler;
import de.ardania.ardaontime.handlers.TimeHandler;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * Handles {@code /ontime} to display the invoking player's tracked online time.
 */
public class CheckSelfCommand {

    private final OnlineTimeTracker plugin;
    private final DatabaseHandler databaseHandler;
    private final TimeHandler timeHandler;

    /**
     * Creates a new {@link CheckSelfCommand}.
     *
     * @param plugin          owning plugin instance
     * @param databaseHandler persistence handler
     * @param timeHandler     session time handler
     */
    public CheckSelfCommand(OnlineTimeTracker plugin, DatabaseHandler databaseHandler, TimeHandler timeHandler) {
        this.plugin = plugin;
        this.databaseHandler = databaseHandler;
        this.timeHandler = timeHandler;
    }

    /**
     * Executes the self-lookup command for a player sender.
     *
     * @param sender command sender
     */
    public void execute(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            MessageHandler.sendError(sender, Constants.ERR_CONSOLE);
            return;
        }

        if (!PermissionHandler.canCheck(player)) {
            MessageHandler.sendError(player, Constants.ERR_NO_PERMISSION);
            return;
        }

        // Database persistence is wired in a later commit; report unavailable in scaffolding
        MessageHandler.sendError(player, Constants.ERR_NO_CONNECTION_TO_SQL);
    }
}
