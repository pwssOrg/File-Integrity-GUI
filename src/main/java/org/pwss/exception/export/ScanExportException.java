package org.pwss.exception.export;

import java.io.Serial;
import org.pwss.exception.PWSSbaseException;

/**
 * Exception thrown when scan results cannot be exported to a file, for
 * example because the destination is not writable or the disk is full.
 * The message is written for the user and names the file involved.
 */
public final class ScanExportException extends PWSSbaseException {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * Constructs a ScanExportException with the specified detail message.
     *
     * @param message the detail message
     */
    public ScanExportException(String message) {
        super(message);
    }

    /**
     * Constructs a ScanExportException with the specified detail message and cause.
     *
     * @param message the detail message
     * @param cause   the underlying error
     */
    public ScanExportException(String message, Throwable cause) {
        super(message, cause);
    }
}
