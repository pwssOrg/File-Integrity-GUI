package org.pwss.model.checksum;

import java.util.Locale;
import java.util.Optional;

/**
 * The hash algorithms the backend computes and stores for every scanned file.
 * The constant names are sent to the backend as they are.
 */
public enum HashAlgorithm {

    /**
     * SHA-256.
     */
    SHA256("SHA-256", 64),

    /**
     * SHA-3 (256 bits).
     */
    SHA3("SHA-3", 64),

    /**
     * BLAKE2b (512 bits).
     */
    BLAKE2B("BLAKE2b", 128);

    /**
     * The name shown in the user interface.
     */
    private final String displayName;

    /**
     * The number of hex characters in a checksum made by this algorithm.
     */
    private final int hexLength;

    HashAlgorithm(String displayName, int hexLength) {
        this.displayName = displayName;
        this.hexLength = hexLength;
    }

    /**
     * @return the number of hex characters in a checksum made by this algorithm
     */
    public int getHexLength() {
        return hexLength;
    }

    /**
     * @return the name shown in the user interface
     */
    public String getDisplayName() {
        return displayName;
    }

    /**
     * Resolves an algorithm prefix, such as the {@code sha256} in
     * {@code sha256:F1426DB2...}, to a {@link HashAlgorithm}.
     * <p>
     * The match follows the backend: it ignores case, dashes, underscores, spaces
     * and parentheses, so {@code sha256}, {@code SHA-256}, {@code sha3},
     * {@code SHA-3 (256)}, {@code sha3-256}, {@code blake2b} and
     * {@code BLAKE2b-512} are all accepted.
     *
     * @param prefix the text in front of the ':' of a checksum
     * @return the matching algorithm, or an empty {@link Optional} if the prefix
     *         is unknown
     */
    public static Optional<HashAlgorithm> fromPrefix(String prefix) {
        if (prefix == null) {
            return Optional.empty();
        }
        String normalized = prefix.toLowerCase(Locale.ROOT).replaceAll("[\\s\\-_()]", "");
        if (normalized.equals("sha256")) {
            return Optional.of(SHA256);
        }
        if (normalized.equals("sha3") || normalized.equals("sha3256")) {
            return Optional.of(SHA3);
        }
        if (normalized.matches("blake2b\\d*")) {
            return Optional.of(BLAKE2B);
        }
        return Optional.empty();
    }
}
