package org.pwss.export;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.pwss.export.ScanFixtures.builder;
import static org.pwss.export.ScanFixtures.diff;
import static org.pwss.export.ScanFixtures.file;
import static org.pwss.export.ScanFixtures.scan;
import static org.pwss.export.ScanFixtures.summary;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.pwss.export.model.Difference;
import org.pwss.export.model.FileIntegrityStatus;
import org.pwss.export.model.FileReportEntry;
import org.pwss.export.model.ScanReport;
import org.pwss.export.model.ScanReportSummary;
import org.pwss.model.entity.Diff;
import org.pwss.model.entity.Scan;
import org.pwss.model.entity.ScanSummary;

class ScanReportBuilderTest {

    private final Scan baselineScan = scan(1, "2026-12-01T09:00:00Z");
    private final Scan scan = scan(2, "2026-12-10T08:00:00Z");

    @Test
    void includesChangedAndUnchangedFilesWithSummary() {
        var a = file(10, "/home/user/documents/a.txt", 100, "2026-12-01T00:00:00Z");
        var b = file(11, "/home/user/documents/b.txt", 200, "2026-12-01T00:00:00Z");
        var bChanged = file(11, "/home/user/documents/b.txt", 250, "2026-12-09T00:00:00Z");

        ScanSummary aNow = summary(100, scan, a, "a");
        ScanSummary bNow = summary(101, scan, bChanged, "b2");
        ScanSummary bBaseline = summary(50, baselineScan, b, "b1");

        ScanReport report = builder().build(scan, List.of(aNow, bNow), List.of(diff(bBaseline, bNow)));

        assertEquals(new ScanReportSummary(2, 1, 1, ScanReportSummary.CHANGES_DETECTED), report.summary());
        assertEquals(2, report.files().size());

        FileReportEntry changed = report.files().get(0);
        assertEquals(FileIntegrityStatus.CHANGED, changed.status(), "changed files come first");
        assertEquals("/home/user/documents/b.txt", changed.path());
        assertEquals("sha256-b1", changed.expectedHashes().sha256());
        assertEquals("sha256-b2", changed.actualHashes().sha256());
        assertEquals("2026-12-10T08:30:00Z", changed.changeDetectedAt());
        assertEquals(List.of(
                new Difference("sha256", "sha256-b1", "sha256-b2"),
                new Difference("sha3", "sha3-b1", "sha3-b2"),
                new Difference("blake2b", "blake2b-b1", "blake2b-b2"),
                new Difference("size", "200", "250"),
                new Difference("lastModified", "2026-12-01T00:00:00Z", "2026-12-09T00:00:00Z")),
                changed.differences());

        FileReportEntry unchanged = report.files().get(1);
        assertEquals(FileIntegrityStatus.UNCHANGED, unchanged.status());
        assertEquals("a.txt", unchanged.fileName());
        assertNull(unchanged.expectedHashes(), "no expected hashes are invented for unchanged files");
        assertEquals("sha256-a", unchanged.actualHashes().sha256());
        assertTrue(unchanged.differences().isEmpty());
    }

    @Test
    void describesScanAndUsesFixedClockAndZone() {
        ScanReport report = builder().build(scan, List.of(), List.of());

        assertEquals(ScanReport.SCHEMA_VERSION, report.schemaVersion());
        assertEquals("2026-12-11T10:00:00Z", report.generatedAt());
        assertEquals(2, report.scan().id());
        assertEquals("2026-12-10T08:00:00Z", report.scan().scanTime());
        assertEquals("COMPLETED", report.scan().status());
        assertEquals("/home/user/documents", report.scan().directoryPath());
        assertEquals(7L, report.scan().directoryId());
        assertEquals("scan notes", report.scan().notes());
        assertEquals(new ScanReportSummary(0, 0, 0, ScanReportSummary.NO_CHANGES), report.summary());
    }

    @Test
    void keepsDiffWhoseFileIsMissingFromSummaries() {
        var gone = file(12, "/home/user/documents/gone.txt", 5, "2026-12-01T00:00:00Z");
        ScanSummary baseline = summary(60, baselineScan, gone, "g1");
        ScanSummary fail = summary(102, scan, gone, "g2");

        ScanReport report = builder().build(scan, List.of(), List.of(diff(baseline, fail)));

        assertEquals(1, report.summary().changedFiles());
        assertEquals("/home/user/documents/gone.txt", report.files().get(0).path());
    }

    @Test
    void matchesDiffByFileIdWhenSummaryIdDiffers() {
        var f = file(13, "/home/user/documents/c.txt", 5, "2026-12-01T00:00:00Z");
        ScanSummary listed = summary(103, scan, f, "c2");
        ScanSummary failWithOtherId = summary(999, scan, f, "c2");
        ScanSummary baseline = summary(61, baselineScan, f, "c1");

        ScanReport report = builder().build(scan, List.of(listed), List.of(diff(baseline, failWithOtherId)));

        assertEquals(1, report.files().size(), "the file is listed once");
        assertEquals(FileIntegrityStatus.CHANGED, report.files().get(0).status());
    }

    @Test
    void doesNotModifyInput() {
        var f = file(14, "/home/user/documents/d.txt", 5, "2026-12-01T00:00:00Z");
        List<ScanSummary> summaries = new ArrayList<>(List.of(summary(104, scan, f, "d")));
        List<Diff> diffs = new ArrayList<>();
        List<ScanSummary> summariesBefore = List.copyOf(summaries);

        ScanReport report = builder().build(scan, summaries, diffs);

        assertEquals(summariesBefore, summaries);
        assertTrue(diffs.isEmpty());
        assertThrows(UnsupportedOperationException.class, () -> report.files().clear(),
                "the report itself is read-only");
    }

    @Test
    void toleratesNullListsAndMissingChecksums() {
        var f = file(15, "C:\\Users\\Åsa\\e.txt", 5, "2026-12-01T00:00:00Z");
        ScanSummary noChecksum = new ScanSummary(105, scan, f, scan.monitoredDirectory(), null);

        ScanReport empty = builder().build(scan, null, null);
        ScanReport report = builder().build(scan, List.of(noChecksum), null);

        assertEquals(0, empty.summary().totalFiles());
        assertNull(report.files().get(0).actualHashes());
        assertEquals("C:\\Users\\Åsa\\e.txt", report.files().get(0).path(), "paths are kept exactly");
        assertEquals("e.txt", report.files().get(0).fileName());
    }

    @Test
    void sortsByStatusThenPath() {
        var z = file(20, "/z.txt", 1, "2026-12-01T00:00:00Z");
        var a = file(21, "/a.txt", 1, "2026-12-01T00:00:00Z");
        var m = file(22, "/m.txt", 1, "2026-12-01T00:00:00Z");
        ScanSummary mNow = summary(202, scan, m, "m2");

        ScanReport report = builder().build(scan,
                List.of(summary(200, scan, z, "z"), summary(201, scan, a, "a"), mNow),
                List.of(diff(summary(70, baselineScan, m, "m1"), mNow)));

        assertEquals(List.of("/m.txt", "/a.txt", "/z.txt"),
                report.files().stream().map(FileReportEntry::path).toList());
    }
}
