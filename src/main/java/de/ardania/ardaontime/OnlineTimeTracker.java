package de.ardania.ardaontime;

import com.earth2me.essentials.Essentials;
import de.ardania.ardaontime.events.PlayerConnectionListener;
import de.ardania.ardaontime.events.StatusChangeListener;
import de.ardania.ardaontime.handlers.CommandHandler;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

public class OnlineTimeTracker extends JavaPlugin {

    private final CommandHandler commands = new CommandHandler();

    public static JavaPlugin PLUGIN;
    public static Essentials essentials;

    public void onEnable(){
        PLUGIN = this;
        saveDefaultConfig();

        // Register commands
        PluginCommand ardaOnTimeCommand = getCommand("ardaontime");
        if(ardaOnTimeCommand == null)
            return;

        ardaOnTimeCommand.setExecutor(commands);
        ardaOnTimeCommand.setTabCompleter(commands);

        boolean hasEssentials = getServer().getPluginManager().getPlugin("Essentials") != null;

        if (hasEssentials) {
            essentials = (Essentials) Essentials.getProvidingPlugin(Essentials.class);
        }

        // getServer().getPluginManager().registerEvents(new SpecialItemListener(essentials), this);
    }

    private void registerEvents() {
        getServer().getPluginManager().registerEvents(new PlayerConnectionListener(), this);
        getServer().getPluginManager().registerEvents(new StatusChangeListener(), this);
    }

    public void onDisable() {
        //TODO: save all where timestamps are not NULL
        //timeHandler.saveAllPlayerTime();
        //databaseHandler.closeConnection();
    }
}
