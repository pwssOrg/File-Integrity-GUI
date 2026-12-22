package org.pwss.export.format;

import java.io.IOException;
import java.io.Writer;
import java.util.Locale;
import org.pwss.export.ScanReportExporter;
import org.pwss.export.model.Difference;
import org.pwss.export.model.FileReportEntry;
import org.pwss.export.model.HashValues;
import org.pwss.export.model.ScanReport;
import org.pwss.export.model.ScanReportScan;
import org.pwss.export.model.ScanReportSummary;

/**
 * Writes a scan report as a single, self-contained HTML page: summary cards,
 * then a table of every file with its status. Changed files can be expanded
 * to show the expected and actual values of everything that differs.
 * <p>
 * The page needs no network access. A few lines of script add filtering and
 * search; without script every row is simply shown. All values from the scan
 * are HTML-escaped. Line endings are {@code \n} on every operating system.
 */
public final class HtmlScanReportExporter implements ScanReportExporter {

    private static final String CSS = """
            :root{--bg:#f6f7fb;--card:#fff;--text:#1d2330;--muted:#677089;--line:#e3e6ef;--accent:#2f6fe4;\
            --ok:#14866d;--ok-bg:#e3f5ef;--warn:#c2410c;--warn-bg:#fdeee6;--mono:ui-monospace,SFMono-Regular,\
            Menlo,Consolas,monospace}
            @media (prefers-color-scheme:dark){:root{--bg:#14161c;--card:#1d2029;--text:#e6e8ef;--muted:#9aa2b5;\
            --line:#2d313d;--accent:#5b9cf5;--ok:#3cc7a4;--ok-bg:#183a32;--warn:#f0a35e;--warn-bg:#3d2a1a}}
            *{box-sizing:border-box}
            body{margin:0;background:var(--bg);color:var(--text);font:14px/1.5 system-ui,-apple-system,\
            "Segoe UI",Roboto,sans-serif}
            main{max-width:1200px;margin:0 auto;padding:32px 24px 48px}
            header{background:linear-gradient(135deg,color-mix(in srgb,var(--accent) 22%,var(--card)),var(--card));\
            border:1px solid var(--line);border-radius:18px;padding:24px 28px;margin-bottom:20px}
            h1{margin:0 0 4px;font-size:24px}
            .muted{color:var(--muted)}
            .meta{display:flex;flex-wrap:wrap;gap:8px 24px;margin-top:12px;font-size:13px}
            .meta b{font-weight:600}
            .path{font-family:var(--mono);word-break:break-all}
            .cards{display:grid;grid-template-columns:repeat(auto-fit,minmax(180px,1fr));gap:14px;margin-bottom:20px}
            .card{background:var(--card);border:1px solid var(--line);border-radius:16px;padding:16px 18px}
            .card .n{font-size:28px;font-weight:700}
            .card.changed .n{color:var(--warn)}.card.unchanged .n{color:var(--ok)}
            .result{display:inline-block;margin-top:6px;padding:3px 12px;border-radius:999px;font-weight:600;\
            font-size:12px}
            .result.CHANGES_DETECTED{background:var(--warn-bg);color:var(--warn)}
            .result.NO_CHANGES{background:var(--ok-bg);color:var(--ok)}
            .toolbar{display:flex;flex-wrap:wrap;gap:8px;align-items:center;margin-bottom:12px}
            .toolbar button{border:1px solid var(--line);background:var(--card);color:var(--text);border-radius:999px;\
            padding:6px 14px;font:inherit;cursor:pointer}
            .toolbar button.on{background:var(--accent);border-color:var(--accent);color:#fff}
            .toolbar input{flex:1;min-width:200px;border:1px solid var(--line);background:var(--card);\
            color:var(--text);border-radius:10px;padding:7px 12px;font:inherit}
            table{width:100%;border-collapse:separate;border-spacing:0;background:var(--card);\
            border:1px solid var(--line);border-radius:16px;overflow:hidden}
            th{text-align:left;font-size:11px;letter-spacing:.06em;text-transform:uppercase;color:var(--muted);\
            padding:10px 14px;border-bottom:1px solid var(--line)}
            td{padding:10px 14px;border-bottom:1px solid var(--line);vertical-align:top}
            tr:last-child td{border-bottom:0}
            td.file{font-family:var(--mono);font-size:12.5px;word-break:break-all}
            td.num{white-space:nowrap;text-align:right}
            .pill{display:inline-block;padding:2px 10px;border-radius:999px;font-size:12px;font-weight:600;\
            white-space:nowrap}
            .pill.CHANGED{background:var(--warn-bg);color:var(--warn)}
            .pill.UNCHANGED{background:var(--ok-bg);color:var(--ok)}
            details summary{cursor:pointer;color:var(--accent);margin-top:4px;font-family:system-ui,sans-serif}
            .diff{margin:8px 0 2px;display:grid;grid-template-columns:max-content 1fr;gap:2px 12px;font-size:12px}
            .diff .k{color:var(--muted)}.diff .exp{color:var(--muted)}.diff .act{color:var(--warn)}
            .hash{font-size:11.5px;color:var(--muted)}
            footer{margin-top:24px;font-size:12px;color:var(--muted);text-align:center}
            """;

    private static final String SCRIPT = """
            (function(){var f='ALL',q='';var rows=[].slice.call(document.querySelectorAll('tbody tr'));
            function apply(){rows.forEach(function(r){var okS=f==='ALL'||r.dataset.status===f;
            var okQ=!q||r.dataset.path.indexOf(q)>=0;r.style.display=okS&&okQ?'':'none';});}
            [].forEach.call(document.querySelectorAll('[data-filter]'),function(b){b.addEventListener('click',
            function(){f=b.dataset.filter;[].forEach.call(document.querySelectorAll('[data-filter]'),
            function(o){o.classList.toggle('on',o===b);});apply();});});
            var s=document.getElementById('search');s.addEventListener('input',function(){
            q=s.value.toLowerCase();apply();});})();
            """;

    @Override
    public void write(ScanReport report, Writer out) throws IOException {
        StringBuilder html = new StringBuilder(4096 + report.files().size() * 512);
        ScanReportScan scan = report.scan();
        ScanReportSummary summary = report.summary();
        String directory = scan != null && scan.directoryPath() != null ? scan.directoryPath() : "Unknown directory";

        html.append("<!DOCTYPE html>\n<html lang=\"en\">\n<head>\n<meta charset=\"utf-8\">\n")
                .append("<meta name=\"viewport\" content=\"width=device-width,initial-scale=1\">\n")
                .append("<title>Scan report – ").append(esc(directory)).append("</title>\n")
                .append("<style>\n").append(CSS).append("</style>\n</head>\n<body>\n<main>\n");

        // Header
        html.append("<header>\n<h1>Scan report</h1>\n")
                .append("<div class=\"path\">").append(esc(directory)).append("</div>\n")
                .append("<div class=\"meta muted\">");
        if (scan != null) {
            meta(html, "Scan", "#" + scan.id());
            meta(html, "Scanned", orDash(scan.scanTime()));
            meta(html, "Status", orDash(scan.status()));
            meta(html, "Type", scan.baselineScan() ? "Baseline" : "Integrity check");
        }
        meta(html, "Exported", orDash(report.generatedAt()));
        html.append("</div>\n");
        if (scan != null && scan.notes() != null && !scan.notes().isBlank()) {
            html.append("<p class=\"muted\">").append(esc(scan.notes())).append("</p>\n");
        }
        html.append("</header>\n");

        // Summary
        html.append("<section class=\"cards\">\n");
        card(html, "", "Files scanned", summary.totalFiles());
        card(html, "changed", "Changed", summary.changedFiles());
        card(html, "unchanged", "Unchanged", summary.unchangedFiles());
        html.append("<div class=\"card\"><div class=\"muted\">Result</div><span class=\"result ")
                .append(esc(summary.result())).append("\">")
                .append(ScanReportSummary.CHANGES_DETECTED.equals(summary.result()) ? "Changes detected"
                        : "No changes")
                .append("</span></div>\n</section>\n");

        // Toolbar
        html.append("<div class=\"toolbar\">\n")
                .append("<button class=\"on\" data-filter=\"ALL\">All (").append(summary.totalFiles())
                .append(")</button>\n")
                .append("<button data-filter=\"CHANGED\">Changed (").append(summary.changedFiles())
                .append(")</button>\n")
                .append("<button data-filter=\"UNCHANGED\">Unchanged (").append(summary.unchangedFiles())
                .append(")</button>\n")
                .append("<input id=\"search\" type=\"search\" placeholder=\"Filter by path…\" ")
                .append("aria-label=\"Filter by path\">\n</div>\n");

        // Files
        html.append("<table>\n<thead><tr><th>Status</th><th>File</th><th>Size</th><th>Last modified</th>")
                .append("</tr></thead>\n<tbody>\n");
        for (FileReportEntry file : report.files()) {
            row(html, file);
        }
        if (report.files().isEmpty()) {
            html.append("<tr data-status=\"NONE\" data-path=\"\"><td colspan=\"4\" class=\"muted\">")
                    .append("This scan recorded no files.</td></tr>\n");
        }
        html.append("</tbody>\n</table>\n")
                .append("<footer>Generated by ").append(esc(report.generator()))
                .append(" · report format ").append(esc(report.schemaVersion())).append("</footer>\n")
                .append("</main>\n<script>\n").append(SCRIPT).append("</script>\n</body>\n</html>\n");

        out.write(html.toString());
        out.flush();
    }

    private static void row(StringBuilder html, FileReportEntry file) {
        String path = file.path() != null ? file.path() : "";
        html.append("<tr data-status=\"").append(file.status().name()).append("\" data-path=\"")
                .append(esc(path.toLowerCase(Locale.ROOT))).append("\">")
                .append("<td><span class=\"pill ").append(file.status().name()).append("\">")
                .append(esc(file.status().label())).append("</span></td>")
                .append("<td class=\"file\">").append(esc(path));

        if (file.isChanged()) {
            html.append("<details><summary>")
                    .append(file.differences().isEmpty() ? "Details"
                            : file.differences().size() + (file.differences().size() == 1 ? " difference"
                                    : " differences"))
                    .append("</summary><div class=\"diff\">");
            if (file.changeDetectedAt() != null) {
                html.append("<span class=\"k\">detected</span><span>").append(esc(file.changeDetectedAt()))
                        .append("</span>");
            }
            for (Difference difference : file.differences()) {
                html.append("<span class=\"k\">").append(esc(difference.attribute())).append("</span><span>")
                        .append("<span class=\"exp\">expected ").append(esc(orDash(difference.expected())))
                        .append("</span><br><span class=\"act\">actual&nbsp;&nbsp; ")
                        .append(esc(orDash(difference.actual()))).append("</span></span>");
            }
            html.append("</div></details>");
        } else if (file.actualHashes() != null) {
            HashValues hashes = file.actualHashes();
            html.append("<div class=\"hash\">sha256 ").append(esc(orDash(hashes.sha256()))).append("</div>");
        }
        html.append("</td><td class=\"num\">")
                .append(file.sizeBytes() != null ? esc(humanSize(file.sizeBytes())) : "–")
                .append("</td><td class=\"num muted\">").append(esc(orDash(file.lastModified())))
                .append("</td></tr>\n");
    }

    private static void meta(StringBuilder html, String key, String value) {
        html.append("<span><b>").append(esc(key)).append("</b> ").append(esc(value)).append("</span>");
    }

    private static void card(StringBuilder html, String cssClass, String label, int value) {
        html.append("<div class=\"card ").append(cssClass).append("\"><div class=\"muted\">").append(esc(label))
                .append("</div><div class=\"n\">").append(value).append("</div></div>\n");
    }

    /**
     * Formats a size in bytes with a binary unit, for example "1.5 MiB".
     *
     * @param bytes the size
     * @return the formatted size
     */
    static String humanSize(long bytes) {
        if (bytes < 1024) {
            return bytes + " B";
        }
        String[] units = { "KiB", "MiB", "GiB", "TiB" };
        double value = bytes;
        int unit = -1;
        while (value >= 1024 && unit < units.length - 1) {
            value /= 1024;
            unit++;
        }
        return String.format(Locale.ROOT, "%.1f %s", value, units[unit]);
    }

    private static String orDash(String value) {
        return value == null || value.isEmpty() ? "–" : value;
    }

    /**
     * Escapes text for use in HTML element content and quoted attributes.
     *
     * @param text the text, may be null
     * @return the escaped text
     */
    static String esc(String text) {
        if (text == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder(text.length() + 16);
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            switch (c) {
                case '&' -> sb.append("&amp;");
                case '<' -> sb.append("&lt;");
                case '>' -> sb.append("&gt;");
                case '"' -> sb.append("&quot;");
                case '\'' -> sb.append("&#39;");
                default -> sb.append(c);
            }
        }
        return sb.toString();
    }
}
