package org.pwss.export;

import java.io.IOException;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.AccessDeniedException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.FileSystemException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.NoSuchFileException;
import java.nio.file.NotDirectoryException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Objects;
import org.pwss.exception.export.ScanExportException;
import org.pwss.export.model.ScanReport;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Writes a {@link ScanReport} to a file.
 * <p>
 * Paths are handled with {@link java.nio.file} only, so separators, drive
 * letters and UNC paths work as the operating system expects; no shell
 * commands are used. Text is always written as UTF-8.
 * <p>
 * The report is first written to a temporary file next to the destination
 * and then moved into place, so a failed export never leaves a half-written
 * file behind, and an existing file is only replaced once the new one is
 * complete. Missing parent directories are created.
 */
public final class ScanReportWriter {

    private static final Logger log = LoggerFactory.getLogger(ScanReportWriter.class);

    /**
     * Parses a path typed or chosen by the user.
     *
     * @param path the path text
     * @return the absolute, normalised path
     * @throws ScanExportException if the text is empty or not a valid path on
     *                             this operating system
     */
    public static Path parse(String path) throws ScanExportException {
        if (path == null || path.isBlank()) {
            throw new ScanExportException("No export file was chosen.");
        }
        try {
            return Paths.get(path.strip()).toAbsolutePath().normalize();
        } catch (InvalidPathException e) {
            throw new ScanExportException("\"" + path + "\" is not a valid file path: " + e.getReason(), e);
        }
    }

    /**
     * Writes the report.
     *
     * @param report   the report to write
     * @param format   the format to write it in
     * @param target   the destination file; replaced if it exists
     * @return the absolute path of the written file
     * @throws ScanExportException if the file cannot be written; the message
     *                             explains why and names the file
     */
    public Path write(ScanReport report, ExportFormat format, Path target) throws ScanExportException {
        Objects.requireNonNull(report, "report");
        Objects.requireNonNull(format, "format");
        if (target == null) {
            throw new ScanExportException("No export file was chosen.");
        }
        Path file = target.toAbsolutePath().normalize();
        Path parent = file.getParent();
        if (parent == null || file.getFileName() == null) {
            throw new ScanExportException("\"" + file + "\" is not a file path.");
        }
        if (Files.isDirectory(file)) {
            throw new ScanExportException("\"" + file + "\" is a directory. Choose a file name to export to.");
        }
        if (Files.exists(file) && !Files.isWritable(file)) {
            throw new ScanExportException("\"" + file + "\" exists and cannot be overwritten (it is read-only"
                    + " or you do not have permission).");
        }

        createParentDirectories(parent);

        Path temp = null;
        try {
            temp = Files.createTempFile(parent, "." + file.getFileName() + ".", ".tmp");
            try (Writer out = Files.newBufferedWriter(temp, StandardCharsets.UTF_8)) {
                format.newExporter().write(report, out);
            }
            moveIntoPlace(temp, file);
            temp = null;
            log.debug("Exported scan {} as {} to {}", report.scan() != null ? report.scan().id() : "?",
                    format, file);
            return file;
        } catch (AccessDeniedException e) {
            throw new ScanExportException("Permission denied: cannot write to \"" + file + "\".", e);
        } catch (FileSystemException e) {
            throw new ScanExportException("Could not write \"" + file + "\": " + reason(e), e);
        } catch (IOException e) {
            throw new ScanExportException("Could not write \"" + file + "\": " + e.getMessage(), e);
        } catch (RuntimeException e) {
            throw new ScanExportException("Could not export the scan: " + e.getMessage(), e);
        } finally {
            if (temp != null) {
                try {
                    Files.deleteIfExists(temp);
                } catch (IOException e) {
                    log.warn("Could not remove temporary export file {}: {}", temp, e.getMessage());
                }
            }
        }
    }

    private static void createParentDirectories(Path parent) throws ScanExportException {
        try {
            Files.createDirectories(parent);
        } catch (FileAlreadyExistsException | NotDirectoryException e) {
            throw new ScanExportException("Cannot create the folder \"" + parent
                    + "\": a file with that name is in the way.", e);
        } catch (AccessDeniedException e) {
            throw new ScanExportException("Permission denied: cannot create or open the folder \"" + parent
                    + "\".", e);
        } catch (IOException e) {
            throw new ScanExportException("Cannot create the folder \"" + parent + "\": " + e.getMessage(), e);
        }
        if (!Files.isWritable(parent)) {
            throw new ScanExportException("You do not have permission to write to the folder \"" + parent
                    + "\".");
        }
    }

    private static void moveIntoPlace(Path temp, Path file) throws IOException {
        try {
            Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private static String reason(FileSystemException e) {
        if (e instanceof NoSuchFileException) {
            return "the folder does not exist.";
        }
        return e.getReason() != null ? e.getReason() : e.getMessage();
    }
}
