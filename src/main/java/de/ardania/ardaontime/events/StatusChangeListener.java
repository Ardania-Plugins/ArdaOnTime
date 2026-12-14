package de.ardania.ardaontime.events;

import net.ess3.api.events.AfkStatusChangeEvent;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

public class StatusChangeListener implements Listener {

    @EventHandler
    public void onAfkStatusChangeEvent(AfkStatusChangeEvent event) {
        //TODO: On start afk -> save time, set timestamp to NULL
        //TODO: On end afk -> set timestamp
        //if (essentials.getUser(event.getAffected().getBase()).isAfk()) {
        //    databaseHandler.initPlayer(event.getAffected().getBase());
        //    if (configHandler.isPluginDebugging()){
        //        Bukkit.getLogger().info(String.format(configHandler.playerIsNotAFK(), event.getAffected().getName()));
        //    }
        //} else {
        //    timeHandler.savePlayerTime(event.getAffected().getBase().getUniqueId());
        //    if (configHandler.isPluginDebugging()){
        //        Bukkit.getLogger().info(String.format(configHandler.playerIsAFK(), event.getAffected().getName()));
        //    }
        //}
    }
}
