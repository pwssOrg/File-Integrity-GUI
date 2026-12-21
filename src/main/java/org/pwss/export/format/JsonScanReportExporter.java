package org.pwss.export.format;


import java.io.IOException;
import java.io.Writer;
import org.pwss.export.ScanReportExporter;
import org.pwss.export.model.ScanReport;
import tools.jackson.core.StreamWriteFeature;
import tools.jackson.core.util.DefaultIndenter;
import tools.jackson.core.util.DefaultPrettyPrinter;
import tools.jackson.databind.ObjectWriter;
import tools.jackson.databind.json.JsonMapper;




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
        // The caller owns the writer
        JsonMapper mapper = JsonMapper.builder()
                .disable(StreamWriteFeature.AUTO_CLOSE_TARGET)
                .build();

        DefaultIndenter indenter = new DefaultIndenter("  ", "\n");
        DefaultPrettyPrinter printer = new DefaultPrettyPrinter();
        printer.indentObjectsWith(indenter);
        printer.indentArraysWith(indenter);

        this.writer = mapper.writer().with(printer);
    }

    @Override
    public void write(ScanReport report, Writer out) throws IOException {
        writer.writeValue(out, report);
        out.write('\n');
        out.flush();
    }
}
