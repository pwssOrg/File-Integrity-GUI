package org.pwss.model.checksum;

/**
 * How a checksum search matches against the hashes stored by the backend.
 * The constant names are sent to the backend as they are.
 */
public enum ChecksumSearchMode {

    /**
     * Match against one hash algorithm only (faster).
     */
    SINGLE_HASH,

    /**
     * Match against all hash algorithms: SHA-256, SHA-3 and BLAKE2b (slower).
     */
    ALL_HASHES
}
