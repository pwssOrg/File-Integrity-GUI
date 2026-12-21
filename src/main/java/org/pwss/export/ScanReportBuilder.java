package org.pwss.export;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import org.pwss.export.model.Difference;
import org.pwss.export.model.FileIntegrityStatus;
import org.pwss.export.model.FileReportEntry;
import org.pwss.export.model.HashValues;
import org.pwss.export.model.ScanReport;
import org.pwss.export.model.ScanReportScan;
import org.pwss.export.model.ScanReportSummary;
import org.pwss.model.entity.Checksum;
import org.pwss.model.entity.Diff;
import org.pwss.model.entity.File;
import org.pwss.model.entity.MonitoredDirectory;
import org.pwss.model.entity.Scan;
import org.pwss.model.entity.ScanSummary;

/**
 * Builds a {@link ScanReport} from the data the backend already returns for a
 * scan: the scan itself, one {@link ScanSummary} per scanned file and one
 * {@link Diff} per file that no longer matches its baseline.
 * <p>
 * No scanning logic is repeated here. A file is {@link FileIntegrityStatus#CHANGED}
 * exactly when the backend reported a diff for it; every other file is
 * {@link FileIntegrityStatus#UNCHANGED}. The input is only read, never changed.
 * <p>
 * All times are written as ISO-8601 with the offset of the configured zone,
 * so a report reads the same on every operating system.
 */
public final class ScanReportBuilder {

    /**
     * Attribute names used in {@link Difference#attribute()}.
     */
    public static final String ATTR_SHA256 = "sha256";
    public static final String ATTR_SHA3 = "sha3";
    public static final String ATTR_BLAKE2B = "blake2b";
    public static final String ATTR_SIZE = "size";
    public static final String ATTR_LAST_MODIFIED = "lastModified";

    private static final DateTimeFormatter ISO = DateTimeFormatter.ISO_OFFSET_DATE_TIME;

    private final Clock clock;
    private final ZoneId zone;

    /**
     * Creates a builder that uses the system clock and time zone.
     */
    public ScanReportBuilder() {
        this(Clock.systemDefaultZone(), ZoneId.systemDefault());
    }

    /**
     * Creates a builder with a fixed clock and zone, for repeatable output.
     *
     * @param clock the clock giving the report's generation time
     * @param zone  the zone in which times are written
     */
    public ScanReportBuilder(Clock clock, ZoneId zone) {
        this.clock = Objects.requireNonNull(clock, "clock");
        this.zone = Objects.requireNonNull(zone, "zone");
    }

    /**
     * Builds the report.
     *
     * @param scan      the scan to describe
     * @param summaries every file recorded by the scan; may be null or empty
     * @param diffs     the diffs found by the scan; may be null or empty
     * @return the report
     */
    public ScanReport build(Scan scan, List<ScanSummary> summaries, List<Diff> diffs) {
        Objects.requireNonNull(scan, "scan");
        List<ScanSummary> fileSummaries = summaries == null ? List.of() : summaries;
        List<Diff> scanDiffs = diffs == null ? List.of() : diffs;

        DiffIndex index = new DiffIndex(scanDiffs);
        List<FileReportEntry> files = new ArrayList<>(fileSummaries.size());
        Set<String> seenPaths = new HashSet<>();

        for (ScanSummary summary : fileSummaries) {
            if (summary == null) {
                continue;
            }
            Diff diff = index.take(summary);
            files.add(diff != null ? changedEntry(summary, diff) : unchangedEntry(summary));
            String path = pathOf(summary);
            if (path != null) {
                seenPaths.add(path);
            }
        }
        // A diff whose file is missing from the summaries is still a change the
        // user must see, so it is never dropped
        for (Diff diff : index.remaining()) {
            ScanSummary current = diff.integrityFail() != null ? diff.integrityFail() : diff.baseline();
            String path = pathOf(current);
            if (path == null || seenPaths.add(path)) {
                files.add(changedEntry(current, diff));
            }
        }

        files.sort(Comparator
                .comparing((FileReportEntry entry) -> entry.isChanged() ? 0 : 1)
                .thenComparing(entry -> entry.path() == null ? "" : entry.path()));

        int changed = (int) files.stream().filter(FileReportEntry::isChanged).count();
        ScanReportSummary summary = ScanReportSummary.of(changed, files.size() - changed);

        return new ScanReport(
                ScanReport.SCHEMA_VERSION,
                ScanReport.GENERATOR,
                format(OffsetDateTime.now(clock).atZoneSameInstant(zone).toOffsetDateTime()),
                describe(scan),
                summary,
                files);
    }

    private ScanReportScan describe(Scan scan) {
        MonitoredDirectory dir = scan.monitoredDirectory();
        return new ScanReportScan(
                scan.id(),
                scan.scanTime() != null ? format(scan.scanTime().created()) : null,
                scan.status(),
                scan.isBaselineScan(),
                dir != null ? dir.id() : null,
                dir != null ? dir.path() : null,
                scan.notes() != null ? scan.notes().notes() : null);
    }

    private FileReportEntry unchangedEntry(ScanSummary summary) {
        File file = summary.file();
        return new FileReportEntry(
                file != null ? file.path() : null,
                file != null ? file.basename() : null,
                file != null ? file.directory() : null,
                FileIntegrityStatus.UNCHANGED,
                file != null ? file.size() : null,
                file != null ? format(file.mtime()) : null,
                null,
                HashValues.of(summary.checksum()),
                null,
                List.of());
    }

    private FileReportEntry changedEntry(ScanSummary current, Diff diff) {
        File file = current != null ? current.file() : null;
        ScanSummary baseline = diff.baseline();
        Checksum expected = baseline != null ? baseline.checksum() : null;
        Checksum actual = current != null ? current.checksum() : null;
        File baselineFile = baseline != null ? baseline.file() : null;

        List<Difference> differences = new ArrayList<>();
        if (expected != null && actual != null) {
            addIfDifferent(differences, ATTR_SHA256, expected.checksumSha256(), actual.checksumSha256());
            addIfDifferent(differences, ATTR_SHA3, expected.checksumSha3(), actual.checksumSha3());
            addIfDifferent(differences, ATTR_BLAKE2B, expected.checksumBlake2b(), actual.checksumBlake2b());
        }
        if (baselineFile != null && file != null) {
            if (baselineFile.size() != file.size()) {
                differences.add(new Difference(ATTR_SIZE, Long.toString(baselineFile.size()),
                        Long.toString(file.size())));
            }
            addIfDifferent(differences, ATTR_LAST_MODIFIED, format(baselineFile.mtime()), format(file.mtime()));
        }

        File shown = file != null ? file : baselineFile;
        return new FileReportEntry(
                shown != null ? shown.path() : null,
                shown != null ? shown.basename() : null,
                shown != null ? shown.directory() : null,
                FileIntegrityStatus.CHANGED,
                file != null ? file.size() : null,
                file != null ? format(file.mtime()) : null,
                HashValues.of(expected),
                HashValues.of(actual),
                diff.time() != null ? format(diff.time().created()) : null,
                differences);
    }

    private static void addIfDifferent(List<Difference> differences, String attribute, String expected,
            String actual) {
        if (!Objects.equals(expected, actual)) {
            differences.add(new Difference(attribute, expected, actual));
        }
    }

    private String format(Date date) {
        if (date == null) {
            return null;
        }
        return format(date.toInstant().atZone(zone).toOffsetDateTime());
    }

    private static String format(OffsetDateTime time) {
        return ISO.format(time.truncatedTo(ChronoUnit.SECONDS));
    }

    private static String pathOf(ScanSummary summary) {
        return summary != null && summary.file() != null ? summary.file().path() : null;
    }

    /**
     * Finds the diff belonging to a scan summary. A diff is matched by the id of
     * its integrity-fail summary first, then by file id, then by path. Each diff
     * is handed out once.
     */
    private static final class DiffIndex {
        private final Map<Long, Diff> bySummaryId = new HashMap<>();
        private final Map<Long, Diff> byFileId = new HashMap<>();
        private final Map<String, Diff> byPath = new HashMap<>();
        private final List<Diff> all = new ArrayList<>();
        private final Set<Diff> taken = Collections.newSetFromMap(new IdentityHashMap<>());

        DiffIndex(List<Diff> diffs) {
            for (Diff diff : diffs) {
                if (diff == null) {
                    continue;
                }
                all.add(diff);
                ScanSummary fail = diff.integrityFail();
                if (fail != null) {
                    bySummaryId.putIfAbsent(fail.id(), diff);
                    if (fail.file() != null) {
                        byFileId.putIfAbsent(fail.file().id(), diff);
                        if (fail.file().path() != null) {
                            byPath.putIfAbsent(fail.file().path(), diff);
                        }
                    }
                }
            }
        }

        Diff take(ScanSummary summary) {
            Diff diff = available(bySummaryId.get(summary.id()));
            if (diff == null && summary.file() != null) {
                diff = available(byFileId.get(summary.file().id()));
                if (diff == null && summary.file().path() != null) {
                    diff = available(byPath.get(summary.file().path()));
                }
            }
            if (diff != null) {
                taken.add(diff);
            }
            return diff;
        }

        private Diff available(Diff diff) {
            return diff != null && !taken.contains(diff) ? diff : null;
        }

        List<Diff> remaining() {
            return all.stream().filter(diff -> !taken.contains(diff)).toList();
        }
    }
}
