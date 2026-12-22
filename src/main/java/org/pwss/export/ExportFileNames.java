package org.pwss.export;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Date;
import java.util.Locale;
import java.util.Set;
import org.pwss.model.entity.Scan;

/**
 * Suggests file names and folders for exports.
 * <p>
 * Suggested names are safe on Windows, macOS and Linux alike: characters that
 * any of them reject or treat specially are replaced, Windows device names are
 * avoided and the length is kept well under common limits.
 */
public final class ExportFileNames {

    /**
     * Characters not allowed in file names on at least one supported system.
     */
    private static final String ILLEGAL = "<>:\"/\\|?*";

    /**
     * Names Windows reserves for devices, with or without an extension.
     */
    private static final Set<String> WINDOWS_RESERVED = Set.of(
            "CON", "PRN", "AUX", "NUL",
            "COM1", "COM2", "COM3", "COM4", "COM5", "COM6", "COM7", "COM8", "COM9",
            "LPT1", "LPT2", "LPT3", "LPT4", "LPT5", "LPT6", "LPT7", "LPT8", "LPT9");

    private static final int MAX_PART_LENGTH = 60;

    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss", Locale.ROOT);

    private ExportFileNames() {
    }

    /**
     * Suggests a file name for exporting a scan, for example
     * {@code scan-42-documents-20261211-101530.json}.
     *
     * @param scan   the scan
     * @param format the export format
     * @param zone   the zone for the time stamp
     * @return the file name, without a folder
     */
    public static String suggest(Scan scan, ExportFormat format, ZoneId zone) {
        StringBuilder name = new StringBuilder("scan-").append(scan.id());
        if (scan.monitoredDirectory() != null) {
            String dir = lastSegment(scan.monitoredDirectory().path());
            if (!dir.isEmpty()) {
                name.append('-').append(dir);
            }
        }
        Date time = scan.scanTime() != null ? scan.scanTime().created() : null;
        if (time != null) {
            name.append('-').append(STAMP.format(time.toInstant().atZone(zone)));
        }
        return sanitize(name.toString()) + "." + format.extension();
    }

    /**
     * Makes a string safe to use as a file name on every supported system.
     *
     * @param name the proposed name
     * @return the safe name; never empty
     */
    public static String sanitize(String name) {
        if (name == null) {
            return "export";
        }
        StringBuilder sb = new StringBuilder(name.length());
        for (int i = 0; i < name.length(); i++) {
            char c = name.charAt(i);
            sb.append(c < 0x20 || c == 0x7f || ILLEGAL.indexOf(c) >= 0 || Character.isWhitespace(c) ? '_' : c);
        }
        String safe = sb.toString().replaceAll("_+", "_");
        // Windows drops trailing dots and spaces; a leading dot hides the file on Unix
        safe = safe.replaceAll("^[._]+", "").replaceAll("[._ ]+$", "");
        if (safe.length() > MAX_PART_LENGTH * 2) {
            safe = safe.substring(0, MAX_PART_LENGTH * 2);
        }
        if (safe.isEmpty()) {
            return "export";
        }
        String base = safe.contains(".") ? safe.substring(0, safe.indexOf('.')) : safe;
        if (WINDOWS_RESERVED.contains(base.toUpperCase(Locale.ROOT))) {
            safe = "_" + safe;
        }
        return safe;
    }

    /**
     * Gives a path the extension of a format. A path that already ends with the
     * extension is returned unchanged; one that ends with the extension of
     * another export format has that extension replaced; otherwise the
     * extension is appended.
     *
     * @param path   the path chosen by the user
     * @param format the export format
     * @return the path with the right extension
     */
    public static Path withExtension(Path path, ExportFormat format) {
        Path fileName = path.getFileName();
        if (fileName == null) {
            return path;
        }
        String name = fileName.toString();
        if (format.matches(name)) {
            return path;
        }
        for (ExportFormat other : ExportFormat.values()) {
            if (other.matches(name)) {
                name = name.substring(0, name.length() - other.extension().length() - 1);
                break;
            }
        }
        return path.resolveSibling(name + "." + format.extension());
    }

    /**
     * The folder offered for exports: the user's Documents folder if there is
     * one, otherwise the home folder.
     *
     * @return the folder
     */
    public static Path defaultFolder() {
        Path home = Paths.get(System.getProperty("user.home", "."));
        Path documents = home.resolve("Documents");
        return Files.isDirectory(documents) ? documents : home;
    }

    /**
     * Returns the last segment of a directory path written with either
     * separator, so paths recorded on another system work too.
     */
    private static String lastSegment(String path) {
        if (path == null) {
            return "";
        }
        String trimmed = path.replaceAll("[\\\\/]+$", "");
        int cut = Math.max(trimmed.lastIndexOf('/'), trimmed.lastIndexOf('\\'));
        String segment = cut >= 0 ? trimmed.substring(cut + 1) : trimmed;
        // A bare drive such as "C:" leaves just the letter
        segment = segment.replace(":", "");
        if (segment.length() > MAX_PART_LENGTH) {
            segment = segment.substring(0, MAX_PART_LENGTH);
        }
        return segment;
    }
}
