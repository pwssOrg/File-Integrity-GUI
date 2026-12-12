package org.pwss.export.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import java.util.List;

/**
 * One scanned file in an exported scan report.
 *
 * @param path             the full path of the file, as recorded by the scanner
 * @param fileName         the file name without its directory
 * @param directory        the directory holding the file
 * @param status           whether the file changed since the baseline
 * @param sizeBytes        the size found by the scan, in bytes, or null
 * @param lastModified     the modification time found by the scan (ISO-8601), or null
 * @param expectedHashes   the baseline hashes; only set for changed files
 * @param actualHashes     the hashes computed by the scan
 * @param changeDetectedAt when the change was recorded (ISO-8601); only set for
 *                         changed files
 * @param differences      the attributes that differ from the baseline; empty
 *                         for unchanged files
 */
@JsonPropertyOrder({ "path", "fileName", "directory", "status", "sizeBytes", "lastModified", "expectedHashes",
        "actualHashes", "changeDetectedAt", "differences" })
public record FileReportEntry(
        String path,
        String fileName,
        String directory,
        FileIntegrityStatus status,
        Long sizeBytes,
        String lastModified,
        HashValues expectedHashes,
        HashValues actualHashes,
        String changeDetectedAt,
        List<Difference> differences) {

    /**
     * Makes the list of differences unmodifiable, so a report cannot be changed
     * after it was built.
     */
    public FileReportEntry {
        differences = differences == null ? List.of() : List.copyOf(differences);
    }

    /**
     * @return true if the file changed since the baseline
     */
    @JsonIgnore
    public boolean isChanged() {
        return status == FileIntegrityStatus.CHANGED;
    }
}
