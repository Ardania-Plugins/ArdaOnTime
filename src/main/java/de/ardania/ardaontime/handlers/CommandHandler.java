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
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.util.StringUtil;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.logging.Level;

/**
 * Routes {@code /ardaontime} subcommands to dedicated command objects and provides
 * permission-aware tab completion with defensive runtime error handling.
 */
public class CommandHandler implements CommandExecutor, TabCompleter {

    private final CheckSelfCommand checkSelfCommand;
    private final CheckOtherCommand checkOtherCommand;
    private final TopCommand topCommand;
    private final AddTimeCommand addTimeCommand;
    private final RemoveTimeCommand removeTimeCommand;
    private final ClearCommand clearCommand;
    private final ReloadCommand reloadCommand;
    private final HelpCommand helpCommand;

    /**
     * Creates a {@link CommandHandler} wired to all subcommand handlers.
     *
     * @param plugin owning plugin instance (must not be {@code null})
     * @param databaseHandler persistence handler (must not be {@code null})
     * @param timeHandler session time handler (must not be {@code null})
     * @throws NullPointerException if any required dependency is {@code null}
     */
    public CommandHandler(OnlineTimeTracker plugin, DatabaseHandler databaseHandler, TimeHandler timeHandler) {
        Objects.requireNonNull(plugin, "plugin must not be null");
        Objects.requireNonNull(databaseHandler, "databaseHandler must not be null");
        Objects.requireNonNull(timeHandler, "timeHandler must not be null");

        this.checkSelfCommand = new CheckSelfCommand(plugin, timeHandler);
        this.checkOtherCommand = new CheckOtherCommand(plugin, timeHandler);
        this.topCommand = new TopCommand(plugin, timeHandler);
        this.addTimeCommand = new AddTimeCommand(plugin, timeHandler);
        this.removeTimeCommand = new RemoveTimeCommand(plugin, timeHandler);
        this.clearCommand = new ClearCommand(plugin, timeHandler);
        this.reloadCommand = new ReloadCommand(plugin);
        this.helpCommand = new HelpCommand(plugin);
    }

    /**
     * Suggests permitted subcommands, matching online players, or duration hints based on argument position.
     *
     * @param sender command sender, or {@code null}
     * @param cmd executed Bukkit command
     * @param label command alias used
     * @param args current command arguments
     * @return sorted list of tab-completion candidates (never {@code null})
     */
    @Override
    public List<String> onTabComplete(
            @NotNull CommandSender sender,
            @NotNull Command cmd,
            @NotNull String label,
            @NotNull String[] args
    ) {
        if (args.length == 0 || args.length > 2) {
            return Collections.emptyList();
        }

        if (args.length == 1) {
            List<String> candidates = getSubCommands(sender);
            List<String> completions = StringUtil.copyPartialMatches(args[0], candidates, new ArrayList<>());
            Collections.sort(completions);
            return completions;
        }

        // args.length == 2: return null to trigger Bukkit's built-in player name completions
        return canTabCompletePlayer(sender, args[0]) ? null : Collections.emptyList();
    }

    /**
     * Populates first-argument subcommand completions permitted for {@code sender}.
     *
     * @param sender command sender
     * @return completions commands completion list
     */
    private static List<String> getSubCommands(CommandSender sender) {
        List<String> completions = new ArrayList<>();
        if (PermissionHandler.canCheckOthers(sender)) {
            completions.add("check");
        }
        if (PermissionHandler.canTop(sender)) {
            completions.add("top");
        }
        if (PermissionHandler.canAdd(sender)) {
            completions.add("add");
        }
        if (PermissionHandler.canRemove(sender)) {
            completions.add("remove");
        }
        if (PermissionHandler.canClear(sender)) {
            completions.add("clear");
        }
        if (PermissionHandler.canReload(sender)) {
            completions.add("reload");
        }
        if (PermissionHandler.canHelp(sender)) {
            completions.add("help");
            completions.add("info");
        }
        return completions;
    }

    private static boolean canTabCompletePlayer(CommandSender sender, String subCommand) {
        return switch (subCommand.toLowerCase(Locale.ROOT)) {
            case "check" -> PermissionHandler.canCheckOthers(sender);
            case "add" -> PermissionHandler.canAdd(sender);
            case "remove" -> PermissionHandler.canRemove(sender);
            case "clear" -> PermissionHandler.canClear(sender);
            default -> false;
        };
    }

    /**
     * Dispatches {@code /ontime} (and aliases) to the corresponding subcommand handler,
     * catching unexpected runtime failures and returning a clean localized execution error.
     *
     * @param sender command sender, or {@code null}
     * @param cmd executed Bukkit command
     * @param label command alias used
     * @param args command arguments
     * @return always {@code true} as errors and usage are handled directly
     */
    @Override
    public boolean onCommand(
            @NotNull CommandSender sender,
            @NotNull Command cmd,
            @NotNull String label,
            @NotNull String[] args
    ) {
        try {
            if (args == null || args.length == 0) {
                checkSelfCommand.execute(sender);
                return true;
            }
            if (args[0] == null || args[0].isBlank()) {
                MessageHandler.sendError(sender, Constants.ERR_INVALID_COMMAND);
                return true;
            }

            switch (args[0].trim().toLowerCase(Locale.ROOT)) {
                case "check" -> checkOtherCommand.execute(sender, args);
                case "top" -> topCommand.execute(sender);
                case "add" -> addTimeCommand.execute(sender, args);
                case "remove" -> removeTimeCommand.execute(sender, args);
                case "clear" -> clearCommand.execute(sender, args);
                case "reload" -> reloadCommand.execute(sender);
                case "help", "info" -> helpCommand.execute(sender);
                default -> MessageHandler.sendError(sender, Constants.ERR_INVALID_COMMAND);
            }
        } catch (Exception ex) {
            MessageHandler.getLogger().log(Level.WARNING, "Unhandled error while executing /ontime command", ex);
            MessageHandler.sendError(sender, Constants.ERR_EXECUTE);
        }

        return true;
    }
}
