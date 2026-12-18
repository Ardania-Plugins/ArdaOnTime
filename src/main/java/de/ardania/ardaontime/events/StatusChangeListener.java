package de.ardania.ardaontime.events;

import com.earth2me.essentials.Essentials;
import net.ess3.api.events.AfkStatusChangeEvent;
import org.apache.commons.lang3.NotImplementedException;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

import javax.annotation.Nullable;
import java.util.Objects;

/**
 * Listens for EssentialsX {@link AfkStatusChangeEvent} transitions to pause and resume playtime tracking.
 */
public class StatusChangeListener implements Listener {

    private final Essentials essentials;

    /**
     * Creates a listener requiring the active {@link Essentials} plugin instance.
     *
     * @param essentials active EssentialsX plugin instance (must not be {@code null})
     * @throws NullPointerException if {@code essentials} is {@code null}
     */
    public StatusChangeListener(Essentials essentials) {
        this.essentials = Objects.requireNonNull(essentials, "essentials must not be null");
    }

    /**
     * Handles EssentialsX AFK state changes.
     *
     * @param event EssentialsX AFK status change event
     * @throws NotImplementedException until session tracking is wired in a later commit
     */
    @EventHandler
    public void onAfkStatusChangeEvent(@Nullable AfkStatusChangeEvent event) {
        // TODO: Pause or resume active playtime tracking when EssentialsX AFK state changes
        throw new NotImplementedException("Not yet implemented");
    }
}
