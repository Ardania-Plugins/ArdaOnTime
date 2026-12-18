package de.ardania.ardaontime;

import com.earth2me.essentials.Essentials;
import de.ardania.ardaontime.events.PlayerConnectionListener;
import de.ardania.ardaontime.events.StatusChangeListener;
import de.ardania.ardaontime.handlers.CommandHandler;
import de.ardania.ardaontime.handlers.ConfigHandler;
import de.ardania.ardaontime.handlers.DatabaseHandler;
import de.ardania.ardaontime.handlers.MessageHandler;
import de.ardania.ardaontime.handlers.TimeHandler;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;

import javax.annotation.Nullable;
import java.util.logging.Level;

/**
 * Main Spigot plugin entry point for ArdaOnTime.
 * <p>
 * Coordinates handler initialization, {@code /ardaontime} command registration,
 * optional EssentialsX integration, scheduler dispatchers, and graceful shutdown.
 */
public class OnlineTimeTracker extends JavaPlugin {

    /** Shared plugin instance for legacy/static handler access. */
    public static @Nullable JavaPlugin PLUGIN;

    /** Optional EssentialsX plugin instance, or {@code null} if not installed or disabled. */
    private @Nullable Essentials essentials;

    private @Nullable DatabaseHandler databaseHandler;
    private @Nullable TimeHandler timeHandler;
    private @Nullable CommandHandler commandHandler;

    /**
     * Creates the main plugin instance invoked by the Bukkit/Spigot loader.
     */
    public OnlineTimeTracker() {
    }

    /**
     * Initializes configuration, runtime handlers, commands, and optional EssentialsX integration.
     */
    @Override
    public void onEnable() {
        PLUGIN = this;
        saveDefaultConfig();
        ConfigHandler.refreshConfig();

        databaseHandler = new DatabaseHandler();
        timeHandler = new TimeHandler(databaseHandler);
        commandHandler = new CommandHandler(this, databaseHandler, timeHandler);

        registerBaseCommand();

        PluginManager pluginManager = getServer().getPluginManager();
        essentials = resolveEssentialsPlugin(pluginManager);

        registerEvents(pluginManager);
        // TODO: Track already online players, start auto-save task, and initialize database asynchronously
    }

    /**
     * Binds {@link CommandHandler} as executor and tab completer for {@code /ardaontime}.
     */
    private void registerBaseCommand() {
        PluginCommand ardaOnTimeCommand = getCommand("ardaontime");
        if (ardaOnTimeCommand == null) {
            getLogger().warning("Command 'ardaontime' is missing from plugin.yml; commands will be unavailable.");
            return;
        }
        ardaOnTimeCommand.setExecutor(commandHandler);
        ardaOnTimeCommand.setTabCompleter(commandHandler);
    }

    /**
     * Looks up the optional EssentialsX plugin safely if enabled on the server.
     *
     * @param pluginManager Bukkit plugin manager
     * @return enabled {@link Essentials} instance, or {@code null} if absent or incompatible
     */
    private static @Nullable Essentials resolveEssentialsPlugin(@Nullable PluginManager pluginManager) {
        if (pluginManager == null || !pluginManager.isPluginEnabled("Essentials")) {
            return null;
        }
        Plugin rawPlugin = pluginManager.getPlugin("Essentials");
        if (rawPlugin instanceof Essentials resolved) {
            return resolved;
        }
        return null;
    }

    /**
     * Registers join/quit listeners and, when EssentialsX is enabled, AFK status listeners.
     *
     * @param pluginManager Bukkit plugin manager
     */
    private void registerEvents(@Nullable PluginManager pluginManager) {
        if (pluginManager == null) {
            return;
        }
        // TODO: Inject TimeHandler and AFK state predicate into listeners
        pluginManager.registerEvents(new PlayerConnectionListener(), this);
        if (essentials != null) {
            pluginManager.registerEvents(new StatusChangeListener(essentials), this);
        }
    }

    /**
     * Schedules a task on the Bukkit asynchronous thread pool when the plugin is enabled.
     *
     * @param task runnable to execute asynchronously, or {@code null} (no-op)
     */
    public void runAsync(@Nullable Runnable task) {
        if (task == null || !isEnabled()) {
            return;
        }
        getServer().getScheduler().runTaskAsynchronously(this, task);
    }

    /**
     * Executes a task immediately if already on the primary server thread, or schedules it synchronously.
     *
     * @param task runnable to execute synchronously, or {@code null} (no-op)
     */
    public void runSync(@Nullable Runnable task) {
        if (task == null || !isEnabled()) {
            return;
        }
        if (getServer().isPrimaryThread()) {
            task.run();
        } else {
            getServer().getScheduler().runTask(this, task);
        }
    }

    /**
     * Reloads configuration and asynchronously reinitializes the database pool, invoking {@code onComplete}
     * on the main server thread even if configuration or pool reload logs an error.
     *
     * @param onComplete optional callback executed on the main thread after reload completes
     */
    public void reloadPluginAsync(@Nullable Runnable onComplete) {
        ConfigHandler.reload();
        if (timeHandler != null) {
            timeHandler.startAutoSaveTask(this);
        }
        runAsync(() -> {
            try {
                if (databaseHandler != null) {
                    databaseHandler.closeConnection();
                    databaseHandler.init();
                }
            } catch (RuntimeException ex) {
                MessageHandler.getLogger().log(Level.WARNING, "Failed to reinitialize database during reload", ex);
            } finally {
                if (onComplete != null) {
                    runSync(onComplete);
                }
            }
        });
    }

    /**
     * Flushes pending session times and closes the database connection pool cleanly on plugin shutdown.
     */
    @Override
    public void onDisable() {
        try {
            if (timeHandler != null) {
                timeHandler.saveAllAndClear();
            }
        } finally {
            try {
                if (databaseHandler != null) {
                    databaseHandler.closeConnection();
                }
            } finally {
                essentials = null;
                PLUGIN = null;
            }
        }
    }
}
