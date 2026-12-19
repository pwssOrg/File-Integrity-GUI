package org.pwss.export;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.Date;
import org.pwss.model.entity.Checksum;
import org.pwss.model.entity.Diff;
import org.pwss.model.entity.File;
import org.pwss.model.entity.MonitoredDirectory;
import org.pwss.model.entity.Notes;
import org.pwss.model.entity.Scan;
import org.pwss.model.entity.ScanSummary;
import org.pwss.model.entity.Time;

/**
 * Builds scan entities for tests.
 */
public final class ScanFixtures {

    /**
     * Fixed zone and clock, so output does not depend on the machine running
     * the tests.
     */
    public static final ZoneId ZONE = ZoneOffset.UTC;
    public static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-11T10:00:00Z"), ZONE);

    public static final MonitoredDirectory DIR = directory(7, "/home/user/documents");

    private ScanFixtures() {
    }

    public static MonitoredDirectory directory(long id, String path) {
        return new MonitoredDirectory(id, path, true, time(1, "2026-01-01T00:00:00Z"), null,
                new Notes(1, null, null, null, null), true, true);
    }

    public static Time time(long id, String instant) {
        Date date = Date.from(Instant.parse(instant));
        return new Time(id, date, date);
    }

    public static Scan scan(long id, String instant, MonitoredDirectory dir, boolean baseline) {
        return new Scan(id, time(id, instant), "COMPLETED", new Notes(id, "scan notes", null, null, null), dir, baseline);
    }

    public static Scan scan(long id, String instant) {
        return scan(id, instant, DIR, false);
    }

    public static File file(long id, String path, long size, String mtime) {
        int cut = Math.max(path.lastIndexOf('/'), path.lastIndexOf('\\'));
        return new File(id, path, path.substring(cut + 1), cut > 0 ? path.substring(0, cut) : "", size,
                Date.from(Instant.parse(mtime)));
    }

    public static Checksum checksum(long id, File file, String seed) {
        return new Checksum(id, file, "sha256-" + seed, "sha3-" + seed, "blake2b-" + seed);
    }

    public static ScanSummary summary(long id, Scan scan, File file, String seed) {
        return new ScanSummary(id, scan, file, scan.monitoredDirectory(), checksum(id, file, seed));
    }

    public static Diff diff(ScanSummary baseline, ScanSummary fail) {
        return new Diff(baseline, fail, time(99, "2026-12-10T08:30:00Z"));
    }

    public static ScanReportBuilder builder() {
        return new ScanReportBuilder(CLOCK, ZONE);
    }
}
