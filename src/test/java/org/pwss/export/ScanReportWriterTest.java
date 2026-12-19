package org.pwss.export;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.pwss.export.ScanFixtures.builder;
import static org.pwss.export.ScanFixtures.file;
import static org.pwss.export.ScanFixtures.scan;
import static org.pwss.export.ScanFixtures.summary;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.pwss.exception.export.ScanExportException;
import org.pwss.export.model.ScanReport;
import org.pwss.model.entity.Scan;

/**
 * Writes real files. Paths are built with {@link Path#resolve(String)} only,
 * never with hard-coded separators, so the same tests run on Windows, macOS and
 * Linux.
 */
class ScanReportWriterTest {

    @TempDir
    Path tmp;

    private final ScanReportWriter writer = new ScanReportWriter();

    private static ScanReport report() {
        Scan scan = scan(2, "2026-12-10T08:00:00Z");
        return builder().build(scan,
                List.of(summary(100, scan, file(10, "/data/Åsa's file.txt", 10, "2026-12-01T00:00:00Z"), "x")),
                List.of());
    }

    @ParameterizedTest
    @EnumSource(ExportFormat.class)
    void writesEveryFormatAsUtf8(ExportFormat format) throws Exception {
        ScanReport report = report();
        Path target = tmp.resolve("report." + format.extension());

        Path written = writer.write(report, format, target);

        assertEquals(target.toAbsolutePath().normalize(), written);
        byte[] expected = format.newExporter().writeToString(report).getBytes(StandardCharsets.UTF_8);
        assertArrayEquals(expected, Files.readAllBytes(written), "the file holds exactly the UTF-8 output");
        assertNoTempFilesLeft();
    }

    @Test
    void jsonFileCanBeReadBack() throws Exception {
        Path written = writer.write(report(), ExportFormat.JSON, tmp.resolve("scan.json"));

        var root = new ObjectMapper().readTree(Files.readString(written, StandardCharsets.UTF_8));
        assertEquals("/data/Åsa's file.txt", root.at("/files/0/path").asText());
    }

    @Test
    void createsMissingFoldersAndHandlesSpacesAndUnicode() throws Exception {
        Path target = tmp.resolve("new folder").resolve("Skärmbilder 日本").resolve("scan export.json");

        Path written = writer.write(report(), ExportFormat.JSON, target);

        assertTrue(Files.isRegularFile(written));
        assertEquals("scan export.json", written.getFileName().toString());
    }

    @Test
    void resolvesRelativeAndDotSegments() throws Exception {
        Path target = tmp.resolve("a").resolve("..").resolve("b").resolve(".").resolve("scan.csv");

        Path written = writer.write(report(), ExportFormat.CSV, target);

        assertEquals(tmp.resolve("b").resolve("scan.csv").toAbsolutePath().normalize(), written);
        assertTrue(Files.exists(written));
    }

    @Test
    void replacesExistingFile() throws Exception {
        Path target = tmp.resolve("scan.json");
        Files.writeString(target, "old content that is longer than nothing at all");

        writer.write(report(), ExportFormat.JSON, target);

        assertTrue(Files.readString(target, StandardCharsets.UTF_8).startsWith("{"));
        assertNoTempFilesLeft();
    }

    @Test
    void refusesDirectoryAsTarget() throws Exception {
        Path folder = Files.createDirectory(tmp.resolve("folder"));

        ScanExportException e = assertThrows(ScanExportException.class,
                () -> writer.write(report(), ExportFormat.JSON, folder));
        assertTrue(e.getMessage().contains("is a directory"), e.getMessage());
    }

    @Test
    void reportsFileInTheWayOfParentFolder() throws Exception {
        Path blocker = Files.writeString(tmp.resolve("blocker"), "x");

        ScanExportException e = assertThrows(ScanExportException.class,
                () -> writer.write(report(), ExportFormat.JSON, blocker.resolve("scan.json")));
        assertFalse(e.getMessage().isBlank());
        assertTrue(Files.isRegularFile(blocker), "the existing file is left alone");
    }

    @Test
    void refusesMissingTarget() {
        assertThrows(ScanExportException.class, () -> writer.write(report(), ExportFormat.JSON, null));
    }

    @Test
    void parseRejectsBlankAndInvalidPaths() throws Exception {
        assertThrows(ScanExportException.class, () -> ScanReportWriter.parse(" "));
        // NUL is rejected by every supported file system
        assertThrows(ScanExportException.class, () -> ScanReportWriter.parse("bad\u0000name.json"));

        Path parsed = ScanReportWriter.parse(tmp.resolve("x.json").toString());
        assertTrue(parsed.isAbsolute());
    }

    @Test
    void exportingTwiceGivesIdenticalFiles() throws Exception {
        ScanReport report = report();
        Path one = writer.write(report, ExportFormat.HTML, tmp.resolve("one.html"));
        Path two = writer.write(report, ExportFormat.HTML, tmp.resolve("two.html"));

        assertArrayEquals(Files.readAllBytes(one), Files.readAllBytes(two));
    }

    private void assertNoTempFilesLeft() throws IOException {
        try (Stream<Path> files = Files.list(tmp)) {
            assertTrue(files.noneMatch(p -> p.getFileName().toString().endsWith(".tmp")),
                    "temporary files are cleaned up");
        }
    }
}
