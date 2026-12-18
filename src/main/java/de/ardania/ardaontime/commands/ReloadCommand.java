package de.ardania.ardaontime.commands;

import de.ardania.ardaontime.OnlineTimeTracker;
import de.ardania.ardaontime.domain.Constants;
import de.ardania.ardaontime.handlers.MessageHandler;
import de.ardania.ardaontime.handlers.PermissionHandler;
import org.bukkit.command.CommandSender;

import javax.annotation.Nullable;

/**
 * Reloads plugin configuration and refreshes runtime components.
 */
public class ReloadCommand {

    private final @Nullable OnlineTimeTracker plugin;

    /**
     * Creates a new {@link ReloadCommand}.
     *
     * @param plugin owning plugin instance
     */
    public ReloadCommand(@Nullable OnlineTimeTracker plugin) {
        this.plugin = plugin;
    }

    /**
     * Executes the {@code /ontime reload} command.
     *
     * @param sender command sender
     */
    public void execute(@Nullable CommandSender sender) {
        if (sender == null) {
            return;
        }
        if (!PermissionHandler.canReload(sender)) {
            MessageHandler.sendError(sender, Constants.ERR_NO_PERMISSION);
            return;
        }
        if (plugin == null) {
            MessageHandler.sendError(sender, Constants.ERR_EXECUTE);
            return;
        }

        plugin.reloadPluginAsync(() -> {
            MessageHandler.sendFormattedInfo(sender, Constants.INFO_CONFIG_RELOADED);
            MessageHandler.logDebug(Constants.INFO_CONFIG_RELOADED);
        });
    }
}
