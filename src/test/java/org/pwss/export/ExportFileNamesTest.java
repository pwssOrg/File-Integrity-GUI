package org.pwss.export;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.pwss.export.ScanFixtures.ZONE;
import static org.pwss.export.ScanFixtures.directory;
import static org.pwss.export.ScanFixtures.scan;

import java.nio.file.Path;
import java.nio.file.Paths;
import org.junit.jupiter.api.Test;

class ExportFileNamesTest {

    @Test
    void suggestsNameFromScanIdDirectoryAndTime() {
        String name = ExportFileNames.suggest(
                scan(42, "2026-12-11T10:15:30Z", directory(1, "/home/user/Documents"), false),
                ExportFormat.JSON, ZONE);

        assertEquals("scan-42-Documents-20261211-101530.json", name);
    }

    @Test
    void suggestsSafeNameForWindowsDirectories() {
        assertEquals("scan-1-Program_Files-20261211-101530.csv", ExportFileNames.suggest(
                scan(1, "2026-12-11T10:15:30Z", directory(1, "C:\\Program Files\\"), false),
                ExportFormat.CSV, ZONE));
        assertEquals("scan-2-D-20261211-101530.html", ExportFileNames.suggest(
                scan(2, "2026-12-11T10:15:30Z", directory(1, "D:\\"), false), ExportFormat.HTML, ZONE));
        assertEquals("scan-3-20261211-101530.json", ExportFileNames.suggest(
                scan(3, "2026-12-11T10:15:30Z", directory(1, "/"), false), ExportFormat.JSON, ZONE));
    }

    @Test
    void sanitizeRemovesCharactersRejectedByAnySystem() {
        String safe = ExportFileNames.sanitize("a<b>c:d\"e/f\\g|h?i*j\tk\u0001l");
        for (char c : "<>:\"/\\|?*\t\u0001".toCharArray()) {
            assertFalse(safe.indexOf(c) >= 0, "contains " + (int) c);
        }
        assertEquals("a_b_c_d_e_f_g_h_i_j_k_l", safe);
    }

    @Test
    void sanitizeAvoidsWindowsDeviceNamesAndTrailingDots() {
        assertEquals("_CON", ExportFileNames.sanitize("CON"));
        assertEquals("_nul.json", ExportFileNames.sanitize("nul.json"));
        assertEquals("_LPT1", ExportFileNames.sanitize("LPT1"));
        assertEquals("CONSOLE", ExportFileNames.sanitize("CONSOLE"));
        assertEquals("report", ExportFileNames.sanitize("report. . ."));
        assertEquals("hidden", ExportFileNames.sanitize(".hidden"));
        assertEquals("export", ExportFileNames.sanitize("..."));
        assertEquals("export", ExportFileNames.sanitize(null));
        assertEquals("Skärmbild_日本", ExportFileNames.sanitize("Skärmbild 日本"), "Unicode letters are kept");
    }

    @Test
    void sanitizeLimitsLength() {
        assertTrue(ExportFileNames.sanitize("x".repeat(500)).length() <= 120);
    }

    @Test
    void withExtensionAddsOrSwapsExtension() {
        Path dir = Paths.get("exports");
        assertEquals(dir.resolve("scan.json"), ExportFileNames.withExtension(dir.resolve("scan"), ExportFormat.JSON));
        assertEquals(dir.resolve("scan.JSON"), ExportFileNames.withExtension(dir.resolve("scan.JSON"), ExportFormat.JSON));
        assertEquals(dir.resolve("scan.html"), ExportFileNames.withExtension(dir.resolve("scan.csv"), ExportFormat.HTML));
        assertEquals(dir.resolve("scan.v2.csv"), ExportFileNames.withExtension(dir.resolve("scan.v2"), ExportFormat.CSV));
    }

    @Test
    void defaultFolderIsAbsoluteOrBasedOnHome() {
        Path folder = ExportFileNames.defaultFolder();
        assertTrue(folder.startsWith(Paths.get(System.getProperty("user.home"))));
    }
}
