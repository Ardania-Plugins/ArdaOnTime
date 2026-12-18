package de.ardania.ardaontime.commands;

import de.ardania.ardaontime.OnlineTimeTracker;
import de.ardania.ardaontime.domain.Constants;
import de.ardania.ardaontime.handlers.MessageHandler;
import de.ardania.ardaontime.handlers.PermissionHandler;
import org.bukkit.command.CommandSender;

import javax.annotation.Nullable;
import java.util.Objects;

/**
 * Reloads plugin configuration and refreshes runtime components.
 */
public class ReloadCommand {

    private final OnlineTimeTracker plugin;

    /**
     * Creates a new {@link ReloadCommand}.
     *
     * @param plugin owning plugin instance (must not be {@code null})
     * @throws NullPointerException if {@code plugin} is {@code null}
     */
    public ReloadCommand(OnlineTimeTracker plugin) {
        this.plugin = Objects.requireNonNull(plugin, "plugin must not be null");
    }

    /**
     * Executes the {@code /ontime reload} command.
     *
     * @param sender command sender, or {@code null} (no-op)
     */
    public void execute(@Nullable CommandSender sender) {
        if (sender == null) {
            return;
        }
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
