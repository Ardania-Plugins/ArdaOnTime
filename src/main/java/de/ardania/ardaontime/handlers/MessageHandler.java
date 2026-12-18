package de.ardania.ardaontime.handlers;

import de.ardania.ardaontime.OnlineTimeTracker;
import de.ardania.ardaontime.domain.Constants;
import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import javax.annotation.Nullable;
import java.util.IllegalFormatException;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Handles chat message dispatch, colored prefixes, and plugin/debug logging.
 * <p>
 * Intentionally contains no time calculations, command routing, or argument parsing logic;
 * callers supply preformatted lines or config keys. Format-string errors in user-edited
 * {@code config.yml} templates are caught and logged safely instead of crashing commands.
 */
public final class MessageHandler {

    /** Prevents instantiation of this static messaging utility. */
    private MessageHandler() {
    }

    /**
     * Builds the colored chat prefix from the configured {@code PluginPrefix} key.
     *
     * @return formatted chat prefix with bracket styling
     */
    public static String getPrefix() {
        String prefix = ConfigHandler.getConfigMessage(Constants.PLUGIN_PREFIX, "OnTime");
        return ChatColor.WHITE + "[" + ChatColor.RED + prefix + ChatColor.WHITE + "]";
    }

    /**
     * Sends a single preformatted chat message when both {@code sender} and {@code message} are non-null,
     * safely skipping {@link Player} recipients who have already disconnected.
     *
     * @param sender  target command sender, or {@code null} (no-op)
     * @param message message line to send, or {@code null} (no-op)
     */
    public static void sendMessage(@Nullable CommandSender sender, @Nullable String message) {
        if (sender == null || message == null) {
            return;
        }
        if (sender instanceof Player player && !player.isOnline()) {
            return;
        }
        sender.sendMessage(message);
    }

    /**
     * Sends each non-null line in {@code messages} sequentially to {@code sender}.
     *
     * @param sender   target command sender, or {@code null} (no-op)
     * @param messages ordered list of lines to send, or {@code null} (no-op)
     */
    public static void sendMessages(@Nullable CommandSender sender, @Nullable List<String> messages) {
        if (sender == null || messages == null) {
            return;
        }
        for (String line : messages) {
            sendMessage(sender, line);
        }
    }

    /**
     * Sends a message prefixed with {@link #getPrefix()} when both {@code sender} and {@code message} are non-null.
     *
     * @param sender  target command sender, or {@code null} (no-op)
     * @param message informational text, or {@code null} (no-op)
     */
    public static void sendInfo(@Nullable CommandSender sender, @Nullable String message) {
        if (sender == null || message == null) {
            return;
        }
        sendMessage(sender, getPrefix() + " " + message);
    }

    /**
     * Looks up a configured message template by {@code configKey}, formats it safely with {@code args},
     * and dispatches it to {@code sender} with {@link #getPrefix()}.
     *
     * @param sender    target command sender, or {@code null} (no-op)
     * @param configKey non-blank configuration key for the message pattern, or {@code null} (no-op)
     * @param args      optional format arguments (may be {@code null} or empty)
     */
    public static void sendFormattedInfo(
            @Nullable CommandSender sender,
            @Nullable String configKey,
            @Nullable Object... args
    ) {
        if (sender == null || configKey == null || configKey.isBlank()) {
            return;
        }
        String pattern = ConfigHandler.getConfigMessage(configKey, "");
        sendInfo(sender, formatSafely(pattern, args));
    }

    /**
     * Looks up an error message by {@code configKey} and sends it in red with {@link #getPrefix()}.
     *
     * @param sender    target command sender, or {@code null} (no-op)
     * @param configKey non-blank configuration key for the error text, or {@code null} (no-op)
     */
    public static void sendError(@Nullable CommandSender sender, @Nullable String configKey) {
        if (sender == null || configKey == null || configKey.isBlank()) {
            return;
        }
        String error = ConfigHandler.getConfigMessage(configKey, configKey);
        sendMessage(sender, getPrefix() + " " + ChatColor.RED + error);
    }

    /**
     * Logs a formatted debug entry to the plugin logger when {@code debug: true} is active.
     *
     * @param configKey non-blank configuration key for the log format string, or {@code null} (no-op)
     * @param args      optional format arguments (may be {@code null} or empty)
     */
    public static void logDebug(@Nullable String configKey, @Nullable Object... args) {
        if (configKey == null || configKey.isBlank() || !ConfigHandler.isDebugEnabled()) {
            return;
        }
        String pattern = ConfigHandler.getConfigText(configKey, configKey);
        getLogger().info(formatSafely(pattern, args));
    }

    /**
     * Formats {@code pattern} with {@link String#format} while isolating malformed format strings
     * in user-edited configs by logging a warning and returning {@code pattern} unchanged.
     *
     * @param pattern format template string
     * @param args    optional format arguments
     * @return formatted string, or {@code pattern} if {@code args} are absent or formatting fails
     */
    private static String formatSafely(String pattern, @Nullable Object... args) {
        if (args == null || args.length == 0) {
            return pattern;
        }
        try {
            return String.format(pattern, args);
        } catch (IllegalFormatException ex) {
            getLogger().log(Level.WARNING, "Invalid message format pattern '" + pattern + "': " + ex.getMessage(), ex);
            return pattern;
        }
    }

    /**
     * Returns the active plugin logger, or a named fallback logger when executed in standalone unit tests.
     *
     * @return non-null {@link Logger} instance
     */
    public static Logger getLogger() {
        JavaPlugin plugin = OnlineTimeTracker.PLUGIN;
        return plugin != null ? plugin.getLogger() : Logger.getLogger("ArdaOnTime");
    }
}
