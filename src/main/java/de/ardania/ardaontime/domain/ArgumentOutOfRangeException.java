package de.ardania.ardaontime.domain;

import javax.annotation.Nullable;

/**
 * Thrown when a numeric value or duration token violates expected bounds or syntax rules.
 * <p>
 * Covers negative playtime or second values, zero totals where a positive duration is required,
 * unitless numeric arguments, unsupported unit characters, duplicate units, and {@code long} overflows.
 */
public class ArgumentOutOfRangeException extends IllegalArgumentException {

    /**
     * Creates a new {@link ArgumentOutOfRangeException} explaining why the supplied argument was rejected.
     *
     * @param message detail message describing the invalid or out-of-range value
     */
    public ArgumentOutOfRangeException(String message) {
        super(message);
    }

    /**
     * Creates a new {@link ArgumentOutOfRangeException} wrapping a lower-level parsing or arithmetic error.
     *
     * @param message detail message describing the invalid or out-of-range value
     * @param cause   underlying exception (for example {@link NumberFormatException} or {@link ArithmeticException}),
     *                or {@code null}
     */
    public ArgumentOutOfRangeException(String message, @Nullable Throwable cause) {
        super(message, cause);
    }
}
