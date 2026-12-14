package de.ardania.ardaontime.commands;

import org.bukkit.command.CommandSender;

public class CheckOtherCommand {
    public static void Execute(CommandSender sender) {
        if (!sender.isOp() && !sender.hasPermission("ardaontime.checkother")) {
            // Deny command
            //MessageHandler.informPassengers(sender, MessageType.NoPermission);
            return;
        }
        // List all commands
        //MessageHandler.informPassengers(sender, MessageType.Help);
    }
}
