package de.ardania.ardaontime.commands;

import de.ardania.ardaontime.OnlineTimeTracker;
import de.ardania.ardaontime.domain.Constants;
import de.ardania.ardaontime.handlers.ConfigHandler;
import de.ardania.ardaontime.handlers.MessageHandler;
import de.ardania.ardaontime.handlers.PermissionHandler;
import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;
import org.bukkit.plugin.PluginDescriptionFile;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * Builds and displays the permission-filtered {@code /ontime help} command overview
 * using configured message templates and labels from {@link ConfigHandler}.
 */
public class HelpCommand {

    private static final String CMD_BAR = ChatColor.RESET + "| " + ChatColor.AQUA;
    private static final String DESC_BAR = ChatColor.RESET + "| " + ChatColor.BLUE;

    private final @Nullable OnlineTimeTracker plugin;
    private final String pluginVersion;

    /**
     * Creates a new {@link HelpCommand}, storing the plugin reference and resolving its version safely.
     *
     * @param plugin owning plugin instance used to resolve version metadata, or {@code null} in standalone tests
     */
    public HelpCommand(@Nullable OnlineTimeTracker plugin) {
        this.plugin = plugin;
        this.pluginVersion = resolvePluginVersion(plugin);
    }

    /**
     * Extracts the plugin version string from {@code plugin}'s descriptor, falling back to {@code "unknown"}.
     *
     * @param plugin plugin instance or {@code null}
     * @return non-blank version string
     */
    private static String resolvePluginVersion(@Nullable OnlineTimeTracker plugin) {
        if (plugin == null) {
            return "unknown";
        }
        PluginDescriptionFile description = plugin.getDescription();
        if (description == null || description.getVersion() == null || description.getVersion().isBlank()) {
            return "unknown";
        }
        return description.getVersion();
    }

    /**
     * Executes {@code /ontime help} if {@code sender} is non-null and authorized.
     *
     * @param sender command sender, or {@code null} (no-op)
     */
    public void execute(@Nullable CommandSender sender) {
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
     * Assembles the complete permission-filtered help page as formatted chat lines.
     *
     * @param sender recipient whose permissions determine visible commands, or {@code null}
     * @return ordered list of formatted chat lines ready for {@link MessageHandler#sendMessages}
     */
    List<String> buildHelpLines(@Nullable CommandSender sender) {
        List<String> lines = new ArrayList<>();
        if (sender == null) {
            return lines;
        }

        String prefixName = ConfigHandler.getConfigMessage(Constants.PLUGIN_PREFIX, "OnTime");
        String helpPage = ConfigHandler.getConfigMessage(Constants.HELP_PAGE, "Help Page");
        String playerWord = ConfigHandler.getConfigMessage(Constants.PLAYER, "Player");
        String timeWord = ConfigHandler.getConfigMessage(Constants.TIME, "Time");

        lines.add(MessageHandler.getPrefix() + " " + prefixName + " " + helpPage + ":");
        appendCommandEntries(lines, sender, playerWord, timeWord);
        lines.add(ChatColor.GRAY + "ArdaOnTime Version " + pluginVersion);
        return lines;
    }

    /**
     * Appends all subcommand help entries that {@code sender} is permitted to invoke.
     *
     * @param lines      target output list
     * @param sender     command sender checked for per-command permissions
     * @param playerWord localized player placeholder word
     * @param timeWord   localized time placeholder word
     */
    private static void appendCommandEntries(
            List<String> lines,
            CommandSender sender,
            String playerWord,
            String timeWord
    ) {
        appendHelpEntry(lines, PermissionHandler.canCheck(sender),
                "/ontime", Constants.HELP_CHECK, "Shows you your playing time.");
        appendHelpEntry(lines, PermissionHandler.canCheckOthers(sender),
                "/ontime check <" + playerWord + ">", Constants.HELP_CHECK_OTHERS,
                "Check the online time of the player.");
        appendHelpEntry(lines, PermissionHandler.canTop(sender),
                "/ontime top", Constants.HELP_TOP, "Check out the online time of the top players.");
        appendHelpEntry(lines, PermissionHandler.canAdd(sender),
                "/ontime add <" + playerWord + "> <" + timeWord + ">", Constants.HELP_ADD_TIME,
                "Adds the specified time to the player.");
        appendHelpEntry(lines, PermissionHandler.canRemove(sender),
                "/ontime remove <" + playerWord + "> <" + timeWord + ">", Constants.HELP_REMOVE_TIME,
                "Removes the specified time from the player.");
        appendHelpEntry(lines, PermissionHandler.canReload(sender),
                "/ontime reload", Constants.HELP_RELOAD, "Reloads the config.");
        appendClearEntry(lines, PermissionHandler.canClear(sender), playerWord);
    }

    /**
     * Appends a single two-line formatted command/description entry if {@code permitted} is {@code true}.
     *
     * @param lines        target output list
     * @param permitted    whether the sender has permission for this command
     * @param usage        command usage syntax line
     * @param descKey      configuration key for the description
     * @param fallbackDesc default English description if {@code descKey} is absent
     */
    private static void appendHelpEntry(
            List<String> lines,
            boolean permitted,
            String usage,
            String descKey,
            String fallbackDesc
    ) {
        if (!permitted) {
            return;
        }
        String description = ConfigHandler.getConfigMessage(descKey, fallbackDesc);
        lines.add(CMD_BAR + usage + "\n" + DESC_BAR + description);
    }

    /**
     * Appends the destructive {@code /ontime clear} entry along with its red no-undo warning when permitted.
     *
     * @param lines      target output list
     * @param permitted  whether the sender holds {@code ardaontime.clear}
     * @param playerWord localized player placeholder word
     */
    private static void appendClearEntry(List<String> lines, boolean permitted, String playerWord) {
        if (!permitted) {
            return;
        }
        String description = ConfigHandler.getConfigMessage(
                Constants.HELP_CLEAR, "Removes the stored data from the specified player.");
        String warning = ConfigHandler.getConfigMessage(Constants.WARN_NO_UNDO, "Attention: This cannot be undone!");
        lines.add(CMD_BAR + "/ontime clear <" + playerWord + ">\n"
                + DESC_BAR + description + "\n"
                + CMD_BAR + ChatColor.DARK_RED + warning);
    }

    /**
     * Returns the resolved plugin version string stored in this command.
     *
     * @return non-blank plugin version string
     */
    public String getPluginVersion() {
        return pluginVersion;
    }

    /**
     * Returns the owning plugin instance passed to the constructor, or {@code null} in standalone tests.
     *
     * @return owning {@link OnlineTimeTracker} or {@code null}
     */
    public @Nullable OnlineTimeTracker getPlugin() {
        return plugin;
    }
}
