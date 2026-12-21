package org.pwss.export.format;

import java.io.IOException;
import java.io.Writer;
import java.util.List;
import java.util.stream.Collectors;
import org.pwss.export.ScanReportExporter;
import org.pwss.export.model.FileReportEntry;
import org.pwss.export.model.HashValues;
import org.pwss.export.model.ScanReport;

/**
 * Writes a scan report as CSV (RFC 4180): a header row, then one row per file.
 * <p>
 * Every row repeats the scan id and time, so rows from several exports can be
 * combined. Records end with {@code \r\n} as the RFC specifies, on every
 * operating system.
 * <p>
 * The file starts with a UTF-8 byte order mark, so spreadsheet programs
 * (Excel in particular) read non-ASCII file names correctly. A cell that
 * starts with {@code =}, {@code +}, {@code -}, {@code @}, a tab or a carriage
 * return is prefixed with an apostrophe, so a crafted file name cannot run as
 * a spreadsheet formula. Use the JSON export for exact, unaltered values.
 */
public final class CsvScanReportExporter implements ScanReportExporter {

    /**
     * The byte order mark written at the start of the file.
     */
    public static final char BOM = '\uFEFF';

    /**
     * The column names, in order.
     */
    public static final List<String> COLUMNS = List.of(
            "scan_id", "scan_time", "status", "path", "file_name", "directory", "size_bytes", "last_modified",
            "expected_sha256", "actual_sha256", "expected_sha3", "actual_sha3", "expected_blake2b",
            "actual_blake2b", "change_detected_at", "differences");

    private static final String EOL = "\r\n";

    @Override
    public void write(ScanReport report, Writer out) throws IOException {
        out.write(BOM);
        writeRow(out, COLUMNS);

        String scanId = report.scan() != null ? Long.toString(report.scan().id()) : "";
        String scanTime = report.scan() != null ? report.scan().scanTime() : "";
        for (FileReportEntry file : report.files()) {
            HashValues expected = file.expectedHashes();
            HashValues actual = file.actualHashes();
            writeRow(out, List.of(
                    scanId,
                    nullToEmpty(scanTime),
                    file.status().label(),
                    nullToEmpty(file.path()),
                    nullToEmpty(file.fileName()),
                    nullToEmpty(file.directory()),
                    file.sizeBytes() != null ? Long.toString(file.sizeBytes()) : "",
                    nullToEmpty(file.lastModified()),
                    expected != null ? nullToEmpty(expected.sha256()) : "",
                    actual != null ? nullToEmpty(actual.sha256()) : "",
                    expected != null ? nullToEmpty(expected.sha3()) : "",
                    actual != null ? nullToEmpty(actual.sha3()) : "",
                    expected != null ? nullToEmpty(expected.blake2b()) : "",
                    actual != null ? nullToEmpty(actual.blake2b()) : "",
                    nullToEmpty(file.changeDetectedAt()),
                    file.differences().stream()
                            .map(d -> d.attribute())
                            .collect(Collectors.joining("; "))));
        }
        out.flush();
    }

    private static void writeRow(Writer out, List<String> cells) throws IOException {
        for (int i = 0; i < cells.size(); i++) {
            if (i > 0) {
                out.write(',');
            }
            out.write(escape(cells.get(i)));
        }
        out.write(EOL);
    }

    /**
     * Escapes one cell: neutralises formula prefixes, then quotes the cell if it
     * holds a comma, quote or line break.
     *
     * @param value the cell value
     * @return the escaped cell
     */
    static String escape(String value) {
        String cell = value == null ? "" : value;
        if (!cell.isEmpty() && "=+-@\t\r".indexOf(cell.charAt(0)) >= 0) {
            cell = "'" + cell;
        }
        if (cell.indexOf(',') >= 0 || cell.indexOf('"') >= 0 || cell.indexOf('\n') >= 0
                || cell.indexOf('\r') >= 0) {
            cell = '"' + cell.replace("\"", "\"\"") + '"';
        }
        return cell;
    }

    private static String nullToEmpty(String value) {
        return value == null ? "" : value;
    }
}
