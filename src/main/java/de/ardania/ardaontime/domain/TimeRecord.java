package de.ardania.ardaontime.domain;

import javax.annotation.Nullable;
import java.util.Date;
import java.util.Objects;
import java.util.UUID;

/**
 * Immutable value object representing a player's persisted playtime record and optional first join date.
 * <p>
 * Enforces non-null identity on construction
 */
public class TimeRecord {

    private final UUID playerId;
    private final String playerName;
    private final long playTime;
    private final @Nullable Date joinDate;

    /**
     * Creates a validated {@link TimeRecord}.
     *
     * @param playerId player UUID (must not be {@code null})
     * @param playerName last recorded player name (must not be {@code null} or blank)
     * @param playTime accumulated playtime in seconds (must be {@code >= 0})
     * @param joinDate first join timestamp, or {@code null} if unknown
     * @throws NullPointerException if {@code playerId} is {@code null}
     */
    public TimeRecord(UUID playerId, String playerName, long playTime, @Nullable Date joinDate) {
        this.playerId = Objects.requireNonNull(playerId, "playerId must not be null");
        this.playerName = playerName;
        this.playTime = playTime;
        this.joinDate = joinDate;
    }

    /**
     * Returns the player's unique identifier.
     *
     * @return non-null player UUID
     */
    public UUID getPlayerId() {
        return playerId;
    }

    /**
     * Returns the player's last recorded username.
     *
     * @return non-blank player name
     */
    public String getPlayerName() {
        return playerName;
    }

    /**
     * Returns the stored playtime in seconds.
     *
     * @return non-negative playtime in seconds
     */
    public long getPlaytime() {
        return playTime;
    }

    /**
     * Returns the player's first join date, or {@code null} if unknown.
     *
     * @return first join timestamp, or {@code null}
     */
    public @Nullable Date getJoinDate() {
        return joinDate;
    }
}
