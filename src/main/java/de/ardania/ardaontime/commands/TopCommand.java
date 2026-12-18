package de.ardania.ardaontime.commands;

import de.ardania.ardaontime.OnlineTimeTracker;
import de.ardania.ardaontime.domain.Constants;
import de.ardania.ardaontime.handlers.DatabaseHandler;
import de.ardania.ardaontime.handlers.MessageHandler;
import de.ardania.ardaontime.handlers.PermissionHandler;
import de.ardania.ardaontime.handlers.TimeHandler;
import org.apache.commons.lang3.NotImplementedException;
import org.bukkit.command.CommandSender;

import javax.annotation.Nullable;
import java.util.Objects;

/**
 * Handles {@code /ontime top} to display the playtime leaderboard.
 */
public class TopCommand {

    private final OnlineTimeTracker plugin;
    private final DatabaseHandler databaseHandler;
    private final TimeHandler timeHandler;

    /**
     * Creates a new {@link TopCommand}.
     *
     * @param plugin          owning plugin instance (must not be {@code null})
     * @param databaseHandler persistence handler (must not be {@code null})
     * @param timeHandler     session time handler (must not be {@code null})
     * @throws NullPointerException if any dependency is {@code null}
     */
    public TopCommand(OnlineTimeTracker plugin, DatabaseHandler databaseHandler, TimeHandler timeHandler) {
        this.plugin = Objects.requireNonNull(plugin, "plugin must not be null");
        this.databaseHandler = Objects.requireNonNull(databaseHandler, "databaseHandler must not be null");
        this.timeHandler = Objects.requireNonNull(timeHandler, "timeHandler must not be null");
    }

    /**
     * Executes the leaderboard command after verifying sender authorization.
     *
     * @param sender command sender, or {@code null} (no-op)
     */
    public void execute(@Nullable CommandSender sender) {
        if (sender == null) {
            return;
        }
        if (!PermissionHandler.canTop(sender)) {
            MessageHandler.sendError(sender, Constants.ERR_NO_PERMISSION);
            return;
        }

        // TODO: Fetch top entries from DatabaseHandler, merge live session seconds, and send formatted leaderboard
        throw new NotImplementedException("Not yet implemented");
    }
}
