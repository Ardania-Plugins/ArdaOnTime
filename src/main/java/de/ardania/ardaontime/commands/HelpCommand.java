package de.ardania.ardaontime.commands;

import de.ardania.ardaontime.OnlineTimeTracker;
import de.ardania.ardaontime.domain.Constants;
import de.ardania.ardaontime.handlers.ConfigHandler;
import de.ardania.ardaontime.handlers.MessageHandler;
import de.ardania.ardaontime.handlers.PermissionHandler;
import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;
import org.bukkit.plugin.PluginDescriptionFile;

import java.util.ArrayList;
import java.util.List;

/**
 * Builds and displays the permission-filtered {@code /ontime help} command overview
 * using configured message templates and labels from {@link ConfigHandler}.
 */
public class HelpCommand {

    private static final String CMD_BAR = ChatColor.RESET + "| " + ChatColor.AQUA;
    private static final String DESC_BAR = ChatColor.RESET + "| " + ChatColor.BLUE;
    private static final String HELP_ENTRY_FORMAT = CMD_BAR + "%1$s\n" + DESC_BAR + "%2$s";

    private final OnlineTimeTracker plugin;
    private final String pluginVersion;

    /**
     * Creates a new {@link HelpCommand}, storing the plugin reference internally and resolving its version.
     *
     * @param plugin owning plugin instance used to resolve version metadata, or {@code null} in standalone tests
     */
    public HelpCommand(OnlineTimeTracker plugin) {
        this.plugin = plugin;
        this.pluginVersion = resolvePluginVersion(plugin);
    }

    /**
     * Extracts the plugin version string from {@code plugin}'s descriptor, falling back to {@code "unknown"}.
     *
     * @param plugin plugin instance or {@code null}
     * @return non-blank version string
     */
    private static String resolvePluginVersion(OnlineTimeTracker plugin) {
        if (plugin == null) {
            return "unknown";
        }
        PluginDescriptionFile description = plugin.getDescription();
        if (description == null) {
            return "unknown";
        }
        String version = description.getVersion();
        return (version == null || version.isBlank()) ? "unknown" : version;
    }

    /**
     * Executes {@code /ontime help} if {@code sender} is non-null and authorized.
     *
     * @param sender command sender, or {@code null} (no-op)
     */
    public void execute(CommandSender sender) {
        if (sender == null) {
            return;
        }
        if (!PermissionHandler.canHelp(sender)) {
            MessageHandler.sendError(sender, Constants.ERR_NO_PERMISSION);
            return;
        }

        List<String> helpLines = buildHelpLines(sender);
        MessageHandler.sendMessages(sender, helpLines);
    }

    /**
     * Assembles the permission-filtered help page directly as formatted chat lines.
     *
     * @param sender recipient whose permissions determine visible commands, or {@code null}
     * @return ordered list of formatted chat lines ready for {@link MessageHandler#sendMessages}
     */
    private List<String> buildHelpLines(CommandSender sender) {
        List<String> lines = new ArrayList<>();
        if (sender == null) {
            return lines;
        }

        String prefix = MessageHandler.getPrefix();
        String helpPage = ConfigHandler.getConfigMessage(Constants.HELP_PAGE, "Help Page");
        String playerWord = ConfigHandler.getConfigMessage(Constants.PLAYER, "Player");
        String timeWord = ConfigHandler.getConfigMessage(Constants.TIME, "Time");

        String initialLine = String.format("%1$s %2$s:", prefix, helpPage);
        lines.add(initialLine);

        if (PermissionHandler.canCheck(sender)) {
            String desc = ConfigHandler.getConfigMessage(Constants.HELP_CHECK, "Shows your playing time.");
            String cmd = "/ontime";
            String line = String.format(HELP_ENTRY_FORMAT, cmd, desc);
            lines.add(line);
        }

        if (PermissionHandler.canCheckOthers(sender)) {
            String desc = ConfigHandler.getConfigMessage(Constants.HELP_CHECK_OTHERS, "Check the online time of the player.");
            String cmd = String.format("/ontime check <%s>", playerWord);
            String line = String.format(HELP_ENTRY_FORMAT, cmd, desc);
            lines.add(line);
        }

        if (PermissionHandler.canTop(sender)) {
            String desc = ConfigHandler.getConfigMessage(Constants.HELP_TOP, "Check out the online time of the top players.");
            String cmd = "/ontime top";
            String line = String.format(HELP_ENTRY_FORMAT, cmd, desc);
            lines.add(line);
        }

        if (PermissionHandler.canAdd(sender)) {
            String desc = ConfigHandler.getConfigMessage(Constants.HELP_ADD_TIME, "Adds the specified time to the player.");
            String cmd = String.format("/ontime add <%1$s> <%2$s>", playerWord, timeWord);
            String line = String.format(HELP_ENTRY_FORMAT, cmd, desc);
            lines.add(line);
        }

        if (PermissionHandler.canRemove(sender)) {
            String desc = ConfigHandler.getConfigMessage(Constants.HELP_REMOVE_TIME, "Removes the specified time from the player.");
            String cmd = String.format("/ontime remove <%1$s> <%2$s>", playerWord, timeWord);
            String line = String.format(HELP_ENTRY_FORMAT, cmd, desc);
            lines.add(line);
        }

        if (PermissionHandler.canReload(sender)) {
            String desc = ConfigHandler.getConfigMessage(Constants.HELP_RELOAD, "Reloads the config.");
            String cmd = "/ontime reload";
            String line = String.format(HELP_ENTRY_FORMAT, cmd, desc);
            lines.add(line);
        }

        if (PermissionHandler.canClear(sender)) {
            String desc = ConfigHandler.getConfigMessage(Constants.HELP_CLEAR, "Removes the stored data from the specified player.");
            String warning = ConfigHandler.getConfigMessage(Constants.WARN_NO_UNDO, "Attention: This cannot be undone!");
            String cmd = String.format("/ontime clear <%s>", playerWord);
            String line = String.format(HELP_ENTRY_FORMAT, cmd, desc);
            String warnLine = CMD_BAR + ChatColor.DARK_RED + warning;
            lines.add(line);
            lines.add(warnLine);
        }

        lines.add(ChatColor.GRAY + "OnTime Version " + pluginVersion);
        return lines;
    }

    /**
     * Returns the resolved plugin version string stored in this command.
     *
     * @return non-blank plugin version string
     */
    public String getPluginVersion() {
        return pluginVersion;
    }
}
