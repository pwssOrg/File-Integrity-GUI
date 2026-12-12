package org.pwss.export.model;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;

/**
 * The scan an export report describes.
 *
 * @param id            the scan id
 * @param scanTime      when the scan ran (ISO-8601), or null if unknown
 * @param status        the scan status reported by the backend, for example
 *                      {@code COMPLETED}
 * @param baselineScan  true if the scan established the baseline; such a scan
 *                      records hashes but has nothing to compare them with
 * @param directoryId   the id of the monitored directory
 * @param directoryPath the path of the monitored directory
 * @param notes         the scan notes, or null
 */
@JsonPropertyOrder({ "id", "scanTime", "status", "baselineScan", "directoryId", "directoryPath", "notes" })
public record ScanReportScan(
        long id,
        String scanTime,
        String status,
        boolean baselineScan,
        Long directoryId,
        String directoryPath,
        String notes) {
}
