package org.pwss.controller;

import java.awt.Component;
import java.awt.Desktop;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.Window;
import java.awt.event.KeyEvent;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Date;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Function;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.WindowConstants;
import javax.swing.filechooser.FileNameExtensionFilter;
import org.pwss.export.ExportFileNames;
import org.pwss.export.ExportFormat;
import org.pwss.export.ScanHistory;
import org.pwss.model.entity.MonitoredDirectory;
import org.pwss.model.entity.Scan;
import org.pwss.model.table.ExportScanTableModel;
import org.pwss.service.ScanExportService;
import org.pwss.service.ScanExportService.ExportResult;
import org.pwss.util.StringConstants;
import org.pwss.view.screen.ExportScanScreen;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Controller of the "Export scan results" dialog, opened from the context
 * menu of a monitored directory.
 * <p>
 * The dialog lists the {@value StringConstants#EXPORT_RECENT_COUNT} newest
 * scans of the directory, or the scans in a date range, and exports the
 * selected one in the chosen {@link ExportFormat}. Backend calls and file
 * writing run on background threads, so the dialog stays responsive.
 * <p>
 * If the session expires while the dialog is open, the dialog closes without
 * an error message, so it does not cover the login screen the user is sent to.
 */
public class ExportScanController extends BaseController<ExportScanScreen> {

    private static final Logger log = LoggerFactory.getLogger(ExportScanController.class);

    /**
     * Number of days the date range reaches back by default.
     */
    private static final int DEFAULT_RANGE_DAYS = 30;

    private ScanExportService exportService;

    private MonitoredDirectory directory;
    private JDialog dialog;
    private ExportFormat format = ExportFormat.JSON;
    private Path destination;
    private boolean destinationChosenByUser;

    /**
     * Increased on every scan search and when the dialog closes, so results
     * of an outdated search are dropped.
     */
    private int loadGeneration;

    /**
     * Constructs the controller.
     *
     * @param screen the dialog content
     */
    public ExportScanController(ExportScanScreen screen) {
        super(screen);
        this.exportService = new ScanExportService();
    }

    /**
     * Shows the dialog for a directory and waits until it is closed.
     *
     * @param parent    a component of the window to open the dialog over
     * @param directory the monitored directory whose scans are offered
     */
    public void showDialog(Component parent, MonitoredDirectory directory) {
        this.directory = directory;
        Window owner = parent instanceof Window window ? window : SwingUtilities.getWindowAncestor(parent);
        dialog = new JDialog(owner, StringConstants.EXPORT_TITLE, Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        dialog.setContentPane(screen.getRootPanel());
        dialog.getRootPane().registerKeyboardAction(e -> closeDialog(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);
        dialog.setResizable(true);

        onShow();

        dialog.pack();
        Dimension size = dialog.getSize();
        dialog.setMinimumSize(new Dimension(Math.min(size.width, 640), Math.min(size.height, 560)));
        dialog.setLocationRelativeTo(owner);
        dialog.setVisible(true); // blocks until the dialog is closed

        loadGeneration++;
        dialog = null;
    }

    @Override
    public void onShow() {
        super.onShow();
        // Start every time from a clean form
        destination = null;
        destinationChosenByUser = false;
        screen.getDirectoryLabel().setText(directory.path());
        screen.getDirectoryLabel().setToolTipText(directory.path());
        screen.getRecentToggle().setSelected(true);
        screen.showRangeMode(false);
        LocalDate today = LocalDate.now();
        setDate(screen.getFromSpinner(), today.minusDays(DEFAULT_RANGE_DAYS));
        setDate(screen.getToSpinner(), today);
        screen.getStatusLabel().setText(" ");
        selectFormat(ExportFormat.JSON);
        loadRecentScans();
    }

    @Override
    void initListeners() {
        screen.getRecentToggle().addActionListener(e -> {
            screen.showRangeMode(false);
            loadRecentScans();
        });
        screen.getRangeToggle().addActionListener(e -> {
            screen.showRangeMode(true);
            loadScansInRange();
        });
        screen.getFindButton().addActionListener(e -> loadScansInRange());

        screen.getScanTable().getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                suggestDestination();
                refreshView();
            }
        });

        screen.getFormatButtons().forEach((fmt, button) -> button.addActionListener(e -> selectFormat(fmt)));
        screen.getBrowseButton().addActionListener(e -> chooseDestination());
        screen.getCancelButton().addActionListener(e -> closeDialog());
        screen.getExportButton().addActionListener(e -> exportSelectedScan());
    }

    @Override
    void refreshView() {
        screen.getPathLabel().setText(destination != null ? destination.toString()
                : StringConstants.EXPORT_SELECT_DESTINATION);
        screen.getPathLabel().setToolTipText(destination != null ? destination.toString() : null);
        screen.getExportButton().setEnabled(selectedScan().isPresent() && destination != null);
    }

    // ------------------------------------------------------------------
    // Finding scans
    // ------------------------------------------------------------------

    private void loadRecentScans() {
        int limit = StringConstants.EXPORT_RECENT_COUNT;
        loadScans(() -> service().recentScans(directory, limit), result -> {
            if (result.scans().isEmpty()) {
                return StringConstants.EXPORT_NO_SCANS;
            }
            return result.scans().size() >= limit
                    ? String.format(StringConstants.EXPORT_SHOWING_RECENT, result.scans().size())
                    : String.format(StringConstants.EXPORT_SHOWING_RECENT_FEWER, result.scans().size());
        });
    }

    private void loadScansInRange() {
        ZoneId zone = ZoneId.systemDefault();
        LocalDate from = getDate(screen.getFromSpinner(), zone);
        LocalDate to = getDate(screen.getToSpinner(), zone);
        if (from.isAfter(to)) {
            screen.getResultLabel().setText(StringConstants.EXPORT_INVALID_RANGE);
            showScans(List.of());
            return;
        }
        loadScans(() -> service().scansBetween(directory, from, to), result -> result.scans().isEmpty()
                ? String.format(StringConstants.EXPORT_NO_SCANS_IN_RANGE, from, to)
                : String.format(StringConstants.EXPORT_SHOWING_RANGE, result.scans().size(), from, to));
    }

    /**
     * Runs a scan search in the background and shows its result.
     *
     * @param query    the search
     * @param describe turns the result into the text shown above the table
     */
    private void loadScans(Callable<ScanHistory.Result> query, Function<ScanHistory.Result, String> describe) {
        int generation = ++loadGeneration;
        screen.setLoading(true);
        screen.getResultLabel().setText(StringConstants.EXPORT_LOADING_SCANS);
        showScans(List.of());

        new SwingWorker<ScanHistory.Result, Void>() {
            @Override
            protected ScanHistory.Result doInBackground() throws Exception {
                return query.call();
            }

            @Override
            protected void done() {
                if (generation != loadGeneration) {
                    return;
                }
                screen.setLoading(false);
                try {
                    ScanHistory.Result result = get();
                    String text = describe.apply(result);
                    if (!result.complete()) {
                        text += String.format(StringConstants.EXPORT_INCOMPLETE_SUFFIX, ScanHistory.MAX_WINDOW);
                    }
                    screen.getResultLabel().setText(text);
                    showScans(result.scans());
                    loadChangedCounts(generation, result.scans());
                } catch (ExecutionException e) {
                    Throwable cause = e.getCause() != null ? e.getCause() : e;
                    log.error("Error loading scans for directory {}: {}", directory.path(), cause.getMessage());
                    if (isHandledByLoginRedirect(e)) {
                        closeDialog();
                        return;
                    }
                    screen.getResultLabel().setText(StringConstants.EXPORT_LOAD_ERROR_PREFIX + cause.getMessage());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }.execute();
    }

    /**
     * Fetches the number of changed files of each listed scan, one after the
     * other, and fills them into the table as they arrive.
     */
    private void loadChangedCounts(int generation, List<Scan> scans) {
        List<Scan> checks = scans.stream().filter(scan -> !scan.isBaselineScan()).toList();
        if (checks.isEmpty()) {
            return;
        }
        new SwingWorker<Void, Object[]>() {
            @Override
            protected Void doInBackground() {
                for (Scan scan : checks) {
                    if (generation != loadGeneration || isCancelled()) {
                        break;
                    }
                    Integer count;
                    try {
                        count = service().changedFileCount(scan);
                    } catch (Exception e) {
                        log.debug("Could not count changed files of scan {}: {}", scan.id(), e.getMessage());
                        count = null;
                    }
                    publish(new Object[] { scan.id(), count });
                }
                return null;
            }

            @Override
            protected void process(List<Object[]> chunks) {
                if (generation != loadGeneration
                        || !(screen.getScanTable().getModel() instanceof ExportScanTableModel model)) {
                    return;
                }
                for (Object[] chunk : chunks) {
                    model.setChangedCount((Long) chunk[0], (Integer) chunk[1]);
                }
            }
        }.execute();
    }

    private void showScans(List<Scan> scans) {
        JTable table = screen.getScanTable();
        table.setModel(new ExportScanTableModel(scans));
        screen.applyScanColumnWidths();
        if (!scans.isEmpty()) {
            table.setRowSelectionInterval(0, 0);
        }
        suggestDestination();
        refreshView();
    }

    private Optional<Scan> selectedScan() {
        JTable table = screen.getScanTable();
        int viewRow = table.getSelectedRow();
        if (viewRow < 0 || !(table.getModel() instanceof ExportScanTableModel model)) {
            return Optional.empty();
        }
        return model.getScanAt(table.convertRowIndexToModel(viewRow));
    }

    // ------------------------------------------------------------------
    // Format and destination
    // ------------------------------------------------------------------

    private void selectFormat(ExportFormat selected) {
        format = selected;
        screen.getFormatButtons().get(selected).setSelected(true);
        screen.getFormatDescription().setText(selected.description());
        if (destination != null && destinationChosenByUser) {
            destination = ExportFileNames.withExtension(destination, selected);
        } else {
            suggestDestination();
        }
        refreshView();
    }

    /**
     * Proposes a file in the default folder named after the selected scan,
     * unless the user picked a file already.
     */
    private void suggestDestination() {
        if (destinationChosenByUser) {
            return;
        }
        destination = selectedScan()
                .map(scan -> ExportFileNames.defaultFolder()
                        .resolve(ExportFileNames.suggest(scan, format, ZoneId.systemDefault()))
                        .toAbsolutePath())
                .orElse(null);
    }

    private void chooseDestination() {
        Path start = destination != null ? destination : ExportFileNames.defaultFolder();
        JFileChooser chooser = new JFileChooser(start.getParent() != null ? start.getParent().toFile() : null);
        chooser.setDialogTitle(String.format(StringConstants.EXPORT_CHOOSER_TITLE, format.displayName()));
        chooser.setFileFilter(new FileNameExtensionFilter(
                format.displayName() + " (*." + format.extension() + ")", format.extension()));
        if (destination != null) {
            chooser.setSelectedFile(destination.toFile());
        }
        if (chooser.showSaveDialog(screen.getRootPanel()) == JFileChooser.APPROVE_OPTION
                && chooser.getSelectedFile() != null) {
            destination = ExportFileNames.withExtension(chooser.getSelectedFile().toPath().toAbsolutePath(), format);
            destinationChosenByUser = true;
            refreshView();
        }
    }

    // ------------------------------------------------------------------
    // Export
    // ------------------------------------------------------------------

    private void exportSelectedScan() {
        Optional<Scan> scan = selectedScan();
        if (scan.isEmpty()) {
            screen.showWarning(StringConstants.EXPORT_SELECT_SCAN);
            return;
        }
        if (destination == null) {
            screen.showWarning(StringConstants.EXPORT_SELECT_DESTINATION);
            return;
        }
        Path target = destination;
        ExportFormat exportFormat = format;
        if (Files.exists(target)) {
            int answer = JOptionPane.showConfirmDialog(screen.getRootPanel(),
                    String.format(StringConstants.EXPORT_OVERWRITE_CONFIRM, target.getFileName()),
                    StringConstants.EXPORT_TITLE, JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (answer != JOptionPane.YES_OPTION) {
                return;
            }
        }
        boolean openAfter = screen.getOpenAfterExportCheckBox().isSelected();
        setExporting(true);

        new SwingWorker<ExportResult, Void>() {
            @Override
            protected ExportResult doInBackground() throws Exception {
                return service().export(scan.get(), exportFormat, target);
            }

            @Override
            protected void done() {
                if (dialog == null) {
                    return;
                }
                setExporting(false);
                try {
                    ExportResult result = get();
                    screen.getStatusLabel().setText(" ");
                    screen.showSuccess(String.format(StringConstants.EXPORT_SUCCESS, scan.get().id(),
                            result.summary().totalFiles(), result.summary().changedFiles(),
                            result.summary().unchangedFiles(), result.file()));
                    if (openAfter) {
                        open(result.file());
                    }
                } catch (ExecutionException e) {
                    Throwable cause = e.getCause() != null ? e.getCause() : e;
                    log.error("Exporting scan {} failed: {}", scan.get().id(), cause.getMessage());
                    if (isHandledByLoginRedirect(e)) {
                        closeDialog();
                        return;
                    }
                    screen.getStatusLabel().setText(" ");
                    screen.showError(StringConstants.EXPORT_ERROR_PREFIX + cause.getMessage());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }.execute();
    }

    private void setExporting(boolean exporting) {
        screen.getExportButton().setEnabled(!exporting && selectedScan().isPresent() && destination != null);
        screen.getExportButton().setText(exporting ? StringConstants.EXPORT_EXPORTING : StringConstants.EXPORT_BUTTON);
        screen.getBrowseButton().setEnabled(!exporting);
        screen.getScanTable().setEnabled(!exporting);
        screen.getFormatButtons().values().forEach(button -> button.setEnabled(!exporting));
        screen.getStatusLabel().setText(exporting ? StringConstants.EXPORT_EXPORTING : " ");
    }

    /**
     * Opens the exported file with the application the system associates with
     * it. Some desktops block while doing so, hence the separate thread.
     */
    private void open(Path file) {
        if (!Desktop.isDesktopSupported() || !Desktop.getDesktop().isSupported(Desktop.Action.OPEN)) {
            screen.showWarning(StringConstants.EXPORT_OPEN_ERROR);
            return;
        }
        Thread opener = new Thread(() -> {
            try {
                Desktop.getDesktop().open(file.toFile());
            } catch (Exception e) {
                log.warn("Could not open exported file {}: {}", file, e.getMessage());
                SwingUtilities.invokeLater(() -> screen.showWarning(StringConstants.EXPORT_OPEN_ERROR));
            }
        }, "export-open-file");
        opener.setDaemon(true);
        opener.start();
    }

    private void closeDialog() {
        loadGeneration++;
        if (dialog != null) {
            dialog.dispose();
        }
    }

    /**
     * The service is created lazily: the base class sets up listeners before
     * this class's constructor body runs.
     */
    private ScanExportService service() {
        if (exportService == null) {
            exportService = new ScanExportService();
        }
        return exportService;
    }

    private static void setDate(JSpinner spinner, LocalDate date) {
        spinner.setValue(Date.from(date.atStartOfDay(ZoneId.systemDefault()).toInstant()));
    }

    private static LocalDate getDate(JSpinner spinner, ZoneId zone) {
        return ((Date) spinner.getValue()).toInstant().atZone(zone).toLocalDate();
    }
}
