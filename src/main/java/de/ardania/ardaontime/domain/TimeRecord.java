package de.ardania.ardaontime.domain;

import javax.annotation.Nullable;
import java.util.Date;
import java.util.Objects;
import java.util.UUID;

/**
 * Immutable snapshot of a player's stored online time and first join date.
 */
public class TimeRecord {

    private final UUID playerId;
    private final String playerName;
    private final long playTime;
    private final @Nullable Date joinDate;

    /**
     * Creates a new {@link TimeRecord}.
     *
     * @param playerId   player UUID
     * @param playerName last known player name
     * @param playTime   stored playtime in seconds
     * @param joinDate   first join timestamp, or {@code null} if unknown
     */
    public TimeRecord(UUID playerId, String playerName, long playTime, @Nullable Date joinDate) {
        this.playerId = playerId;
        this.playerName = playerName;
        this.playTime = playTime;
        // Defensive copy keeps TimeRecord immutable even though java.util.Date is mutable
        this.joinDate = joinDate == null ? null : new Date(joinDate.getTime());
    }

    /**
     * Returns the player's unique identifier.
     *
     * @return player UUID
     */
    public UUID getPlayerId() {
        return playerId;
    }

    /**
     * Returns the player's last recorded username.
     *
     * @return player name
     */
    public String getPlayerName() {
        return playerName;
    }

    /**
     * Returns the stored playtime in seconds.
     *
     * @return playtime in seconds
     */
    public long getPlaytime() {
        return playTime;
    }

    /**
     * Returns a defensive copy of the player's first join date.
     *
     * @return first join timestamp, or {@code null} if unknown
     */
    public @Nullable Date getJoinDate() {
        return joinDate == null ? null : new Date(joinDate.getTime());
    }

    /**
     * Compares this record with another object by UUID, name, playtime, and join date.
     *
     * @param o object to compare with
     * @return {@code true} if both represent the same player record state
     */
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof TimeRecord that)) return false;
        return playTime == that.playTime
                && Objects.equals(playerId, that.playerId)
                && Objects.equals(playerName, that.playerName)
                && Objects.equals(joinDate, that.joinDate);
    }

    /**
     * Computes a hash code from UUID, name, playtime, and join date.
     *
     * @return hash code
     */
    @Override
    public int hashCode() {
        return Objects.hash(playerId, playerName, playTime, joinDate);
    }

    /**
     * Returns a debug-friendly string representation of this record.
     *
     * @return formatted record summary
     */
    @Override
    public String toString() {
        return "TimeRecord{" +
                "playerId=" + playerId +
                ", playerName='" + playerName + '\'' +
                ", playTime=" + playTime +
                ", joinDate=" + joinDate +
                '}';
    }
}
