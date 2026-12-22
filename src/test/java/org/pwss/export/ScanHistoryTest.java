package org.pwss.export;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.pwss.export.ScanFixtures.ZONE;
import static org.pwss.export.ScanFixtures.directory;
import static org.pwss.export.ScanFixtures.scan;

import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.pwss.model.entity.MonitoredDirectory;
import org.pwss.model.entity.Scan;

class ScanHistoryTest {

    private static final MonitoredDirectory MINE = directory(1, "/mine");
    private static final MonitoredDirectory OTHER = directory(2, "/other");

    /**
     * A fake backend holding scans newest first, recording each window asked for.
     */
    private static final class FakeBackend implements ScanHistory.ScanSource {
        final List<Scan> scans = new ArrayList<>();
        final List<Integer> requests = new ArrayList<>();

        @Override
        public List<Scan> mostRecent(int count) {
            requests.add(count);
            return List.copyOf(scans.subList(0, Math.min(count, scans.size())));
        }
    }

    /**
     * Adds {@code count} scans, one per hour going back from 2026-12-11, newest
     * first, alternating directories as given by {@code mineEvery}.
     */
    private static FakeBackend backend(int count, int mineEvery) {
        FakeBackend backend = new FakeBackend();
        Instant start = Instant.parse("2026-12-11T12:00:00Z");
        for (int i = 0; i < count; i++) {
            MonitoredDirectory dir = i % mineEvery == 0 ? MINE : OTHER;
            backend.scans.add(scan(count - i, start.minus(i, ChronoUnit.HOURS).toString(), dir, false));
        }
        return backend;
    }

    @Test
    void returnsNewestScansOfTheDirectoryOnly() throws Exception {
        FakeBackend backend = backend(50, 2);

        ScanHistory.Result result = new ScanHistory(backend).mostRecent(MINE.id(), 10);

        assertEquals(10, result.scans().size());
        assertTrue(result.complete());
        assertTrue(result.scans().stream().allMatch(s -> s.monitoredDirectory().id() == MINE.id()));
        assertEquals(50, result.scans().get(0).id(), "newest first");
        assertEquals(List.of(100), backend.requests, "one request is enough");
    }

    @Test
    void widensTheWindowWhenOtherDirectoriesDominate() throws Exception {
        FakeBackend backend = backend(2000, 150); // 14 of mine in 2000 scans

        ScanHistory.Result result = new ScanHistory(backend).mostRecent(MINE.id(), 10);

        assertEquals(10, result.scans().size());
        assertTrue(result.complete());
        assertEquals(List.of(100, 400, 1600), backend.requests);
    }

    @Test
    void returnsFewerWhenTheDirectoryHasFewerScans() throws Exception {
        FakeBackend backend = backend(30, 10);

        ScanHistory.Result result = new ScanHistory(backend).mostRecent(MINE.id(), 10);

        assertEquals(3, result.scans().size());
        assertTrue(result.complete(), "the backend had no more scans");
    }

    @Test
    void stopsAtTheMaximumWindowAndSaysSo() throws Exception {
        FakeBackend backend = backend(ScanHistory.MAX_WINDOW + 10, Integer.MAX_VALUE);
        backend.scans.set(0, scan(999_999, "2026-12-11T13:00:00Z", MINE, false));

        ScanHistory.Result result = new ScanHistory(backend).mostRecent(MINE.id(), 10);

        assertEquals(1, result.scans().size());
        assertFalse(result.complete());
        assertEquals(ScanHistory.MAX_WINDOW, backend.requests.get(backend.requests.size() - 1));
    }

    @Test
    void findsScansInDateRangeIncludingBothDays() throws Exception {
        FakeBackend backend = backend(24 * 10, 1); // ten days, one scan per hour

        ScanHistory.Result result = new ScanHistory(backend)
                .between(MINE.id(), LocalDate.of(2026, 12, 5), LocalDate.of(2026, 12, 6), ZONE);

        assertEquals(48, result.scans().size(), "every hour of both days");
        assertTrue(result.complete());
        assertTrue(result.scans().get(0).scanTime().created().toInstant()
                .isBefore(Instant.parse("2026-12-07T00:00:00Z")));
        assertTrue(!result.scans().get(47).scanTime().created().toInstant()
                .isBefore(Instant.parse("2026-12-05T00:00:00Z")));
    }

    @Test
    void stopsWideningOnceTheRangeStartIsReached() throws Exception {
        FakeBackend backend = backend(5000, 1);

        new ScanHistory(backend).between(MINE.id(), LocalDate.of(2026, 12, 9), LocalDate.of(2026, 12, 11), ZONE);

        assertEquals(List.of(100), backend.requests, "100 hourly scans already reach back past the start");
    }

    @Test
    void emptyBackendGivesEmptyCompleteResult() throws Exception {
        ScanHistory.Result result = new ScanHistory(count -> List.of()).mostRecent(1, 10);

        assertTrue(result.scans().isEmpty());
        assertTrue(result.complete());
    }
}
