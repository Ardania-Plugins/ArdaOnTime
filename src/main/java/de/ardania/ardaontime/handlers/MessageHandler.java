package de.ardania.ardaontime.handlers;

import de.ardania.ardaontime.OnlineTimeTracker;
import de.ardania.ardaontime.domain.Constants;
import de.ardania.ardaontime.domain.TimeRecord;
import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;

import javax.annotation.Nullable;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Date;
import java.util.List;
import java.util.logging.Logger;

/**
 * Handles time unit conversions, duration parsing, and formatted chat/log output.
 */
public final class MessageHandler {

    private static final long SECONDS_PER_MINUTE = 60L;
    private static final long SECONDS_PER_HOUR = 3600L;
    private static final long SECONDS_PER_DAY = 86400L;
    private static final DateTimeFormatter JOIN_DATE_FORMATTER =
            DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm").withZone(ZoneId.systemDefault());

    /** Prevents instantiation of this static formatting utility. */
    private MessageHandler() {
    }

    /**
     * Extracts the whole-day component from a duration in seconds.
     *
     * @param seconds duration in seconds (negative values are clamped to 0)
     * @return whole days
     */
    public static long secondsToDays(long seconds) {
        long clamped = Math.max(0L, seconds);
        return clamped / SECONDS_PER_DAY;
    }

    /**
     * Extracts the remaining whole-hour component (0-23) after subtracting whole days.
     *
     * @param seconds duration in seconds (negative values are clamped to 0)
     * @return remaining hours within the day
     */
    public static long secondsToHours(long seconds) {
        long clamped = Math.max(0L, seconds);
        return (clamped % SECONDS_PER_DAY) / SECONDS_PER_HOUR;
    }

    /**
     * Extracts the remaining whole-minute component (0-59) after subtracting whole hours.
     *
     * @param seconds duration in seconds (negative values are clamped to 0)
     * @return remaining minutes within the hour
     */
    public static long secondsToMinutes(long seconds) {
        long clamped = Math.max(0L, seconds);
        return (clamped % SECONDS_PER_HOUR) / SECONDS_PER_MINUTE;
    }

    /**
     * Converts whole days into seconds, throwing on {@code long} overflow.
     *
     * @param days number of days
     * @return equivalent duration in seconds
     */
    public static long daysToSeconds(long days) {
        return Math.multiplyExact(days, SECONDS_PER_DAY);
    }

    /**
     * Converts whole hours into seconds, throwing on {@code long} overflow.
     *
     * @param hours number of hours
     * @return equivalent duration in seconds
     */
    public static long hoursToSeconds(long hours) {
        return Math.multiplyExact(hours, SECONDS_PER_HOUR);
    }

    /**
     * Converts whole minutes into seconds, throwing on {@code long} overflow.
     *
     * @param minutes number of minutes
     * @return equivalent duration in seconds
     */
    public static long minutesToSeconds(long minutes) {
        return Math.multiplyExact(minutes, SECONDS_PER_MINUTE);
    }

    /**
     * Formats a duration in seconds into days, hours, and minutes using configured labels.
     *
     * @param totalSeconds total playtime in seconds
     * @return human-readable duration string
     */
    public static String formatPlaytime(long totalSeconds) {
        long days = secondsToDays(totalSeconds);
        long hours = secondsToHours(totalSeconds);
        long minutes = secondsToMinutes(totalSeconds);

        String daysLabel = ConfigHandler.getConfigMessage(Constants.DAYS, "Days");
        String hoursLabel = ConfigHandler.getConfigMessage(Constants.HOURS, "Hours");
        String minutesLabel = ConfigHandler.getConfigMessage(Constants.MINUTES, "Minutes");

        return days + " " + daysLabel + " " + hours + " " + hoursLabel + " " + minutes + " " + minutesLabel;
    }

    /**
     * Formats a join date or falls back to the configured unknown-date label.
     *
     * @param joinDate first join date, or {@code null}
     * @return formatted date string
     */
    public static String formatJoinDate(@Nullable Date joinDate) {
        if (joinDate == null) {
            return ConfigHandler.getConfigMessage(Constants.UNKNOWN_JOIN_DATE, "Unknown");
        }
        return JOIN_DATE_FORMATTER.format(joinDate.toInstant());
    }

    /**
     * Parses either a single plain integer seconds argument (e.g. {@code "3600"})
     * or up to 4 unit-suffixed tokens (e.g. {@code "1d 2h 30m 15s"}).
     *
     * @param args       command argument array
     * @param startIndex index of the first duration token
     * @return positive duration in seconds
     * @throws NumberFormatException    when numeric values are invalid or total seconds {@code <= 0}
     * @throws IllegalArgumentException when unit tokens are missing, malformed, or duplicated
     */
    public static long parseTimeArguments(String[] args, int startIndex) {
        if (args == null || startIndex < 0 || startIndex >= args.length) {
            throw new IllegalArgumentException("Missing time arguments");
        }

        // Fast path: single plain integer interpreted directly as seconds
        int tokenCount = args.length - startIndex;
        if (tokenCount == 1) {
            String single = args[startIndex].trim();
            if (single.matches("^-?\\d+$")) {
                long seconds = Long.parseLong(single);
                if (seconds <= 0) {
                    throw new NumberFormatException("Time must be greater than 0");
                }
                return seconds;
            }
        }

        // At most four unit tokens (days, hours, minutes, seconds) may be combined
        if (tokenCount > 4) {
            throw new IllegalArgumentException("Too many time arguments");
        }

        boolean seenDays = false;
        boolean seenHours = false;
        boolean seenMinutes = false;
        boolean seenSeconds = false;
        long totalSeconds = 0L;

        for (int i = startIndex; i < args.length; i++) {
            String token = args[i] == null ? "" : args[i].trim();
            if (token.length() < 2) {
                throw new IllegalArgumentException("Invalid time token: " + token);
            }

            char unit = Character.toLowerCase(token.charAt(token.length() - 1));
            String numberPart = token.substring(0, token.length() - 1);
            if (!numberPart.matches("^-?\\d+$")) {
                if (unit != 'd' && unit != 'h' && unit != 'm' && unit != 's') {
                    throw new IllegalArgumentException("Invalid time unit: " + token);
                }
                throw new NumberFormatException("Invalid integer in time token: " + token);
            }

            long value = Long.parseLong(numberPart);
            if (value < 0) {
                throw new NumberFormatException("Negative time value: " + token);
            }

            // Guard against duplicate unit tokens and arithmetic overflow
            try {
                switch (unit) {
                    case 'd' -> {
                        if (seenDays) {
                            throw new IllegalArgumentException("Duplicate day unit");
                        }
                        seenDays = true;
                        totalSeconds = Math.addExact(totalSeconds, daysToSeconds(value));
                    }
                    case 'h' -> {
                        if (seenHours) {
                            throw new IllegalArgumentException("Duplicate hour unit");
                        }
                        seenHours = true;
                        totalSeconds = Math.addExact(totalSeconds, hoursToSeconds(value));
                    }
                    case 'm' -> {
                        if (seenMinutes) {
                            throw new IllegalArgumentException("Duplicate minute unit");
                        }
                        seenMinutes = true;
                        totalSeconds = Math.addExact(totalSeconds, minutesToSeconds(value));
                    }
                    case 's' -> {
                        if (seenSeconds) {
                            throw new IllegalArgumentException("Duplicate second unit");
                        }
                        seenSeconds = true;
                        totalSeconds = Math.addExact(totalSeconds, value);
                    }
                    default -> throw new IllegalArgumentException("Unknown time unit: " + unit);
                }
            } catch (ArithmeticException ex) {
                throw new NumberFormatException("Time value overflow");
            }
        }

        if (totalSeconds <= 0) {
            throw new NumberFormatException("Time must be greater than 0");
        }

        return totalSeconds;
    }

    /**
     * Builds the colored chat prefix from the configured {@code PluginPrefix}.
     *
     * @return formatted chat prefix
     */
    public static String getPrefix() {
        String prefix = ConfigHandler.getConfigMessage(Constants.PLUGIN_PREFIX, "OnTime");
        return ChatColor.WHITE + "[" + ChatColor.RED + prefix + ChatColor.WHITE + "]";
    }

    /**
     * Sends a raw chat message if both sender and message are non-null.
     *
     * @param sender  command sender
     * @param message formatted chat message
     */
    public static void sendMessage(CommandSender sender, String message) {
        if (sender != null && message != null) {
            sender.sendMessage(message);
        }
    }

    /**
     * Sends a message prefixed with {@link #getPrefix()}.
     *
     * @param sender  command sender
     * @param message info text
     */
    public static void sendInfo(CommandSender sender, String message) {
        sendMessage(sender, getPrefix() + " " + message);
    }

    /**
     * Formats a configured message pattern with {@link String#format} and sends it as info output.
     *
     * @param sender    command sender
     * @param configKey configuration key for the message pattern
     * @param args      optional format arguments
     */
    public static void sendFormattedInfo(CommandSender sender, String configKey, Object... args) {
        String pattern = ConfigHandler.getConfigMessage(configKey, "");
        String formatted = args.length > 0 ? String.format(pattern, args) : pattern;
        sendInfo(sender, formatted);
    }

    /**
     * Sends a red error message looked up by {@code configKey}.
     *
     * @param sender    command sender
     * @param configKey configuration key for the error text
     */
    public static void sendError(CommandSender sender, String configKey) {
        String error = ConfigHandler.getConfigMessage(configKey, configKey);
        sendMessage(sender, getPrefix() + " " + ChatColor.RED + error);
    }

    /**
     * Sends formatted playtime statistics for a player.
     *
     * @param sender       recipient of the output
     * @param playerName   target player's name
     * @param totalSeconds total playtime in seconds
     * @param joinDate     first join date, or {@code null}
     * @param showJoinDate whether the join date line should be displayed
     */
    public static void sendTimeRecord(
            CommandSender sender,
            String playerName,
            long totalSeconds,
            @Nullable Date joinDate,
            boolean showJoinDate
    ) {
        String nameLabel = ConfigHandler.getConfigMessage(Constants.NAME, "Name:");
        String playtimeLabel = ConfigHandler.getConfigMessage(Constants.PLAYTIME, "Playtime:");

        sendMessage(sender, getPrefix() + " " + ChatColor.GOLD + nameLabel + ChatColor.RESET + ChatColor.BOLD + " " + playerName);
        sendMessage(sender, getPrefix() + " " + ChatColor.GOLD + playtimeLabel + ChatColor.RESET + ChatColor.BOLD + " " + formatPlaytime(totalSeconds));

        if (showJoinDate) {
            String joinedLabel = ConfigHandler.getConfigMessage(Constants.JOINED, "Joined at:");
            sendMessage(sender, getPrefix() + " " + ChatColor.GOLD + joinedLabel + ChatColor.RESET + ChatColor.BOLD + " " + formatJoinDate(joinDate));
        }
    }

    /**
     * Sends the ranked playtime leaderboard to the command sender.
     *
     * @param sender     recipient of the leaderboard
     * @param records    ordered list of player records
     * @param topListMax maximum number of entries to show
     */
    public static void sendTopList(CommandSender sender, List<TimeRecord> records, int topListMax) {
        String statistic = ConfigHandler.getConfigMessage(Constants.STATISTIC, "Playtime Statistics");
        String playerLabel = ConfigHandler.getConfigMessage(Constants.PLAYER, "Player");

        StringBuilder sb = new StringBuilder();
        sb.append(getPrefix())
                .append(" ")
                .append(statistic)
                .append(" - Top ")
                .append(topListMax)
                .append(" ")
                .append(playerLabel);

        int count = Math.min(records.size(), topListMax);
        for (int i = 0; i < count; i++) {
            TimeRecord record = records.get(i);
            sb.append("\n")
                    .append(ChatColor.AQUA)
                    .append(String.format("%2d", i + 1))
                    .append(": ")
                    .append(ChatColor.GOLD)
                    .append(record.getPlayerName())
                    .append(" ")
                    .append(ChatColor.AQUA)
                    .append(formatPlaytime(record.getPlaytime()));
        }

        sendMessage(sender, sb.toString());
    }

    /**
     * Sends the permission-filtered command help overview to the sender.
     *
     * @param sender        recipient of the help page
     * @param pluginVersion version string displayed in the footer
     */
    public static void sendHelpPage(CommandSender sender, String pluginVersion) {
        String prefixName = ConfigHandler.getConfigMessage(Constants.PLUGIN_PREFIX, "OnTime");
        String helpPage = ConfigHandler.getConfigMessage(Constants.HELP_PAGE, "Help Page");
        String playerWord = ConfigHandler.getConfigMessage(Constants.PLAYER, "Player");
        String timeWord = ConfigHandler.getConfigMessage(Constants.TIME, "Time");

        sendMessage(sender, getPrefix() + " " + prefixName + " " + helpPage + ":");

        String cmdBar = ChatColor.RESET + "| " + ChatColor.AQUA;
        String descBar = ChatColor.RESET + "| " + ChatColor.BLUE;

        if (PermissionHandler.canCheck(sender)) {
            sendMessage(sender, cmdBar + "/ontime\n" + descBar
                    + ConfigHandler.getConfigMessage(Constants.HELP_CHECK, "Shows you your playing time."));
        }

        if (PermissionHandler.canCheckOthers(sender)) {
            sendMessage(sender, cmdBar + "/ontime check <" + playerWord + ">\n" + descBar
                    + ConfigHandler.getConfigMessage(Constants.HELP_CHECK_OTHERS, "Check the online time of the player."));
        }

        if (PermissionHandler.canTop(sender)) {
            sendMessage(sender, cmdBar + "/ontime top\n" + descBar
                    + ConfigHandler.getConfigMessage(Constants.HELP_TOP, "Check out the online time of the top players."));
        }

        if (PermissionHandler.canAdd(sender)) {
            sendMessage(sender, cmdBar + "/ontime add <" + playerWord + "> <" + timeWord + ">\n" + descBar
                    + ConfigHandler.getConfigMessage(Constants.HELP_ADD_TIME, "Adds the specified time to the player."));
        }

        if (PermissionHandler.canRemove(sender)) {
            sendMessage(sender, cmdBar + "/ontime remove <" + playerWord + "> <" + timeWord + ">\n" + descBar
                    + ConfigHandler.getConfigMessage(Constants.HELP_REMOVE_TIME, "Removes the specified time from the player."));
        }

        if (PermissionHandler.canReload(sender)) {
            sendMessage(sender, cmdBar + "/ontime reload\n" + descBar
                    + ConfigHandler.getConfigMessage(Constants.HELP_RELOAD, "Reloads the config."));
        }

        if (PermissionHandler.canClear(sender)) {
            sendMessage(sender, cmdBar + "/ontime clear <" + playerWord + ">\n"
                    + descBar + ConfigHandler.getConfigMessage(Constants.HELP_CLEAR, "Removes the stored data from the specified player.") + "\n"
                    + cmdBar + ChatColor.DARK_RED + ConfigHandler.getConfigMessage(Constants.WARN_NO_UNDO, "Attention: This cannot be undone!"));
        }

        sendMessage(sender, ChatColor.GRAY + "ArdaOnTime Version " + pluginVersion);
    }

    /**
     * Logs a formatted debug message to the plugin logger when {@code debug: true} is enabled.
     *
     * @param configKey configuration key for the log format string
     * @param args      optional format arguments
     */
    public static void logDebug(String configKey, Object... args) {
        if (!ConfigHandler.isDebugEnabled()) {
            return;
        }
        String pattern = ConfigHandler.getConfigText(configKey, configKey);
        String formatted = args.length > 0 ? String.format(pattern, args) : pattern;
        getLogger().info(formatted);
    }

    /**
     * Returns the active plugin logger, or a fallback logger when running outside Bukkit.
     *
     * @return logger instance
     */
    public static Logger getLogger() {
        return OnlineTimeTracker.PLUGIN != null
                ? OnlineTimeTracker.PLUGIN.getLogger()
                : Logger.getLogger("ArdaOnTime");
    }
}
