package de.ardania.ardaontime.events;

import org.apache.commons.lang3.NotImplementedException;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import javax.annotation.Nullable;

/**
 * Listens for Bukkit {@link PlayerJoinEvent} and {@link PlayerQuitEvent} notifications
 * to start and finalize per-player playtime session tracking.
 */
public class PlayerConnectionListener implements Listener {

    /**
     * Creates a new {@link PlayerConnectionListener}.
     */
    public PlayerConnectionListener() {
    }

    /**
     * Handles player join events to register session start timestamps and initialize DB rows.
     *
     * @param event Bukkit player join event
     * @throws NotImplementedException until session tracking is implemented in a later commit
     */
    @EventHandler
    public void onPlayerJoin(@Nullable PlayerJoinEvent event) {
        //TODO: Add Timestamp to cache
        //TODO: Save initial record if not exists
        throw new NotImplementedException("Not yet implemented");
    }

    /**
     * Handles player quit events to flush accrued session playtime and clean up cache state.
     *
     * @param event Bukkit player quit event
     * @throws NotImplementedException until session tracking is implemented in a later commit
     */
    @EventHandler
    public void onPlayerQuit(@Nullable PlayerQuitEvent event) {
        //TODO: Save time delta to record if timestamp not null
        //TODO: Remove player from cache
        throw new NotImplementedException("Not yet implemented");
    }
}
