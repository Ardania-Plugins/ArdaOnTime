package de.ardania.ardaontime.commands;

import de.ardania.ardaontime.OnlineTimeTracker;
import de.ardania.ardaontime.domain.Constants;
import de.ardania.ardaontime.handlers.DatabaseHandler;
import de.ardania.ardaontime.handlers.MessageHandler;
import de.ardania.ardaontime.handlers.PermissionHandler;
import de.ardania.ardaontime.handlers.TimeHandler;
import org.apache.commons.lang3.NotImplementedException;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import javax.annotation.Nullable;
import java.util.Objects;

/**
 * Handles {@code /ontime} to display the invoking player's own tracked online time.
 */
public class CheckSelfCommand {

    private final OnlineTimeTracker plugin;
    private final DatabaseHandler databaseHandler;
    private final TimeHandler timeHandler;

    /**
     * Creates a new {@link CheckSelfCommand}.
     *
     * @param plugin          owning plugin instance (must not be {@code null})
     * @param databaseHandler persistence handler (must not be {@code null})
     * @param timeHandler     session time handler (must not be {@code null})
     * @throws NullPointerException if any dependency is {@code null}
     */
    public CheckSelfCommand(OnlineTimeTracker plugin, DatabaseHandler databaseHandler, TimeHandler timeHandler) {
        this.plugin = Objects.requireNonNull(plugin, "plugin must not be null");
        this.databaseHandler = Objects.requireNonNull(databaseHandler, "databaseHandler must not be null");
        this.timeHandler = Objects.requireNonNull(timeHandler, "timeHandler must not be null");
    }

    /**
     * Executes the self-lookup command for an online {@link Player} sender.
     *
     * @param sender command sender, or {@code null} (no-op)
     */
    public void execute(@Nullable CommandSender sender) {
        if (sender == null) {
            return;
        }
        if (!(sender instanceof Player player)) {
            MessageHandler.sendError(sender, Constants.ERR_CONSOLE);
            return;
        }

        if (!PermissionHandler.canCheck(player)) {
            MessageHandler.sendError(player, Constants.ERR_NO_PERMISSION);
            return;
        }

        // TODO: Query DatabaseHandler asynchronously, add TimeHandler unsaved seconds, and display formatted stats
        throw new NotImplementedException("Not yet implemented");
    }
}
