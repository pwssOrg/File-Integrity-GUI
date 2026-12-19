package org.pwss.model.request.scan_summary;

import org.pwss.model.checksum.ChecksumSearchMode;
import org.pwss.model.checksum.HashAlgorithm;

/**
 * Record representing a request to search for files by checksum.
 *
 * @param checksum   The checksum to search for, lowercase hex without an algorithm prefix.
 * @param searchMode Whether to match one hash algorithm (faster) or all of them (slower).
 * @param algorithm  The algorithm to match in {@link ChecksumSearchMode#SINGLE_HASH} mode;
 *                   null in {@link ChecksumSearchMode#ALL_HASHES} mode.
 * @param limit      The maximum number of results to return (1-1000).
 */
public record SearchFilesByChecksumRequest(String checksum, ChecksumSearchMode searchMode,
        HashAlgorithm algorithm, int limit) {
}
