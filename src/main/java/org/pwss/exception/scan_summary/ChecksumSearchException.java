package org.pwss.exception.scan_summary;

import org.pwss.exception.PWSSbaseException;

/**
 * Exception thrown when an error occurs during a search for files by checksum.
 */
public final class ChecksumSearchException extends PWSSbaseException {

    private static final long serialVersionUID = 1L;

    /**
     * Constructs a ChecksumSearchException with the specified detail message.
     *
     * @param message The detail message.
     */
    public ChecksumSearchException(String message) {
        super(message);
    }
}
