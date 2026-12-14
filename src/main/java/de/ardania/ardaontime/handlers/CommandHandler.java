package de.ardania.ardaontime.handlers;

import org.bukkit.command.*;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

public class CommandHandler implements CommandExecutor, TabCompleter {
    // Tab completion
    public List<String> onTabComplete(CommandSender sender, Command cmd, String label, String[] args) {
        List<String> completions = new ArrayList<>();

        if (args.length == 1) {
            completions.add("help");
            completions.add("speedup");

            if (sender.isOp() || sender.hasPermission("ardacarts.*")) {
                completions.add("slowdown");
                completions.add("reload");
                completions.add("version");
            }
        }

        return completions;
    }

    // Valid command handling
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {

        if (!(sender instanceof Player || sender instanceof ConsoleCommandSender))
            return false;

        if (args.length < 1 || (args[0].isEmpty())) {
            // TODO: Show ontime of sender (if player)!
            // Send invalid command message
            //MessageHandler.informPassengers(sender, MessageType.InvalidCommand);
            return true;
        }

        //TODO: if args length < 3 -> show error!

        switch (args[0]) {
            case "check": {
                //TODO: Show ontime of other player
                //CheckOtherCommand.Execute(sender);
                break;
            }
            default: {
                // Send invalid command message
                //MessageHandler.informPassengers(sender, MessageType.InvalidCommand);
                break;
            }
        }

        return true;
    }
}
