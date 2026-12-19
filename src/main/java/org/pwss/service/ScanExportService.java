package org.pwss.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.concurrent.ExecutionException;
import org.pwss.exception.PWSSbaseException;
import org.pwss.export.ExportFormat;
import org.pwss.export.ScanHistory;
import org.pwss.export.ScanReportBuilder;
import org.pwss.export.ScanReportWriter;
import org.pwss.export.model.ScanReport;
import org.pwss.export.model.ScanReportSummary;
import org.pwss.model.entity.Diff;
import org.pwss.model.entity.MonitoredDirectory;
import org.pwss.model.entity.Scan;
import org.pwss.model.entity.ScanSummary;

/**
 * Exports scan results to files.
 * <p>
 * The service only reads: it fetches a scan's files and diffs through the
 * existing {@link ScanService} and {@link ScanSummaryService}, turns them into
 * a {@link ScanReport} with {@link ScanReportBuilder} and writes that with
 * {@link ScanReportWriter}. Scanning itself is not touched.
 * <p>
 * Errors from the backend are passed on unchanged, so an expired session still
 * sends the user to the login screen; file errors arrive as
 * {@link org.pwss.exception.export.ScanExportException} with a message for the user.
 */
public class ScanExportService {

    /**
     * The result of an export.
     *
     * @param file    the written file
     * @param format  the format it was written in
     * @param summary the totals of the exported scan
     * @param bytes   the size of the written file
     */
    public record ExportResult(Path file, ExportFormat format, ScanReportSummary summary, long bytes) {
    }

    /**
     * Upper bound for the number of diffs fetched for one scan; the backend
     * takes an explicit limit.
     */
    private static final long DIFF_LIMIT = Integer.MAX_VALUE - 1L;

    private final ScanService scanService;
    private final ScanSummaryService scanSummaryService;
    private final ScanReportBuilder builder;
    private final ScanReportWriter writer;
    private final ScanHistory history;

    /**
     * Creates the service with its own backend services.
     */
    public ScanExportService() {
        this(new ScanService(), new ScanSummaryService(), new ScanReportBuilder(), new ScanReportWriter());
    }

    /**
     * Creates the service with the given collaborators.
     *
     * @param scanService        used to list scans and fetch diffs
     * @param scanSummaryService used to fetch the files of a scan
     * @param builder            builds the report
     * @param writer             writes the report
     */
    public ScanExportService(ScanService scanService, ScanSummaryService scanSummaryService,
            ScanReportBuilder builder, ScanReportWriter writer) {
        this.scanService = scanService;
        this.scanSummaryService = scanSummaryService;
        this.builder = builder;
        this.writer = writer;
        this.history = new ScanHistory(count -> scanService.getMostRecentScans(count));
    }

    /**
     * Finds the newest scans of a monitored directory.
     *
     * @param directory the directory
     * @param limit     the number of scans wanted
     * @return the scans, newest first
     * @throws Exception if the scans cannot be fetched
     */
    public ScanHistory.Result recentScans(MonitoredDirectory directory, int limit) throws Exception {
        return history.mostRecent(directory.id(), limit);
    }

    /**
     * Finds the scans of a monitored directory between two days, both included.
     *
     * @param directory the directory
     * @param from      the first day, or null
     * @param to        the last day, or null
     * @return the scans, newest first
     * @throws Exception if the scans cannot be fetched
     */
    public ScanHistory.Result scansBetween(MonitoredDirectory directory, LocalDate from, LocalDate to)
            throws Exception {
        return history.between(directory.id(), from, to, ZoneId.systemDefault());
    }

    /**
     * Counts the changed files of a scan.
     *
     * @param scan the scan
     * @return the number of diffs, or null if the backend did not say
     * @throws Exception if the count cannot be fetched
     */
    public Integer changedFileCount(Scan scan) throws Exception {
        return scanService.getScanDiffsCount(scan.id());
    }

    /**
     * Builds the report for a scan without writing it.
     *
     * @param scan the scan
     * @return the report
     * @throws PWSSbaseException       if the backend refuses a request
     * @throws ExecutionException      if a request fails
     * @throws InterruptedException    if the thread is interrupted
     * @throws JsonProcessingException if a response cannot be read
     */
    public ScanReport buildReport(Scan scan)
            throws PWSSbaseException, ExecutionException, InterruptedException, JsonProcessingException {
        List<ScanSummary> summaries = scanSummaryService.getScanSummaryForScan(scan.id());
        List<Diff> diffs = scanService.getDiffs(scan.id(), DIFF_LIMIT, null, true);
        return builder.build(scan, summaries, diffs);
    }

    /**
     * Exports a scan to a file.
     *
     * @param scan   the scan
     * @param format the file format
     * @param target the destination file; replaced if it exists
     * @return what was written
     * @throws PWSSbaseException       if the backend refuses a request, or the
     *                                 file cannot be written
     *                                 ({@link org.pwss.exception.export.ScanExportException})
     * @throws ExecutionException      if a request fails
     * @throws InterruptedException    if the thread is interrupted
     * @throws JsonProcessingException if a response cannot be read
     */
    public ExportResult export(Scan scan, ExportFormat format, Path target)
            throws PWSSbaseException, ExecutionException, InterruptedException, JsonProcessingException {
        ScanReport report = buildReport(scan);
        Path written = writer.write(report, format, target);
        long bytes;
        try {
            bytes = Files.size(written);
        } catch (IOException e) {
            bytes = -1;
        }
        return new ExportResult(written, format, report.summary(), bytes);
    }
}
