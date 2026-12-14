package de.ardania.ardaontime.events;

import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

public class PlayerConnectionListener implements Listener {

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        //TODO: Add Timestamp to cache
        //TODO: Save initial record if not exists

        //databaseHandler.initPlayer(event.getPlayer());
        //timeHandler.putTimeInCache(event.getPlayer().getUniqueId(), Instant.now());
        //if (configHandler.isPluginDebugging()){
        //    Bukkit.getLogger().info(String.format(configHandler.PlayerJoin(), event.getPlayer().getName()));
        //}
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        //TODO: Save time delta to record if timestamp not null
        //TODO: Remove player from cache

        //timeHandler.savePlayerTime(event.getPlayer().getUniqueId());
        //if (configHandler.isPluginDebugging()){
        //    Bukkit.getLogger().info(String.format(configHandler.PlayerQuit(), event.getPlayer().getName()));
        //}
    }
}
