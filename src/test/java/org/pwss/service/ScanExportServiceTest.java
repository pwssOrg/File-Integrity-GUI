package org.pwss.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.pwss.export.ScanFixtures.builder;
import static org.pwss.export.ScanFixtures.diff;
import static org.pwss.export.ScanFixtures.file;
import static org.pwss.export.ScanFixtures.scan;
import static org.pwss.export.ScanFixtures.summary;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.pwss.exception.export.ScanExportException;
import org.pwss.exception.scan.GetScanDiffsException;
import org.pwss.export.ExportFormat;
import org.pwss.export.ScanReportWriter;
import org.pwss.model.entity.Diff;
import org.pwss.model.entity.Scan;
import org.pwss.model.entity.ScanSummary;

/**
 * Exercises the export end to end with the backend replaced by fixed data.
 */
class ScanExportServiceTest {

    @TempDir
    Path tmp;

    private final Scan baselineScan = scan(1, "2026-12-01T09:00:00Z");
    private final Scan scan = scan(2, "2026-12-10T08:00:00Z");
    private final ScanSummary unchanged = summary(100, scan, file(10, "/d/a.txt", 1, "2026-12-01T00:00:00Z"), "a");
    private final ScanSummary changed = summary(101, scan, file(11, "/d/b.txt", 1, "2026-12-01T00:00:00Z"), "b2");
    private final Diff diff = diff(summary(50, baselineScan, file(11, "/d/b.txt", 1, "2026-12-01T00:00:00Z"), "b1"),
            changed);
    private final List<ScanSummary> summaries = List.of(unchanged, changed);
    private final List<Diff> diffs = List.of(diff);

    private final ScanService scans = new ScanService() {
        @Override
        public List<Diff> getDiffs(long scanId, long limit, String sortField, boolean ascending)
                throws GetScanDiffsException {
            if (scanId == 666) {
                throw new GetScanDiffsException("Failed to fetch scan diffs");
            }
            return diffs;
        }
    };

    private final ScanSummaryService scanSummaries = new ScanSummaryService() {
        @Override
        public List<ScanSummary> getScanSummaryForScan(long scanId) {
            return summaries;
        }
    };

    private final ScanExportService service = new ScanExportService(scans, scanSummaries, builder(),
            new ScanReportWriter());

    @Test
    void exportsChangedAndUnchangedFilesToChosenPath() throws Exception {
        Path target = tmp.resolve("exports").resolve("scan.json");

        ScanExportService.ExportResult result = service.export(scan, ExportFormat.JSON, target);

        assertEquals(target.toAbsolutePath().normalize(), result.file());
        assertEquals(2, result.summary().totalFiles());
        assertEquals(1, result.summary().changedFiles());
        assertEquals(1, result.summary().unchangedFiles());
        assertEquals(Files.size(target), result.bytes());
        String json = Files.readString(target);
        assertTrue(json.contains("\"CHANGED\"") && json.contains("\"UNCHANGED\""));
    }

    @Test
    void leavesScanDataUntouched() throws Exception {
        List<ScanSummary> before = List.copyOf(summaries);
        Diff diffBefore = diff;

        service.export(scan, ExportFormat.CSV, tmp.resolve("scan.csv"));

        assertEquals(before, summaries);
        assertSame(diffBefore, diffs.get(0));
    }

    @Test
    void passesBackendErrorsOn() {
        Scan broken = scan(666, "2026-12-10T08:00:00Z");

        assertThrows(GetScanDiffsException.class, () -> service.export(broken, ExportFormat.JSON,
                tmp.resolve("x.json")));
        assertTrue(Files.notExists(tmp.resolve("x.json")), "nothing is written when data is missing");
    }

    @Test
    void reportsFileErrorsAsScanExportException() throws Exception {
        Path folder = Files.createDirectory(tmp.resolve("taken"));

        assertThrows(ScanExportException.class, () -> service.export(scan, ExportFormat.HTML, folder));
    }
}
