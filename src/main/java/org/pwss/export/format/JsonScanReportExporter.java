package org.pwss.export.format;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.core.util.DefaultIndenter;
import com.fasterxml.jackson.core.util.DefaultPrettyPrinter;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.ObjectWriter;
import java.io.IOException;
import java.io.Writer;
import org.pwss.export.ScanReportExporter;
import org.pwss.export.model.ScanReport;

/**
 * Writes a scan report as indented JSON.
 * <p>
 * The layout follows the {@link ScanReport} records one to one. Indentation
 * uses two spaces and {@code \n} line endings on every operating system, so
 * the same scan always gives the same file.
 */
public final class JsonScanReportExporter implements ScanReportExporter {

    private final ObjectWriter writer;

    /**
     * Creates the exporter.
     */
    public JsonScanReportExporter() {
        ObjectMapper mapper = new ObjectMapper();
        // The caller owns the writer
        mapper.getFactory().disable(JsonGenerator.Feature.AUTO_CLOSE_TARGET);

        DefaultIndenter indenter = new DefaultIndenter("  ", "\n");
        DefaultPrettyPrinter printer = new DefaultPrettyPrinter();
        printer.indentObjectsWith(indenter);
        printer.indentArraysWith(indenter);
        this.writer = mapper.writer(printer);
    }

    @Override
    public void write(ScanReport report, Writer out) throws IOException {
        writer.writeValue(out, report);
        out.write('\n');
        out.flush();
    }
}
