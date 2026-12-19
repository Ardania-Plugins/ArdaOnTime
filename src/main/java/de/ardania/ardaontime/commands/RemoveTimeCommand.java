package de.ardania.ardaontime.commands;

import de.ardania.ardaontime.OnlineTimeTracker;
import de.ardania.ardaontime.domain.Constants;
import de.ardania.ardaontime.handlers.MessageHandler;
import de.ardania.ardaontime.handlers.PermissionHandler;
import de.ardania.ardaontime.handlers.TimeHandler;
import de.ardania.ardaontime.utils.TimeArgumentParser;
import de.ardania.ardaontime.utils.TimeArgumentParser.TimeParseResult;
import de.ardania.ardaontime.utils.TimeUtils;
import org.apache.commons.lang3.NotImplementedException;
import org.bukkit.command.CommandSender;

import java.util.Arrays;
import java.util.Objects;

/**
 * Handles {@code /ontime remove <player> <time>} to validate permissions and unit-suffixed duration
 * tokens before subtracting playtime from a player record.
 */
public class RemoveTimeCommand {

    private final OnlineTimeTracker plugin;
    private final TimeHandler timeHandler;

    /**
     * Creates a new {@link RemoveTimeCommand}.
     *
     * @param plugin owning plugin instance (must not be {@code null})
     * @param timeHandler session time handler (must not be {@code null})
     * @throws NullPointerException if any dependency is {@code null}
     */
    public RemoveTimeCommand(OnlineTimeTracker plugin, TimeHandler timeHandler) {
        this.plugin = Objects.requireNonNull(plugin, "plugin must not be null");
        this.timeHandler = Objects.requireNonNull(timeHandler, "timeHandler must not be null");
    }

    /**
     * Validates sender authorization, player target, and duration tokens before delegating
     * persistence updates.
     *
     * @param sender command sender, or {@code null} (no-op)
     * @param args  arguments ({@code args[1]} player name, {@code args[2..]} duration tokens)
     */
    public void execute(CommandSender sender, String[] args) {
        if (sender == null) {
            return;
        }
        if (!PermissionHandler.canRemove(sender)) {
            MessageHandler.sendError(sender, Constants.ERR_NO_PERMISSION);
            return;
        }

        if (args == null || args.length < 3 || args[1] == null || args[1].isBlank()) {
            MessageHandler.sendError(sender, Constants.ERR_MISSING_ARGS);
            return;
        }

        String targetName = args[1];

        String[] timeArgs = Arrays.copyOfRange(args, 2, args.length);
        TimeParseResult parsed = TimeArgumentParser.parse(timeArgs);
        if (parsed.hasError()) {
            MessageHandler.sendError(sender, parsed.errorConfigKey());
            return;
        }
        if (parsed.seconds() <= 0) {
            MessageHandler.sendError(sender, Constants.ERR_NOT_AN_INTEGER); //TODO: Add constant for negative amount error message
            return;
        }
        if (parsed.seconds() > TimeUtils.SECONDS_PER_YEAR) {
            MessageHandler.sendError(sender, Constants.ERR_AMOUNT_HIGHER_THAN_MAX_ADD);
            return;
        }

        // TODO: Use TimeHandler to remove time and send feedback
        throw new NotImplementedException("Not yet implemented");
    }
}
