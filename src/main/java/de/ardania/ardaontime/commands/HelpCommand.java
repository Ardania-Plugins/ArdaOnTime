package de.ardania.ardaontime.commands;

import de.ardania.ardaontime.domain.Constants;
import de.ardania.ardaontime.handlers.MessageHandler;
import de.ardania.ardaontime.handlers.PermissionHandler;
import org.bukkit.command.CommandSender;

/**
 * Displays the permission-filtered command help overview.
 */
public class HelpCommand {

    private final String pluginVersion;

    /**
     * Creates a new {@link HelpCommand}.
     *
     * @param pluginVersion version string shown in the help footer
     */
    public HelpCommand(String pluginVersion) {
        this.pluginVersion = pluginVersion;
    }

    /**
     * Executes the {@code /ontime help} command.
     *
     * @param sender command sender
     */
    public void execute(CommandSender sender) {
        if (!PermissionHandler.canHelp(sender)) {
            MessageHandler.sendError(sender, Constants.ERR_NO_PERMISSION);
            return;
        }

        MessageHandler.sendHelpPage(sender, pluginVersion);
    }
}
