package de.ardania.ardaontime.handlers;

import org.bukkit.command.CommandSender;

import javax.annotation.Nullable;

/**
 * Defines permission nodes and null-safe authorization checks for ArdaOnTime commands.
 */
public final class PermissionHandler {

    /** Wildcard permission granting all ArdaOnTime commands. */
    public static final String PERM_ALL = "ardaontime.*";
    /** Permission to view one's own playtime via {@code /ontime}. */
    public static final String PERM_CHECK = "ardaontime.check";
    /** Permission to inspect another player's playtime via {@code /ontime check}. */
    public static final String PERM_CHECK_OTHERS = "ardaontime.check.others";
    /** Permission to view the leaderboard via {@code /ontime top}. */
    public static final String PERM_TOP = "ardaontime.top";
    /** Permission to add playtime via {@code /ontime add}. */
    public static final String PERM_ADD = "ardaontime.add";
    /** Permission to subtract playtime via {@code /ontime remove}. */
    public static final String PERM_REMOVE = "ardaontime.remove";
    /** Permission to delete player records via {@code /ontime clear}. */
    public static final String PERM_CLEAR = "ardaontime.clear";
    /** Permission to reload plugin configuration via {@code /ontime reload}. */
    public static final String PERM_RELOAD = "ardaontime.reload";
    /** Permission to display the help overview via {@code /ontime help}. */
    public static final String PERM_HELP = "ardaontime.help";
    /** Permission to display one's own first join date. */
    public static final String PERM_SEE_DATE = "ardaontime.seedate";
    /** Permission to display another player's first join date. */
    public static final String PERM_SEE_OTHERS_DATE = "ardaontime.seeothersdate";

    /** Prevents instantiation of this static permission utility. */
    private PermissionHandler() {
    }

    /**
     * Checks whether the given sender holds the specified permission node or wildcard/OP access.
     *
     * @param sender     command sender to inspect, or {@code null}
     * @param permission target permission node, or {@code null}/blank
     * @return {@code true} if both inputs are valid and the sender is authorized
     */
    public static boolean hasPermission(@Nullable CommandSender sender, @Nullable String permission) {
        if (sender == null || permission == null || permission.isBlank()) {
            return false;
        }
        return sender.isOp() || sender.hasPermission(PERM_ALL) || sender.hasPermission(permission);
    }

    /**
     * Checks whether {@code sender} may view their own playtime.
     *
     * @param sender command sender, or {@code null}
     * @return {@code true} if permitted
     */
    public static boolean canCheck(@Nullable CommandSender sender) {
        return hasPermission(sender, PERM_CHECK);
    }

    /**
     * Checks whether {@code sender} may inspect another player's playtime.
     *
     * @param sender command sender, or {@code null}
     * @return {@code true} if permitted
     */
    public static boolean canCheckOthers(@Nullable CommandSender sender) {
        return hasPermission(sender, PERM_CHECK_OTHERS);
    }

    /**
     * Checks whether {@code sender} may view the {@code /ontime top} leaderboard.
     *
     * @param sender command sender, or {@code null}
     * @return {@code true} if permitted
     */
    public static boolean canTop(@Nullable CommandSender sender) {
        return hasPermission(sender, PERM_TOP);
    }

    /**
     * Checks whether {@code sender} may add playtime to player records.
     *
     * @param sender command sender, or {@code null}
     * @return {@code true} if permitted
     */
    public static boolean canAdd(@Nullable CommandSender sender) {
        return hasPermission(sender, PERM_ADD);
    }

    /**
     * Checks whether {@code sender} may subtract playtime from player records.
     *
     * @param sender command sender, or {@code null}
     * @return {@code true} if permitted
     */
    public static boolean canRemove(@Nullable CommandSender sender) {
        return hasPermission(sender, PERM_REMOVE);
    }

    /**
     * Checks whether {@code sender} may delete player records.
     *
     * @param sender command sender, or {@code null}
     * @return {@code true} if permitted
     */
    public static boolean canClear(@Nullable CommandSender sender) {
        return hasPermission(sender, PERM_CLEAR);
    }

    /**
     * Checks whether {@code sender} may reload plugin configuration.
     *
     * @param sender command sender, or {@code null}
     * @return {@code true} if permitted
     */
    public static boolean canReload(@Nullable CommandSender sender) {
        return hasPermission(sender, PERM_RELOAD);
    }

    /**
     * Checks whether {@code sender} may view the plugin help page.
     *
     * @param sender command sender, or {@code null}
     * @return {@code true} if permitted
     */
    public static boolean canHelp(@Nullable CommandSender sender) {
        return hasPermission(sender, PERM_HELP);
    }

    /**
     * Checks whether {@code sender} may see their own first join date.
     *
     * @param sender command sender, or {@code null}
     * @return {@code true} if permitted
     */
    public static boolean canSeeDate(@Nullable CommandSender sender) {
        return hasPermission(sender, PERM_SEE_DATE);
    }

    /**
     * Checks whether {@code sender} may see other players' first join dates.
     *
     * @param sender command sender, or {@code null}
     * @return {@code true} if permitted
     */
    public static boolean canSeeOthersDate(@Nullable CommandSender sender) {
        return hasPermission(sender, PERM_SEE_OTHERS_DATE);
    }
}
