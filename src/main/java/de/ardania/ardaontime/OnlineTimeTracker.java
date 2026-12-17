package de.ardania.ardaontime;

import com.earth2me.essentials.Essentials;
import de.ardania.ardaontime.handlers.CommandHandler;
import de.ardania.ardaontime.handlers.ConfigHandler;
import de.ardania.ardaontime.handlers.DatabaseHandler;
import de.ardania.ardaontime.handlers.TimeHandler;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;

import javax.annotation.Nullable;

/**
 * Main Spigot plugin entry point for ArdaOnTime.
 */
public class OnlineTimeTracker extends JavaPlugin {

    /**
     * Shared plugin instance for legacy/static handler access.
     */
    public static JavaPlugin PLUGIN;

    /**
     * Optional EssentialsX plugin instance, or {@code null} if not installed.
     */
    public static Essentials essentials;

    private DatabaseHandler databaseHandler;
    private TimeHandler timeHandler;
    private CommandHandler commandHandler;

    /**
     * Creates the main plugin instance invoked by the Bukkit/Spigot loader.
     */
    public OnlineTimeTracker() {
    }

    /**
     * Initializes configuration, handlers, commands, and optional EssentialsX integration.
     */
    @Override
    public void onEnable() {
        PLUGIN = this;
        saveDefaultConfig();
        ConfigHandler.refreshConfig();

        databaseHandler = new DatabaseHandler();
        timeHandler = new TimeHandler(databaseHandler);
        commandHandler = new CommandHandler(this, databaseHandler, timeHandler);

        // Register executor and tab completer for the base /ardaontime command
        PluginCommand ardaOnTimeCommand = getCommand("ardaontime");
        if (ardaOnTimeCommand != null) {
            ardaOnTimeCommand.setExecutor(commandHandler);
            ardaOnTimeCommand.setTabCompleter(commandHandler);
        }

        // EssentialsX is optional and only used for AFK state detection
        PluginManager pluginManager = getServer().getPluginManager();
        if (pluginManager.isPluginEnabled("Essentials")) {
            essentials = (Essentials) pluginManager.getPlugin("Essentials");
        } else {
            essentials = null;
        }
    }

    /**
     * Schedules a task on the Bukkit asynchronous thread pool.
     *
     * @param task runnable to execute asynchronously
     */
    public void runAsync(Runnable task) {
        if (task == null || !isEnabled()) {
            return;
        }
        getServer().getScheduler().runTaskAsynchronously(this, task);
    }

    /**
     * Executes a task on the Bukkit main server thread.
     *
     * @param task runnable to execute synchronously
     */
    public void runSync(Runnable task) {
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
     * Reloads configuration and asynchronously reinitializes the database pool.
     *
     * @param onComplete optional callback executed on the main thread after reload finishes
     */
    public void reloadPluginAsync(@Nullable Runnable onComplete) {
        ConfigHandler.reload();
        if (timeHandler != null) {
            timeHandler.startAutoSaveTask(this);
        }
        runAsync(() -> {
            if (databaseHandler != null) {
                databaseHandler.closeConnection();
                databaseHandler.init();
            }
            if (onComplete != null) {
                runSync(onComplete);
            }
        });
    }

    /**
     * Flushes pending session times and shuts down the database connection pool.
     */
    @Override
    public void onDisable() {
        if (timeHandler != null) {
            timeHandler.saveAllAndClear();
        }
        if (databaseHandler != null) {
            databaseHandler.closeConnection();
        }
        essentials = null;
    }
}
