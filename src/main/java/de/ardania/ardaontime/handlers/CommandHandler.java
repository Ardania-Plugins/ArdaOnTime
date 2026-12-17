package de.ardania.ardaontime.handlers;

import de.ardania.ardaontime.OnlineTimeTracker;
import de.ardania.ardaontime.commands.AddTimeCommand;
import de.ardania.ardaontime.commands.CheckOtherCommand;
import de.ardania.ardaontime.commands.CheckSelfCommand;
import de.ardania.ardaontime.commands.ClearCommand;
import de.ardania.ardaontime.commands.HelpCommand;
import de.ardania.ardaontime.commands.ReloadCommand;
import de.ardania.ardaontime.commands.RemoveTimeCommand;
import de.ardania.ardaontime.commands.TopCommand;
import de.ardania.ardaontime.domain.Constants;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * Routes {@code /ardaontime} subcommands and provides permission-aware tab completion.
 */
public class CommandHandler implements CommandExecutor, TabCompleter {

    private static final List<String> TIME_HINTS = List.of("1d", "1h", "30m", "60s");

    private final CheckSelfCommand checkSelfCommand;
    private final CheckOtherCommand checkOtherCommand;
    private final TopCommand topCommand;
    private final AddTimeCommand addTimeCommand;
    private final RemoveTimeCommand removeTimeCommand;
    private final ClearCommand clearCommand;
    private final ReloadCommand reloadCommand;
    private final HelpCommand helpCommand;

    /**
     * Creates a new {@link CommandHandler} wired to the plugin's runtime handlers.
     *
     * @param plugin          plugin instance
     * @param databaseHandler database handler
     * @param timeHandler     session time handler
     */
    public CommandHandler(OnlineTimeTracker plugin, DatabaseHandler databaseHandler, TimeHandler timeHandler) {
        this.checkSelfCommand = new CheckSelfCommand(plugin, databaseHandler, timeHandler);
        this.checkOtherCommand = new CheckOtherCommand(plugin, databaseHandler, timeHandler);
        this.topCommand = new TopCommand(plugin, databaseHandler, timeHandler);
        this.addTimeCommand = new AddTimeCommand(plugin, databaseHandler, timeHandler);
        this.removeTimeCommand = new RemoveTimeCommand(plugin, databaseHandler, timeHandler);
        this.clearCommand = new ClearCommand(plugin, databaseHandler, timeHandler);
        this.reloadCommand = new ReloadCommand(plugin);
        this.helpCommand = new HelpCommand(plugin.getDescription().getVersion());
    }

    /**
     * Suggests subcommands, online player names, or duration hints permitted for the sender.
     *
     * @param sender command sender
     * @param cmd    executed Bukkit command
     * @param label  command alias used
     * @param args   current command arguments
     * @return sorted list of matching tab-completion candidates
     */
    @Override
    public List<String> onTabComplete(CommandSender sender, Command cmd, String label, String[] args) {
        List<String> completions = new ArrayList<>();

        if (args.length == 1) {
            // First argument: subcommands permitted for the sender
            String prefix = args[0].toLowerCase(Locale.ROOT);
            addIfPermittedAndMatches(completions, "check", prefix, PermissionHandler.canCheckOthers(sender));
            addIfPermittedAndMatches(completions, "top", prefix, PermissionHandler.canTop(sender));
            addIfPermittedAndMatches(completions, "add", prefix, PermissionHandler.canAdd(sender));
            addIfPermittedAndMatches(completions, "remove", prefix, PermissionHandler.canRemove(sender));
            addIfPermittedAndMatches(completions, "clear", prefix, PermissionHandler.canClear(sender));
            addIfPermittedAndMatches(completions, "reload", prefix, PermissionHandler.canReload(sender));
            addIfPermittedAndMatches(completions, "help", prefix, PermissionHandler.canHelp(sender));
            addIfPermittedAndMatches(completions, "info", prefix, PermissionHandler.canHelp(sender));
        } else if (args.length == 2) {
            // Second argument: online player names for player-targeted subcommands
            String subCommand = args[0].toLowerCase(Locale.ROOT);
            String prefix = args[1].toLowerCase(Locale.ROOT);
            boolean allowed = switch (subCommand) {
                case "check" -> PermissionHandler.canCheckOthers(sender);
                case "add" -> PermissionHandler.canAdd(sender);
                case "remove" -> PermissionHandler.canRemove(sender);
                case "clear" -> PermissionHandler.canClear(sender);
                default -> false;
            };
            if (allowed) {
                for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
                    if (onlinePlayer.getName().toLowerCase(Locale.ROOT).startsWith(prefix)) {
                        completions.add(onlinePlayer.getName());
                    }
                }
            }
        } else if (args.length >= 3 && args.length <= 6) {
            // Arguments 3..6: duration unit examples for add/remove (up to 4 tokens: d/h/m/s)
            String subCommand = args[0].toLowerCase(Locale.ROOT);
            boolean allowed = ("add".equals(subCommand) && PermissionHandler.canAdd(sender))
                    || ("remove".equals(subCommand) && PermissionHandler.canRemove(sender));
            if (allowed) {
                String prefix = args[args.length - 1].toLowerCase(Locale.ROOT);
                for (String hint : TIME_HINTS) {
                    if (hint.startsWith(prefix)) {
                        completions.add(hint);
                    }
                }
            }
        }

        Collections.sort(completions);
        return completions;
    }

    /**
     * Appends {@code candidate} to {@code completions} when permitted and matching {@code prefix}.
     *
     * @param completions target completion list
     * @param candidate   candidate subcommand name
     * @param prefix      lowercase user-typed prefix
     * @param permitted   whether the sender holds permission for this subcommand
     */
    private static void addIfPermittedAndMatches(
            List<String> completions,
            String candidate,
            String prefix,
            boolean permitted
    ) {
        if (permitted && candidate.startsWith(prefix)) {
            completions.add(candidate);
        }
    }

    /**
     * Dispatches {@code /ardaontime} (and aliases) to the corresponding subcommand handler.
     *
     * @param sender command sender
     * @param cmd    executed Bukkit command
     * @param label  command alias used
     * @param args   command arguments
     * @return always {@code true} as errors and usage are handled directly
     */
    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (args.length == 0 || args[0].isEmpty()) {
            checkSelfCommand.execute(sender);
            return true;
        }

        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "check" -> checkOtherCommand.execute(sender, args);
            case "top" -> topCommand.execute(sender);
            case "add" -> addTimeCommand.execute(sender, args);
            case "remove" -> removeTimeCommand.execute(sender, args);
            case "clear" -> clearCommand.execute(sender, args);
            case "reload" -> reloadCommand.execute(sender);
            case "help", "info" -> helpCommand.execute(sender);
            default -> MessageHandler.sendError(sender, Constants.ERR_INVALID_COMMAND);
        }

        return true;
    }
}
