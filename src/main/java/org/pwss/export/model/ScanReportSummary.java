package org.pwss.export.model;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;

/**
 * The totals of an exported scan.
 *
 * @param totalFiles     the number of files in the report
 * @param changedFiles   the number of files that differ from the baseline
 * @param unchangedFiles the number of files that match the baseline
 * @param result         {@code NO_CHANGES} or {@code CHANGES_DETECTED}
 */
@JsonPropertyOrder({ "totalFiles", "changedFiles", "unchangedFiles", "result" })
public record ScanReportSummary(int totalFiles, int changedFiles, int unchangedFiles, String result) {

    /**
     * Result value when every file matches its baseline.
     */
    public static final String NO_CHANGES = "NO_CHANGES";

    /**
     * Result value when at least one file differs from its baseline.
     */
    public static final String CHANGES_DETECTED = "CHANGES_DETECTED";

    /**
     * Creates a summary from the counts.
     *
     * @param changedFiles   the number of changed files
     * @param unchangedFiles the number of unchanged files
     * @return the summary
     */
    public static ScanReportSummary of(int changedFiles, int unchangedFiles) {
        return new ScanReportSummary(changedFiles + unchangedFiles, changedFiles, unchangedFiles,
                changedFiles > 0 ? CHANGES_DETECTED : NO_CHANGES);
    }
}
