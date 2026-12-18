package de.ardania.ardaontime.handlers;

import de.ardania.ardaontime.commands.HelpCommand;
import de.ardania.ardaontime.domain.Constants;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link MessageHandler} null-safety and format resilience,
 * as well as {@link HelpCommand} modular formatting.
 */
class MessageHandlerTest {

    private static final String BROKEN_FORMAT_KEY = "BrokenFormat";

    /**
     * Initializes an in-memory YAML configuration before each test.
     */
    @BeforeEach
    void setUp() {
        YamlConfiguration config = new YamlConfiguration();
        config.set(Constants.PLUGIN_PREFIX, "OnTime");
        config.set(Constants.INFO_CONFIG_RELOADED, "Config reloaded for %s");
        config.set(BROKEN_FORMAT_KEY, "%d %d");
        config.set(Constants.HELP_PAGE, "Help Page");
        config.set(Constants.PLAYER, "Player");
        config.set(Constants.TIME, "Time");
        ConfigHandler.setConfig(config);
    }

    /** Verifies {@link MessageHandler} gracefully handles null inputs and broken format strings. */
    @Test
    void messagingMethodsAreNullSafeAndIsolateFormatErrors() {
        CommandSender sender = Mockito.mock(CommandSender.class);

        assertDoesNotThrow(() -> MessageHandler.sendMessage(null, "hi"));
        assertDoesNotThrow(() -> MessageHandler.sendMessage(sender, null));
        assertDoesNotThrow(() -> MessageHandler.sendMessages(null, List.of("a")));
        assertDoesNotThrow(() -> MessageHandler.sendMessages(sender, null));
        assertDoesNotThrow(() -> MessageHandler.sendInfo(null, "info"));
        assertDoesNotThrow(() -> MessageHandler.sendInfo(sender, null));
        assertDoesNotThrow(() -> MessageHandler.sendFormattedInfo(sender, Constants.INFO_CONFIG_RELOADED, (Object[]) null));
        assertDoesNotThrow(() -> MessageHandler.sendFormattedInfo(null, Constants.INFO_CONFIG_RELOADED));
        assertDoesNotThrow(() -> MessageHandler.sendFormattedInfo(sender, " ", "ignored"));
        assertDoesNotThrow(() -> MessageHandler.sendError(null, Constants.ERR_EXECUTE));
        assertDoesNotThrow(() -> MessageHandler.logDebug(null, (Object[]) null));
        assertDoesNotThrow(() -> MessageHandler.logDebug(Constants.DEBUG_PLAYER_JOIN, (Object[]) null));

        MessageHandler.sendFormattedInfo(sender, Constants.INFO_CONFIG_RELOADED, "Admin");
        verify(sender).sendMessage(MessageHandler.getPrefix() + " Config reloaded for Admin");

        // Mismatched format arguments in admin-edited config must fall back safely without throwing
        assertDoesNotThrow(() -> MessageHandler.sendFormattedInfo(sender, BROKEN_FORMAT_KEY, "NotANumber"));
        verify(sender).sendMessage(MessageHandler.getPrefix() + " %d %d");

        Player offlinePlayer = Mockito.mock(Player.class);
        when(offlinePlayer.isOnline()).thenReturn(false);
        MessageHandler.sendMessage(offlinePlayer, "Should be skipped");
        verify(offlinePlayer, never()).sendMessage(anyString());

        Player onlinePlayer = Mockito.mock(Player.class);
        when(onlinePlayer.isOnline()).thenReturn(true);
        MessageHandler.sendMessage(onlinePlayer, "Should be delivered");
        verify(onlinePlayer).sendMessage("Should be delivered");
    }

    /** Verifies {@link HelpCommand} handles a null plugin reference and formats permission-filtered lines. */
    @Test
    void helpCommandHandlesNullPluginAndSendsFormattedLines() {
        HelpCommand helpCommand = new HelpCommand(null);
        assertEquals("unknown", helpCommand.getPluginVersion());
        assertDoesNotThrow(() -> helpCommand.execute(null));

        CommandSender opSender = Mockito.mock(CommandSender.class);
        when(opSender.isOp()).thenReturn(true);

        helpCommand.execute(opSender);
        verify(opSender, atLeastOnce()).sendMessage(anyString());
        assertTrue(MessageHandler.getPrefix().contains("OnTime"));
    }
}
