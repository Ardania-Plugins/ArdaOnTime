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

import javax.annotation.Nullable;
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
     * Creates a {@link CommandHandler} wired to all subcommand handlers.
     *
     * @param plugin          owning plugin instance (must not be {@code null})
     * @param databaseHandler persistence handler (must not be {@code null})
     * @param timeHandler     session time handler (must not be {@code null})
     * @throws NullPointerException if any required dependency is {@code null}
     */
    public CommandHandler(OnlineTimeTracker plugin, DatabaseHandler databaseHandler, TimeHandler timeHandler) {
        Objects.requireNonNull(plugin, "plugin must not be null");
        Objects.requireNonNull(databaseHandler, "databaseHandler must not be null");
        Objects.requireNonNull(timeHandler, "timeHandler must not be null");

        this.checkSelfCommand = new CheckSelfCommand(plugin, databaseHandler, timeHandler);
        this.checkOtherCommand = new CheckOtherCommand(plugin, databaseHandler, timeHandler);
        this.topCommand = new TopCommand(plugin, databaseHandler, timeHandler);
        this.addTimeCommand = new AddTimeCommand(plugin, databaseHandler, timeHandler);
        this.removeTimeCommand = new RemoveTimeCommand(plugin, databaseHandler, timeHandler);
        this.clearCommand = new ClearCommand(plugin, databaseHandler, timeHandler);
        this.reloadCommand = new ReloadCommand(plugin);
        this.helpCommand = new HelpCommand(plugin);
    }

    /**
     * Suggests permitted subcommands, matching online players, or duration hints based on argument position.
     *
     * @param sender command sender, or {@code null}
     * @param cmd    executed Bukkit command
     * @param label  command alias used
     * @param args   current command arguments
     * @return sorted list of tab-completion candidates (never {@code null})
     */
    @Override
    public List<String> onTabComplete(
            @Nullable CommandSender sender,
            @Nullable Command cmd,
            @Nullable String label,
            @Nullable String[] args
    ) {
        List<String> completions = new ArrayList<>();
        if (sender == null || args == null || args.length == 0) {
            return completions;
        }

        if (args.length == 1) {
            completeSubCommands(sender, lowerOrEmpty(args[0]), completions);
        } else if (args.length == 2) {
            completePlayerNames(sender, lowerOrEmpty(args[0]), lowerOrEmpty(args[1]), completions);
        } else if (args.length <= 6) {
            completeTimeHints(sender, lowerOrEmpty(args[0]), lowerOrEmpty(args[args.length - 1]), completions);
        }

        Collections.sort(completions);
        return completions;
    }

    /**
     * Populates first-argument subcommand completions permitted for {@code sender}.
     *
     * @param sender      command sender
     * @param prefix      lowercase typed prefix
     * @param completions destination completion list
     */
    private static void completeSubCommands(CommandSender sender, String prefix, List<String> completions) {
        addIfPermittedAndMatches(completions, "check", prefix, PermissionHandler.canCheckOthers(sender));
        addIfPermittedAndMatches(completions, "top", prefix, PermissionHandler.canTop(sender));
        addIfPermittedAndMatches(completions, "add", prefix, PermissionHandler.canAdd(sender));
        addIfPermittedAndMatches(completions, "remove", prefix, PermissionHandler.canRemove(sender));
        addIfPermittedAndMatches(completions, "clear", prefix, PermissionHandler.canClear(sender));
        addIfPermittedAndMatches(completions, "reload", prefix, PermissionHandler.canReload(sender));
        addIfPermittedAndMatches(completions, "help", prefix, PermissionHandler.canHelp(sender));
        addIfPermittedAndMatches(completions, "info", prefix, PermissionHandler.canHelp(sender));
    }

    /**
     * Populates matching online player names when the subcommand expects a target player.
     *
     * @param sender      command sender
     * @param subCommand  lowercase subcommand name
     * @param prefix      lowercase player name prefix
     * @param completions destination completion list
     */
    private static void completePlayerNames(
            CommandSender sender,
            String subCommand,
            String prefix,
            List<String> completions
    ) {
        boolean allowed = switch (subCommand) {
            case "check" -> PermissionHandler.canCheckOthers(sender);
            case "add" -> PermissionHandler.canAdd(sender);
            case "remove" -> PermissionHandler.canRemove(sender);
            case "clear" -> PermissionHandler.canClear(sender);
            default -> false;
        };
        if (!allowed) {
            return;
        }
        for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
            String playerName = onlinePlayer.getName();
            if (playerName.toLowerCase(Locale.ROOT).startsWith(prefix)) {
                completions.add(playerName);
            }
        }
    }

    /**
     * Populates example duration unit tokens ({@code d/h/m/s}) for {@code add} and {@code remove}.
     *
     * @param sender      command sender
     * @param subCommand  lowercase subcommand name
     * @param prefix      lowercase duration token prefix
     * @param completions destination completion list
     */
    private static void completeTimeHints(
            CommandSender sender,
            String subCommand,
            String prefix,
            List<String> completions
    ) {
        boolean allowed = ("add".equals(subCommand) && PermissionHandler.canAdd(sender))
                || ("remove".equals(subCommand) && PermissionHandler.canRemove(sender));
        if (!allowed) {
            return;
        }
        for (String hint : TIME_HINTS) {
            if (hint.startsWith(prefix)) {
                completions.add(hint);
            }
        }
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
     * Normalizes an optional command argument into lowercase, returning {@code ""} if {@code null}.
     *
     * @param value raw argument string or {@code null}
     * @return lowercase string
     */
    private static String lowerOrEmpty(@Nullable String value) {
        return value == null ? "" : value.toLowerCase(Locale.ROOT);
    }

    /**
     * Dispatches {@code /ardaontime} (and aliases) to the corresponding subcommand handler,
     * catching unexpected runtime failures and returning a clean localized execution error.
     *
     * @param sender command sender, or {@code null}
     * @param cmd    executed Bukkit command
     * @param label  command alias used
     * @param args   command arguments
     * @return always {@code true} as errors and usage are handled directly
     */
    @Override
    public boolean onCommand(
            @Nullable CommandSender sender,
            @Nullable Command cmd,
            @Nullable String label,
            @Nullable String[] args
    ) {
        if (sender == null) {
            return true;
        }
        try {
            if (args == null || args.length == 0 || args[0] == null || args[0].isBlank()) {
                checkSelfCommand.execute(sender);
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
        } catch (RuntimeException ex) {
            MessageHandler.getLogger().log(Level.WARNING, "Unhandled error while executing /ontime command", ex);
            MessageHandler.sendError(sender, Constants.ERR_EXECUTE);
        }

        return true;
    }
}
