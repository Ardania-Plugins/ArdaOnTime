package de.ardania.ardaontime.commands;

import de.ardania.ardaontime.OnlineTimeTracker;
import de.ardania.ardaontime.domain.Constants;
import de.ardania.ardaontime.handlers.ConfigHandler;
import de.ardania.ardaontime.handlers.DatabaseHandler;
import de.ardania.ardaontime.handlers.MessageHandler;
import de.ardania.ardaontime.handlers.PermissionHandler;
import de.ardania.ardaontime.handlers.TimeHandler;
import de.ardania.ardaontime.handlers.TimeHandler.TimeParseResult;
import de.ardania.ardaontime.utils.PlayerNameUtils;
import de.ardania.ardaontime.utils.TimeUtils;
import org.apache.commons.lang3.NotImplementedException;
import org.bukkit.command.CommandSender;

import javax.annotation.Nullable;
import java.util.Arrays;
import java.util.Objects;

/**
 * Handles {@code /ontime add <player> <time>} to validate permissions and unit-suffixed duration
 * tokens and add playtime to a player record.
 */
public class AddTimeCommand {

    private final OnlineTimeTracker plugin;
    private final DatabaseHandler databaseHandler;
    private final TimeHandler timeHandler;

    /**
     * Creates a new {@link AddTimeCommand}.
     *
     * @param plugin          owning plugin instance (must not be {@code null})
     * @param databaseHandler persistence handler (must not be {@code null})
     * @param timeHandler     session time handler (must not be {@code null})
     * @throws NullPointerException if any dependency is {@code null}
     */
    public AddTimeCommand(OnlineTimeTracker plugin, DatabaseHandler databaseHandler, TimeHandler timeHandler) {
        this.plugin = Objects.requireNonNull(plugin, "plugin must not be null");
        this.databaseHandler = Objects.requireNonNull(databaseHandler, "databaseHandler must not be null");
        this.timeHandler = Objects.requireNonNull(timeHandler, "timeHandler must not be null");
    }

    /**
     * Validates sender authorization, player target, and duration tokens before delegating
     * persistence updates.
     *
     * @param sender command sender, or {@code null} (no-op)
     * @param args   command arguments ({@code args[1]} player name, {@code args[2..]} duration tokens)
     */
    public void execute(@Nullable CommandSender sender, @Nullable String[] args) {
        if (sender == null) {
            return;
        }
        if (!PermissionHandler.canAdd(sender)) {
            MessageHandler.sendError(sender, Constants.ERR_NO_PERMISSION);
            return;
        }

        if (args == null || args.length < 3 || args[1] == null || args[1].isBlank()) {
            MessageHandler.sendError(sender, Constants.ERR_MISSING_ARGS);
            return;
        }
        String targetName = PlayerNameUtils.sanitizePlayerName(args[1]);
        if (targetName == null) {
            MessageHandler.sendError(sender, Constants.ERR_PLAYER_NOT_FOUND);
            return;
        }

        String[] timeArgs = Arrays.copyOfRange(args, 2, args.length);
        TimeParseResult parsed = TimeHandler.parseTime(timeArgs);
        if (!parsed.isValid()) {
            MessageHandler.sendError(sender, parsed.errorConfigKey());
            return;
        }
        Long maxAddSeconds = TimeUtils.yearsToSeconds(ConfigHandler.getMaxAddYears());
        if (maxAddSeconds != null && parsed.seconds() > maxAddSeconds) {
            MessageHandler.sendError(sender, Constants.ERR_AMOUNT_HIGHER_THAN_MAX_ADD);
            return;
        }

        // TODO: Resolve target player, call timeHandler.addTime(...) asynchronously, and send feedback
        throw new NotImplementedException("Not yet implemented");
    }
}
