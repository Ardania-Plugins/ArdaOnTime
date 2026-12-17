package de.ardania.ardaontime.commands;

import de.ardania.ardaontime.OnlineTimeTracker;
import de.ardania.ardaontime.domain.Constants;
import de.ardania.ardaontime.handlers.MessageHandler;
import de.ardania.ardaontime.handlers.PermissionHandler;
import org.bukkit.command.CommandSender;

/**
 * Reloads plugin configuration and refreshes runtime components.
 */
public class ReloadCommand {

    private final OnlineTimeTracker plugin;

    /**
     * Creates a new {@link ReloadCommand}.
     *
     * @param plugin owning plugin instance
     */
    public ReloadCommand(OnlineTimeTracker plugin) {
        this.plugin = plugin;
    }

    /**
     * Executes the {@code /ontime reload} command.
     *
     * @param sender command sender
     */
    public void execute(CommandSender sender) {
        if (!PermissionHandler.canReload(sender)) {
            MessageHandler.sendError(sender, Constants.ERR_NO_PERMISSION);
            return;
        }

        plugin.reloadPluginAsync(() -> {
            MessageHandler.sendFormattedInfo(sender, Constants.INFO_CONFIG_RELOADED);
            MessageHandler.logDebug(Constants.INFO_CONFIG_RELOADED);
        });
    }
}
