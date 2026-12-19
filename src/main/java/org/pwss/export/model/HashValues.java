package org.pwss.export.model;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import org.pwss.model.entity.Checksum;

/**
 * The hash values of one file, one per algorithm IntegrityHash computes.
 *
 * @param sha256  the SHA-256 hash, or null if not available
 * @param sha3    the SHA3 hash, or null if not available
 * @param blake2b the BLAKE2b hash, or null if not available
 */
@JsonPropertyOrder({ "sha256", "sha3", "blake2b" })
public record HashValues(String sha256, String sha3, String blake2b) {

    /**
     * Copies the hash values of a checksum.
     *
     * @param checksum the checksum, may be null
     * @return the hash values, or null if {@code checksum} is null
     */
    public static HashValues of(Checksum checksum) {
        if (checksum == null) {
            return null;
        }
        return new HashValues(checksum.checksumSha256(), checksum.checksumSha3(), checksum.checksumBlake2b());
    }
}
