package org.pwss.model.table;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import javax.swing.table.AbstractTableModel;
import org.pwss.model.entity.Scan;

/**
 * Table model listing the scans that can be exported, with the number of
 * changed files filled in as it arrives.
 */
public class ExportScanTableModel extends AbstractTableModel {

    /**
     * Shown while the number of changed files is being fetched.
     */
    public static final String LOADING = "…";

    /**
     * Shown when the number of changed files is not available.
     */
    public static final String UNKNOWN = "–";

    /**
     * The column names. "Status" is rendered as a badge by the table style.
     */
    public static final String[] columns = { "Scan time", "Type", "Status", "Changed files", "Scan ID" };

    private final List<Scan> scans;
    private final Map<Long, String> changedCounts = new HashMap<>();

    /**
     * @param scans the scans to list, in display order
     */
    public ExportScanTableModel(List<Scan> scans) {
        this.scans = new ArrayList<>(scans);
    }

    @Override
    public int getRowCount() {
        return scans.size();
    }

    @Override
    public int getColumnCount() {
        return columns.length;
    }

    @Override
    public String getColumnName(int column) {
        return columns[column];
    }

    @Override
    public Object getValueAt(int rowIndex, int columnIndex) {
        Scan scan = scans.get(rowIndex);
        return switch (columnIndex) {
            case 0 -> scan.scanTime() != null ? scan.scanTime().created() : null;
            case 1 -> scan.isBaselineScan() ? "Baseline" : "Integrity check";
            case 2 -> scan.status();
            case 3 -> scan.isBaselineScan() ? UNKNOWN : changedCounts.getOrDefault(scan.id(), LOADING);
            case 4 -> "#" + scan.id();
            default -> null;
        };
    }

    /**
     * Records the number of changed files of a scan and repaints its row.
     *
     * @param scanId the scan
     * @param count  the number of changed files, or null if unknown
     */
    public void setChangedCount(long scanId, Integer count) {
        changedCounts.put(scanId, count != null ? Integer.toString(count) : UNKNOWN);
        for (int row = 0; row < scans.size(); row++) {
            if (scans.get(row).id() == scanId) {
                fireTableCellUpdated(row, 3);
            }
        }
    }

    /**
     * @return the scans, in display order
     */
    public List<Scan> getScans() {
        return List.copyOf(scans);
    }

    /**
     * Returns the scan at the specified row.
     *
     * @param rowIndex the model row
     * @return the scan, or empty if the row is out of range
     */
    public Optional<Scan> getScanAt(int rowIndex) {
        if (rowIndex >= 0 && rowIndex < scans.size()) {
            return Optional.of(scans.get(rowIndex));
        }
        return Optional.empty();
    }
}
