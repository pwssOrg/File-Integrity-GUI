package org.pwss.export.format;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.pwss.export.ScanFixtures.builder;
import static org.pwss.export.ScanFixtures.diff;
import static org.pwss.export.ScanFixtures.file;
import static org.pwss.export.ScanFixtures.scan;
import static org.pwss.export.ScanFixtures.summary;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.pwss.export.ExportFormat;
import org.pwss.export.model.ScanReport;
import org.pwss.model.entity.Scan;
import org.pwss.model.entity.ScanSummary;

class ExportersTest {

    private static final String TRICKY = "/data/=cmd|calc, \"quoted\" <script>alert(1)</script> Åäö 日本.txt";

    private static ScanReport report() {
        Scan baselineScan = scan(1, "2026-12-01T09:00:00Z");
        Scan scan = scan(2, "2026-12-10T08:00:00Z");
        var plain = file(10, "/data/plain.txt", 1536, "2026-12-01T00:00:00Z");
        var tricky = file(11, TRICKY, 10, "2026-12-01T00:00:00Z");
        ScanSummary trickyNow = summary(101, scan, tricky, "new");
        return builder().build(scan,
                List.of(summary(100, scan, plain, "plain"), trickyNow),
                List.of(diff(summary(50, baselineScan, tricky, "old"), trickyNow)));
    }

    @ParameterizedTest
    @EnumSource(ExportFormat.class)
    void everyFormatIsDeterministicAndUsesFixedLineEndings(ExportFormat format) {
        ScanReport report = report();
        String first = format.newExporter().writeToString(report);
        String second = format.newExporter().writeToString(report);

        assertEquals(first, second);
        assertFalse(first.isEmpty());
        if (format == ExportFormat.CSV) {
            assertFalse(first.replace("\r\n", "").contains("\n"), "CSV records end with CRLF only");
        } else {
            assertFalse(first.contains("\r"), format + " uses \\n regardless of the operating system");
        }
    }

    @Test
    void jsonContainsSummaryFilesHashesAndDifferences() throws Exception {
        String json = new JsonScanReportExporter().writeToString(report());
        JsonNode root = new ObjectMapper().readTree(json);

        assertEquals("1.0", root.get("schemaVersion").asText());
        assertEquals("2026-12-10T08:00:00Z", root.at("/scan/scanTime").asText());
        assertEquals(2, root.at("/summary/totalFiles").asInt());
        assertEquals(1, root.at("/summary/changedFiles").asInt());
        assertEquals(1, root.at("/summary/unchangedFiles").asInt());
        assertEquals("CHANGES_DETECTED", root.at("/summary/result").asText());

        JsonNode changed = root.at("/files/0");
        assertEquals("CHANGED", changed.get("status").asText());
        assertEquals(TRICKY, changed.get("path").asText(), "JSON keeps the path exactly, including Unicode");
        assertEquals("sha256-old", changed.at("/expectedHashes/sha256").asText());
        assertEquals("sha256-new", changed.at("/actualHashes/sha256").asText());
        assertEquals("sha256", changed.at("/differences/0/attribute").asText());

        JsonNode unchanged = root.at("/files/1");
        assertEquals("UNCHANGED", unchanged.get("status").asText());
        assertTrue(unchanged.get("expectedHashes").isNull());
        assertEquals(0, unchanged.get("differences").size());
        assertEquals(10, changed.size(), "only the documented fields are written");
        assertTrue(changed.get("changed") == null, "helper methods do not leak into the JSON");
    }

    @Test
    void jsonKeepsFieldOrder() {
        String json = new JsonScanReportExporter().writeToString(report());
        int schema = json.indexOf("\"schemaVersion\"");
        int scan = json.indexOf("\"scan\"");
        int summary = json.indexOf("\"summary\"");
        int files = json.indexOf("\"files\"");
        assertTrue(schema < scan && scan < summary && summary < files, json);
    }

    @Test
    void csvHasBomHeaderAndEscapedRows() {
        String csv = new CsvScanReportExporter().writeToString(report());

        assertEquals(CsvScanReportExporter.BOM, csv.charAt(0));
        String[] lines = csv.substring(1).split("\r\n");
        assertEquals(String.join(",", CsvScanReportExporter.COLUMNS), lines[0]);
        assertEquals(3, lines.length, "header plus one row per file");
        assertTrue(lines[1].startsWith("2,2026-12-10T08:00:00Z,Changed,"));
        assertTrue(lines[1].contains("\"/data/=cmd|calc, \"\"quoted\"\" <script>"),
                "cells with commas or quotes are quoted and quotes doubled");
        assertTrue(lines[1].endsWith(",sha256; sha3; blake2b"));
        assertTrue(lines[2].contains(",Unchanged,/data/plain.txt,plain.txt,/data,1536,"));
    }

    @Test
    void csvNeutralisesFormulaCells() {
        assertEquals("'=SUM(A1)", CsvScanReportExporter.escape("=SUM(A1)"));
        assertEquals("'+1", CsvScanReportExporter.escape("+1"));
        assertEquals("'@x", CsvScanReportExporter.escape("@x"));
        assertEquals("\"'=a,b\"", CsvScanReportExporter.escape("=a,b"));
        assertEquals("/plain/path", CsvScanReportExporter.escape("/plain/path"));
        assertEquals("", CsvScanReportExporter.escape(null));
    }

    @Test
    void htmlEscapesValuesAndShowsSummary() {
        String html = new HtmlScanReportExporter().writeToString(report());

        assertTrue(html.startsWith("<!DOCTYPE html>"));
        assertFalse(html.contains("<script>alert(1)</script>"), "file names cannot inject markup");
        assertTrue(html.contains("&lt;script&gt;alert(1)&lt;/script&gt;"));
        assertTrue(html.contains("Åäö 日本.txt"), "Unicode is written as is (the file is UTF-8)");
        assertTrue(html.contains("<meta charset=\"utf-8\">"));
        assertTrue(html.contains("Changes detected"));
        assertTrue(html.contains("Changed (1)") && html.contains("Unchanged (1)"));
        assertTrue(html.contains("1.5 KiB"));
    }

    @Test
    void humanSizeUsesBinaryUnits() {
        assertEquals("0 B", HtmlScanReportExporter.humanSize(0));
        assertEquals("1023 B", HtmlScanReportExporter.humanSize(1023));
        assertEquals("1.0 KiB", HtmlScanReportExporter.humanSize(1024));
        assertEquals("2.0 GiB", HtmlScanReportExporter.humanSize(2L * 1024 * 1024 * 1024));
    }
}
