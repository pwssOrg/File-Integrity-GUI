package org.pwss.util;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.regex.Pattern;
import org.pwss.model.checksum.HashAlgorithm;

/**
 * Checks and normalizes a checksum typed or pasted by the user before it is
 * sent to the backend, so that mistakes get a clear message instead of a
 * generic "invalid request" error.
 * <p>
 * The rules follow the backend: an optional algorithm prefix
 * ({@code sha256:}, {@code sha3:}, {@code blake2b:}, ...), then 32 to 256 hex
 * characters in any letter case.
 */
public final class ChecksumUtil {

    /**
     * Hex digits only.
     */
    private static final Pattern HEX = Pattern.compile("[0-9a-f]+");

    /**
     * The shortest checksum the backend accepts (128 bits).
     */
    static final int MIN_HEX_LENGTH = 32;

    /**
     * The longest checksum the backend accepts (1024 bits).
     */
    static final int MAX_HEX_LENGTH = 256;

    private ChecksumUtil() {
    }

    /**
     * A checksum split into its hash value and its optional algorithm prefix.
     *
     * @param hash            the lowercase hex value, without prefix
     * @param prefixAlgorithm the algorithm named by the prefix, or empty if there
     *                        was none
     */
    public record ParsedChecksum(String hash, Optional<HashAlgorithm> prefixAlgorithm) {
    }

    /**
     * Strips the optional algorithm prefix and whitespace, lowercases the value
     * and checks that it is hex of an accepted length.
     *
     * @param input the checksum as the user entered it
     * @return the parsed checksum
     * @throws IllegalArgumentException with a message for the user, if the
     *                                  checksum is blank, has an unknown prefix,
     *                                  contains characters that are not hex or
     *                                  has the wrong length
     */
    public static ParsedChecksum parse(String input) {
        if (input == null || input.isBlank()) {
            throw new IllegalArgumentException("Enter a checksum to search for.");
        }
        String value = input.strip();
        Optional<HashAlgorithm> prefixAlgorithm = Optional.empty();

        int separator = value.lastIndexOf(':');
        if (separator >= 0) {
            String prefix = value.substring(0, separator);
            prefixAlgorithm = HashAlgorithm.fromPrefix(prefix);
            if (prefixAlgorithm.isEmpty()) {
                throw new IllegalArgumentException("Unknown hash algorithm \"" + prefix.strip()
                        + "\". Use sha256:, sha3: or blake2b:, or leave the prefix out.");
            }
            value = value.substring(separator + 1);
        }

        // Pasted checksums often carry spaces or line breaks
        value = value.replaceAll("\\s", "").toLowerCase(Locale.ROOT);

        if (!HEX.matcher(value).matches()) {
            throw new IllegalArgumentException(
                    "A checksum can only contain the characters 0-9 and a-f.");
        }
        if (value.length() < MIN_HEX_LENGTH || value.length() > MAX_HEX_LENGTH) {
            throw new IllegalArgumentException("A checksum must be between " + MIN_HEX_LENGTH + " and "
                    + MAX_HEX_LENGTH + " characters long; this one has " + value.length() + ".");
        }
        return new ParsedChecksum(value, prefixAlgorithm);
    }

    /**
     * Decides which algorithm a single hash search should match, so that a
     * checksum is never compared with hashes it cannot equal.
     * <p>
     * A prefix wins over the selected algorithm. Without a prefix the selected
     * algorithm is kept if the checksum length fits it; otherwise the only
     * algorithm whose hashes have that length is chosen. A checksum that fits no
     * algorithm, or several but not the selected one, is rejected.
     *
     * @param checksum the parsed checksum
     * @param selected the algorithm the user selected
     * @return the algorithm to search
     * @throws IllegalArgumentException with a message for the user, if no
     *                                  algorithm can be chosen
     */
    public static HashAlgorithm resolveAlgorithm(ParsedChecksum checksum, HashAlgorithm selected) {
        int length = checksum.hash().length();
        if (checksum.prefixAlgorithm().isPresent()) {
            HashAlgorithm prefix = checksum.prefixAlgorithm().get();
            if (length != prefix.getHexLength()) {
                throw new IllegalArgumentException("A " + prefix.getDisplayName() + " checksum is "
                        + prefix.getHexLength() + " characters long; this one has " + length + ".");
            }
            return prefix;
        }
        if (selected != null && length == selected.getHexLength()) {
            return selected;
        }
        List<HashAlgorithm> fitting = Arrays.stream(HashAlgorithm.values())
                .filter(a -> a.getHexLength() == length)
                .toList();
        if (fitting.size() == 1) {
            return fitting.getFirst();
        }
        if (fitting.isEmpty()) {
            throw new IllegalArgumentException(lengthMismatchMessage(length));
        }
        throw new IllegalArgumentException("This " + length + "-character checksum can be a "
                + fitting.stream().map(HashAlgorithm::getDisplayName).collect(Collectors.joining(" or "))
                + " hash, not " + (selected != null ? selected.getDisplayName() : "the selected one")
                + ". Choose one of them, or search all hashes.");
    }

    /**
     * Checks that at least one algorithm makes checksums of this length, so that
     * a search of all hashes can find something.
     *
     * @param checksum the parsed checksum
     * @throws IllegalArgumentException with a message for the user, if no
     *                                  algorithm makes checksums of this length
     */
    public static void requireKnownLength(ParsedChecksum checksum) {
        int length = checksum.hash().length();
        boolean known = Arrays.stream(HashAlgorithm.values()).anyMatch(a -> a.getHexLength() == length);
        if (!known) {
            throw new IllegalArgumentException(lengthMismatchMessage(length));
        }
    }

    private static String lengthMismatchMessage(int length) {
        return "SHA-256 and SHA-3 checksums are 64 characters long and BLAKE2b checksums 128;"
                + " this one has " + length + ".";
    }
}
