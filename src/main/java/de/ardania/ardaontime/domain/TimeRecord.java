package de.ardania.ardaontime.domain;

import javax.annotation.Nullable;
import java.util.Date;
import java.util.UUID;

public class TimeRecord {

    private UUID playerId;
    private String playerName;
    private long playTime;
    private @Nullable Date joinDate;

    public TimeRecord(UUID playerId, String playerName, long playTime, @Nullable Date joinDate) {
        this.playerId = playerId;
        this.playerName = playerName;
        this.playTime = playTime;
        this.joinDate = joinDate;
    }

    public UUID getPlayerId(){
        return playerId;
    }

    public String getPlayerName() {
        return playerName;
    }

    public long getPlaytime() {
        return playTime;
    }

    public @Nullable Date getJoinDate(){
        return joinDate;
    }
}
