package org.pwss.export;

import java.io.IOException;
import java.io.StringWriter;
import java.io.UncheckedIOException;
import java.io.Writer;
import org.pwss.export.model.ScanReport;

/**
 * Writes a {@link ScanReport} in one file format.
 * <p>
 * To add a format, implement this interface and add a constant to
 * {@link ExportFormat} that creates the implementation. Nothing else has to
 * change: the export dialog lists every constant, and {@link ScanReportWriter}
 * takes care of paths, encoding and error handling.
 * <p>
 * Implementations write characters only; the caller decides the encoding
 * (always UTF-8 in this application). They must not close the writer, and
 * must write the same output on every operating system, so they use fixed
 * line endings instead of {@link System#lineSeparator()}.
 */
public interface ScanReportExporter {

    /**
     * Writes the report.
     *
     * @param report the report to write
     * @param out    where to write it; not closed by this method
     * @throws IOException if writing fails
     */
    void write(ScanReport report, Writer out) throws IOException;

    /**
     * Writes the report to a string, mainly for tests and previews.
     *
     * @param report the report to write
     * @return the formatted report
     */
    default String writeToString(ScanReport report) {
        StringWriter out = new StringWriter();
        try {
            write(report, out);
        } catch (IOException e) {
            // A StringWriter does not fail
            throw new UncheckedIOException(e);
        }
        return out.toString();
    }
}
