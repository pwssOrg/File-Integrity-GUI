package org.pwss.export.model;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import java.util.List;

/**
 * A complete, read-only overview of one scan, ready to be written in any
 * {@link org.pwss.export.ExportFormat}.
 * <p>
 * The report is a copy: building or exporting it never changes the scan data
 * it was made from.
 *
 * @param schemaVersion the version of this report layout, raised when fields
 *                      change in a way that affects readers
 * @param generator     the application that wrote the report
 * @param generatedAt   when the report was made (ISO-8601)
 * @param scan          the scan the report describes
 * @param summary       the totals
 * @param files         every file of the scan, changed files first, then by path
 */
@JsonPropertyOrder({ "schemaVersion", "generator", "generatedAt", "scan", "summary", "files" })
public record ScanReport(
        String schemaVersion,
        String generator,
        String generatedAt,
        ScanReportScan scan,
        ScanReportSummary summary,
        List<FileReportEntry> files) {

    /**
     * The current report layout version.
     */
    public static final String SCHEMA_VERSION = "1.0";

    /**
     * The generator name written into every report.
     */
    public static final String GENERATOR = "IntegrityHash";

    /**
     * Makes the file list unmodifiable.
     */
    public ScanReport {
        files = files == null ? List.of() : List.copyOf(files);
    }
}
