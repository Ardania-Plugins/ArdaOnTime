package de.ardania.ardaontime.utils;

import javax.annotation.Nullable;
import java.util.regex.Pattern;

/**
 * Pure, exception-free player name validation and sanitization helpers.
 * <p>
 * Accepts standard Minecraft Java names ({@code 1..16} characters of {@code [A-Za-z0-9_]})
 * as well as Floodgate/Bedrock player names prefixed with a single leading dot
 * (e.g. {@code ".Walli86"}, {@code ".Yasmin_5376"}).
 */
public final class PlayerNameUtils {

    private static final Pattern VALID_PLAYER_NAME = Pattern.compile("^\\.?[A-Za-z0-9_]{1,16}$");

    /** Prevents instantiation of this static utility class. */
    private PlayerNameUtils() {
    }

    /**
     * Trims and validates {@code rawName} against Minecraft Java and Floodgate/Bedrock username rules.
     *
     * @param rawName raw player name argument from command input, or {@code null}
     * @return trimmed valid player name, or {@code null} if {@code rawName} is {@code null}, blank, or malformed
     */
    public static @Nullable String sanitizePlayerName(@Nullable String rawName) {
        if (rawName == null) {
            return null;
        }
        String trimmed = rawName.trim();
        return VALID_PLAYER_NAME.matcher(trimmed).matches() ? trimmed : null;
    }
}
