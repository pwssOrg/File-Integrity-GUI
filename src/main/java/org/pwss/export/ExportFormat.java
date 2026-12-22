package org.pwss.export;

import java.util.Locale;
import java.util.function.Supplier;
import org.pwss.export.format.CsvScanReportExporter;
import org.pwss.export.format.HtmlScanReportExporter;
import org.pwss.export.format.JsonScanReportExporter;

/**
 * The file formats a scan can be exported to.
 * <p>
 * Each constant knows its file extension and creates its own
 * {@link ScanReportExporter}, so adding a format means adding one constant
 * and one exporter class.
 */
public enum ExportFormat {

    /**
     * Structured JSON with the full report: the primary format, meant for
     * automated processing and integrations.
     */
    JSON("JSON", "json", "Structured data for integrations and automated processing.",
            JsonScanReportExporter::new),

    /**
     * One row per file, for spreadsheets.
     */
    CSV("CSV", "csv", "One row per file, ready for Excel, Numbers or LibreOffice.",
            CsvScanReportExporter::new),

    /**
     * A self-contained web page, for reading and sharing.
     */
    HTML("HTML", "html", "A readable report that opens in any web browser.",
            HtmlScanReportExporter::new);

    private final String displayName;
    private final String extension;
    private final String description;
    private final Supplier<ScanReportExporter> factory;

    ExportFormat(String displayName, String extension, String description, Supplier<ScanReportExporter> factory) {
        this.displayName = displayName;
        this.extension = extension;
        this.description = description;
        this.factory = factory;
    }

    /**
     * @return the name shown to the user, for example "JSON"
     */
    public String displayName() {
        return displayName;
    }

    /**
     * @return the file extension without the dot, in lower case
     */
    public String extension() {
        return extension;
    }

    /**
     * @return a one-line description shown to the user
     */
    public String description() {
        return description;
    }

    /**
     * @return a new exporter for this format
     */
    public ScanReportExporter newExporter() {
        return factory.get();
    }

    /**
     * Tells whether a file name ends with this format's extension, ignoring case.
     *
     * @param fileName the file name
     * @return true if the extension matches
     */
    public boolean matches(String fileName) {
        return fileName != null && fileName.toLowerCase(Locale.ROOT).endsWith("." + extension);
    }
}
