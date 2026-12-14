package de.ardania.ardaontime.handlers;

import de.ardania.ardaontime.domain.Constants;
import org.bukkit.entity.Player;

public class MessageHandler {

    protected void SendMessage(Player player, String message) {
        //nur ein Beispiel, TODO: Implement correctly
        String joinMsgFormat = ConfigHandler.getConfigMessage(Constants.DEBUG_PLAYER_JOIN);
    }
}
