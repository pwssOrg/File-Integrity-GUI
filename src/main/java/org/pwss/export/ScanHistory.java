package org.pwss.export;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Objects;
import org.pwss.model.entity.Scan;

/**
 * Finds the scans of one monitored directory.
 * <p>
 * The backend can only list the newest scans of all directories together
 * ({@code POST /api/scan/most-recent}, newest first). This class asks for a
 * window of the newest scans, keeps those of the wanted directory and, when
 * that is not enough, asks again with a larger window, up to
 * {@link #MAX_WINDOW} scans. A {@link Result} says whether the search covered
 * every scan it needed, so the UI can tell the user when older scans may be
 * missing.
 */
public final class ScanHistory {

    /**
     * Fetches the newest scans of all directories, newest first.
     */
    @FunctionalInterface
    public interface ScanSource {
        /**
         * @param count the number of scans to fetch
         * @return at most {@code count} scans, newest first
         * @throws Exception if the scans cannot be fetched
         */
        List<Scan> mostRecent(int count) throws Exception;
    }

    /**
     * The scans found.
     *
     * @param scans    the matching scans, newest first
     * @param complete false if the search stopped at {@link #MAX_WINDOW} scans
     *                 and older matching scans may exist
     */
    public record Result(List<Scan> scans, boolean complete) {
        public Result {
            scans = List.copyOf(scans);
        }
    }

    /**
     * The size of the first window.
     */
    static final int FIRST_WINDOW = 100;

    /**
     * The largest window requested.
     */
    public static final int MAX_WINDOW = 25_600;

    private static final Comparator<Scan> NEWEST_FIRST = Comparator
            .comparing((Scan scan) -> createdAt(scan), Comparator.nullsLast(Comparator.reverseOrder()))
            .thenComparing(Scan::id, Comparator.reverseOrder());

    private final ScanSource source;

    /**
     * @param source where the scans come from
     */
    public ScanHistory(ScanSource source) {
        this.source = Objects.requireNonNull(source, "source");
    }

    /**
     * Finds the newest scans of a directory.
     *
     * @param directoryId the monitored directory
     * @param limit       the number of scans wanted
     * @return up to {@code limit} scans, newest first
     * @throws Exception if the scans cannot be fetched
     */
    public Result mostRecent(long directoryId, int limit) throws Exception {
        int window = FIRST_WINDOW;
        while (true) {
            List<Scan> page = source.mostRecent(window);
            List<Scan> matching = page.stream()
                    .filter(scan -> belongsTo(scan, directoryId))
                    .sorted(NEWEST_FIRST)
                    .toList();
            boolean exhausted = page.size() < window;
            if (matching.size() >= limit || exhausted) {
                return new Result(matching.subList(0, Math.min(limit, matching.size())), true);
            }
            if (window >= MAX_WINDOW) {
                return new Result(matching, false);
            }
            window = Math.min(window * 4, MAX_WINDOW);
        }
    }

    /**
     * Finds the scans of a directory that ran between two days, both included.
     *
     * @param directoryId the monitored directory
     * @param from        the first day, or null for no lower bound
     * @param to          the last day, or null for no upper bound
     * @param zone        the zone the days are in
     * @return the scans, newest first
     * @throws Exception if the scans cannot be fetched
     */
    public Result between(long directoryId, LocalDate from, LocalDate to, ZoneId zone) throws Exception {
        Date start = from != null ? Date.from(from.atStartOfDay(zone).toInstant()) : null;
        Date end = to != null ? Date.from(to.plusDays(1).atStartOfDay(zone).toInstant()) : null;

        int window = FIRST_WINDOW;
        while (true) {
            List<Scan> page = source.mostRecent(window);
            List<Scan> matching = page.stream()
                    .filter(scan -> belongsTo(scan, directoryId))
                    .filter(scan -> within(scan, start, end))
                    .sorted(NEWEST_FIRST)
                    .toList();
            boolean exhausted = page.size() < window;
            if (exhausted || reachedBefore(page, start)) {
                return new Result(matching, true);
            }
            if (window >= MAX_WINDOW) {
                return new Result(matching, false);
            }
            window = Math.min(window * 4, MAX_WINDOW);
        }
    }

    private static boolean belongsTo(Scan scan, long directoryId) {
        return scan != null && scan.monitoredDirectory() != null && scan.monitoredDirectory().id() == directoryId;
    }

    private static boolean within(Scan scan, Date start, Date end) {
        Date created = createdAt(scan);
        if (created == null) {
            return false;
        }
        return (start == null || !created.before(start)) && (end == null || created.before(end));
    }

    /**
     * Whether the window already reaches back past the start of the range, so a
     * larger window cannot add matching scans.
     */
    private static boolean reachedBefore(List<Scan> page, Date start) {
        if (start == null) {
            return false;
        }
        return page.stream()
                .map(ScanHistory::createdAt)
                .filter(Objects::nonNull)
                .anyMatch(created -> created.before(start));
    }

    private static Date createdAt(Scan scan) {
        return scan != null && scan.scanTime() != null ? scan.scanTime().created() : null;
    }
}
