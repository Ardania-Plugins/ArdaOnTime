package de.ardania.ardaontime.commands;

import de.ardania.ardaontime.OnlineTimeTracker;
import de.ardania.ardaontime.domain.Constants;
import de.ardania.ardaontime.handlers.DatabaseHandler;
import de.ardania.ardaontime.handlers.MessageHandler;
import de.ardania.ardaontime.handlers.PermissionHandler;
import de.ardania.ardaontime.handlers.TimeHandler;
import de.ardania.ardaontime.utils.PlayerNameUtils;
import org.apache.commons.lang3.NotImplementedException;
import org.bukkit.command.CommandSender;

import javax.annotation.Nullable;
import java.util.Objects;

/**
 * Handles {@code /ontime check <player>} to inspect another player's tracked online time.
 */
public class CheckOtherCommand {

    private final OnlineTimeTracker plugin;
    private final DatabaseHandler databaseHandler;
    private final TimeHandler timeHandler;

    /**
     * Creates a new {@link CheckOtherCommand}.
     *
     * @param plugin          owning plugin instance (must not be {@code null})
     * @param databaseHandler persistence handler (must not be {@code null})
     * @param timeHandler     session time handler (must not be {@code null})
     * @throws NullPointerException if any dependency is {@code null}
     */
    public CheckOtherCommand(OnlineTimeTracker plugin, DatabaseHandler databaseHandler, TimeHandler timeHandler) {
        this.plugin = Objects.requireNonNull(plugin, "plugin must not be null");
        this.databaseHandler = Objects.requireNonNull(databaseHandler, "databaseHandler must not be null");
        this.timeHandler = Objects.requireNonNull(timeHandler, "timeHandler must not be null");
    }

    /**
     * Executes the player lookup command after verifying permissions and target player name.
     *
     * @param sender command sender, or {@code null} (no-op)
     * @param args   command arguments ({@code args[1]} must be non-blank player name)
     */
    public void execute(@Nullable CommandSender sender, @Nullable String[] args) {
        if (sender == null) {
            return;
        }
        if (!PermissionHandler.canCheckOthers(sender)) {
            MessageHandler.sendError(sender, Constants.ERR_NO_PERMISSION);
            return;
        }

        if (args == null || args.length < 2 || args[1] == null || args[1].isBlank()) {
            MessageHandler.sendError(sender, Constants.ERR_MISSING_ARGS);
            return;
        }
        String targetName = PlayerNameUtils.sanitizePlayerName(args[1]);
        if (targetName == null) {
            MessageHandler.sendError(sender, Constants.ERR_PLAYER_NOT_FOUND);
            return;
        }

        // TODO: Query DatabaseHandler asynchronously, add TimeHandler unsaved seconds, and display formatted stats
        throw new NotImplementedException("Not yet implemented");
    }
}
