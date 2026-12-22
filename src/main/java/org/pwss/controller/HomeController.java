package org.pwss.controller;

import tools.jackson.core.JacksonException;

import java.awt.Component;
import java.awt.event.ItemEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.net.URISyntaxException;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.atomic.AtomicLong;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPopupMenu;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingWorker;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import org.pwss.app_settings.AppConfig;
import org.pwss.controller.util.NavigationContext;
import org.pwss.exception.metadata.MetadataKeyNameRetrievalException;
import org.pwss.exception.monitored_directory.MonitoredDirectoryGetAllException;
import org.pwss.exception.scan.GetAllMostRecentScansException;
import org.pwss.exception.scan.GetDiffCountException;
import org.pwss.exception.scan.GetMostRecentScansException;
import org.pwss.exception.scan.GetScanDiffsException;
import org.pwss.exception.scan.LiveFeedException;
import org.pwss.exception.scan.ScanStatusException;
import org.pwss.exception.scan.StartFullScanException;
import org.pwss.exception.scan.StartScanByIdException;
import org.pwss.exception.scan.StopScanException;
import org.pwss.exception.scan_summary.ChecksumSearchException;
import org.pwss.exception.scan_summary.FileSearchException;
import org.pwss.exception.scan_summary.GetSummaryForFileException;
import org.pwss.model.checksum.ChecksumSearchMode;
import org.pwss.model.checksum.HashAlgorithm;
import org.pwss.model.entity.Diff;
import org.pwss.model.entity.File;
import org.pwss.model.entity.MonitoredDirectory;
import org.pwss.model.entity.QuarantineMetadata;
import org.pwss.model.entity.Scan;
import org.pwss.model.entity.ScanSummary;
import org.pwss.model.livefeed.ScanLogEntry;
import org.pwss.model.response.LiveFeedResponse;
import org.pwss.model.table.DiffTableModel;
import org.pwss.model.table.FileTableModel;
import org.pwss.model.table.MonitoredDirectoryTableModel;
import org.pwss.model.table.QuarantineTableModel;
import org.pwss.model.table.ScanSummaryTableModel;
import org.pwss.model.table.ScanTableModel;
import org.pwss.model.table.cell.ButtonEditor;
import org.pwss.model.table.cell.ButtonRenderer;
import org.pwss.navigation.NavigationEvents;
import org.pwss.navigation.Screen;
import org.pwss.service.AppService;
import org.pwss.service.FileService;
import org.pwss.service.MonitoredDirectoryService;
import org.pwss.service.NoteService;
import org.pwss.service.ScanService;
import org.pwss.service.ScanSummaryService;
import org.pwss.util.AppTheme;
import org.pwss.util.ChecksumUtil;
import org.pwss.util.ConversionUtil;
import org.pwss.util.ErrorUtil;
import org.pwss.util.HashDiffDisplay;
import org.pwss.util.LiveFeedParser;
import org.pwss.util.LiveFeedUtil;
import org.pwss.util.MonitoredDirectoryUtil;
import org.pwss.util.MonitoredDirectoryUtil.DirNotificationStatus;
import org.pwss.util.OSUtil;
import org.pwss.util.ScanUtil;
import org.pwss.util.StringConstants;
import org.pwss.view.component.ScanSummaryView;
import org.pwss.view.popup_menu.MonitoredDirectoryPopupFactory;
import org.pwss.view.popup_menu.listener.MonitoredDirectoryPopupListenerImpl;
import org.pwss.view.screen.ExportScanScreen;
import org.pwss.view.screen.HomeScreen;
import org.pwss.view.screen.NewDirectoryScreen;
import org.pwss.view.theme.AppIcons;
import org.pwss.view.theme.UiStyle;
import org.slf4j.LoggerFactory;

import static org.pwss.app_settings.AppConfig.APP_THEME;
import static org.pwss.app_settings.AppConfig.MAX_HASH_EXTRACTION_FILE_SIZE;
import static org.pwss.app_settings.AppConfig.USE_SPLASH_SCREEN;

public final class HomeController extends BaseController<HomeScreen> {

    /**
     * Logger for logging messages within this controller.
     */
    private final org.slf4j.Logger log = LoggerFactory.getLogger(HomeController.class);

    /**
     * Service to handle scan-related operations.
     */
    private final ScanService scanService;

    /**
     * Service to manage monitored directories.
     */
    private final MonitoredDirectoryService monitoredDirectoryService;

    /**
     * Service for file operations such as quarantine.
     */
    private final FileService fileService;

    /**
     * Service for retrieving and managing scan summaries.
     */
    private final ScanSummaryService scanSummaryService;

    /**
     * Service for managing notes.
     */
    private final NoteService noteService;

    /**
     * Service for managing the application lifecycle.
     */
    private final AppService appService;

    /**
     * Factory for creating popup menus related to monitored directories.
     */
    private final MonitoredDirectoryPopupFactory monitoredDirectoryPopupFactory;

    /**
     * Controller of the "add a monitored directory" dialog, created on first use.
     */
    private NewDirectoryController newDirectoryController;

    /**
     * Controller of the "export scan results" dialog, created on first use.
     */
    private ExportScanController exportScanController;

    /**
     * List of all monitored directories.
     */
    private List<MonitoredDirectory> allMonitoredDirectories;

    /**
     * List of recent scans performed.
     */
    private List<Scan> recentScans;

    /**
     * Count of differences found in recent scans.
     */
    private int recentDiffsCount;

    /**
     * List of most recent differences detected in the scans.
     */
    private List<Diff> recentDiffs;

    /**
     * List of files resulting from search operations.
     */
    private List<File> fileResults;

    /**
     * List of scan summaries for specific files.
     */
    private List<ScanSummary> fileSummaries;

    /**
     * List of files resulting from checksum search operations.
     */
    private List<File> checksumFileResults;

    /**
     * List of scan summaries for the file selected on the checksum tab.
     */
    private List<ScanSummary> checksumFileSummaries;

    /**
     * Flag indicating whether a checksum search is waiting for the backend.
     */
    private boolean checksumSearchRunning;

    /**
     * List of files that have been quarantined.
     */
    private List<QuarantineMetadata> quarantinedFiles;

    /**
     * Flag indicating whether a scan is currently running.
     */
    private boolean scanRunning;

    /**
     * Total count of differences detected in the scans.
     */
    private AtomicLong totalDiffCount = new AtomicLong(0);

    /**
     * Timer for checking the status of ongoing scans at regular intervals.
     */
    private Timer scanStatusTimer;

    /**
     * Flag indicating whether to show the splash screen on startup.
     */
    private boolean showSplashScreenSetting;

    /**
     * Maximum file size (in bytes) for which hash extraction will be performed.
     */
    private long maxFileSizeForHashExtraction;

    /**
     * Constructor to initialize HomeController with a HomeScreen view instance.
     *
     * @param view The home screen view that this controller will manage.
     */
    public HomeController(HomeScreen view) {
        super(view);
        this.scanService = new ScanService();
        this.monitoredDirectoryService = new MonitoredDirectoryService();
        this.fileService = new FileService();
        this.scanSummaryService = new ScanSummaryService();
        this.noteService = new NoteService();
        this.appService = new AppService();
        this.monitoredDirectoryPopupFactory = new MonitoredDirectoryPopupFactory(
                new MonitoredDirectoryPopupListenerImpl(this, monitoredDirectoryService, noteService));
        this.showSplashScreenSetting = USE_SPLASH_SCREEN;
        this.maxFileSizeForHashExtraction = MAX_HASH_EXTRACTION_FILE_SIZE;
    }

    @Override
    public void onCreate() {
        super.onCreate();
        // Update theme picker
        screen.getThemePicker().removeAllItems();
        // Populate the combo box with AppTheme values
        for (AppTheme theme : AppTheme.values()) {
            screen.getThemePicker().addItem(theme);
        }
        // Set the selected item based on the current app theme
        screen.getThemePicker().setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value,
                    int index, boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (value instanceof AppTheme) {
                    setText(((AppTheme) value).getDisplayName());
                }
                return this;
            }
        });
        // Select the current theme in the combo box
        for (AppTheme theme : AppTheme.values()) {
            if (theme.getValue() == APP_THEME) {
                screen.getThemePicker().setSelectedItem(theme);
                break;
            }
        }
        // Set up the hash diff display picker
        screen.getHashDiffDisplayPicker().removeAllItems();
        for (HashDiffDisplay option : HashDiffDisplay.values()) {
            screen.getHashDiffDisplayPicker().addItem(option);
        }
        screen.getHashDiffDisplayPicker().setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value,
                    int index, boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (value instanceof HashDiffDisplay option) {
                    setText(option.getDisplayName());
                }
                return this;
            }
        });
        screen.getHashDiffDisplayPicker().setSelectedItem(AppConfig.getHashDiffDisplay());
        // Setup splash screen checkbox
        screen.getShowSplashScreenCheckBox().addActionListener(e -> {
            if (showSplashScreenSetting != screen.getShowSplashScreenCheckBox().isSelected()) {
                showSplashScreenSetting = screen.getShowSplashScreenCheckBox().isSelected();
                boolean success = AppConfig.setSplashScreenFlagInAppConfig(showSplashScreenSetting);
                if (success) {
                    log.debug("Updated splash screen setting to {}.", showSplashScreenSetting);
                } else {
                    log.error("Failed to update splash screen setting in app config.");
                }
            }
        });
    }

    @Override
    public void onShow() {
        super.onShow();
        fetchDataAndRefreshView();
    }

    /**
     * Fetches data from services and refreshes the view.
     * This method retrieves all monitored directories and recent scans,
     * then updates the UI accordingly.
     */
    void fetchDataAndRefreshView() {
        try {
            // Fetch all monitored directories for display in the monitored directories
            // table
            allMonitoredDirectories = MonitoredDirectoryUtil
                    .filterMonitoredDirectoriesOnConfirmedPath(monitoredDirectoryService.getAllDirectories());

            // Only fetch diffs if there are active monitored directories present
            final long activeDirCount = allMonitoredDirectories.stream().filter(MonitoredDirectory::isActive).count();
            if (activeDirCount > 0) {
                // Fetch recent scans for display in the scan table
                recentScans = scanService.getMostRecentScansAll();
                if (recentScans.isEmpty()) {
                    recentDiffs = List.of();
                } else {
                    List<Scan> distinctRecentScans = ScanUtil.getScansDistinctByDirectory(recentScans);

                    // Calculate diff count for the recent scans
                    recentDiffsCount = 0;
                    for (Scan scan : distinctRecentScans) {
                        int count = scanService.getScanDiffsCount(scan.id());
                        recentDiffsCount += count;
                    }

                    // Fetch diffs for the most recent scan to show in the diffs table
                    recentDiffs = distinctRecentScans.stream()
                            .flatMap(scan -> safeGetDiffs(scan.id()).stream())
                            .toList();
                }
            }
            try {
                quarantinedFiles = fileService.getAllQuarantinedFiles();
            } catch (MetadataKeyNameRetrievalException e) {
                log.error("Error retrieving quarantine metadata: {}", e.getMessage());
                quarantinedFiles = List.of();
            }
            // Check if a scan is currently running
            boolean scanCurrentlyRunning = scanService.scanRunning();
            // If a scan has started since the last check, initiate polling
            if (scanCurrentlyRunning && !scanRunning) {
                scanRunning = true;
                startPollingScanLiveFeed(false, Collections.emptyList());
            }
        } catch (MonitoredDirectoryGetAllException | ExecutionException | InterruptedException |
                 JacksonException | GetAllMostRecentScansException | ScanStatusException | GetDiffCountException e) {
            log.error("Error getting data: {}", e.getMessage());
            if (!isHandledByLoginRedirect(e)) {
                SwingUtilities.invokeLater(() -> screen.showError("Error getting data"));
            }
        }
        // Finally, refresh the view to reflect the updated data
        refreshView();
    }

    /**
     * Safely retrieves diffs for a given scan ID.
     * This method handles exceptions and returns an empty list in case of errors.
     *
     * @param scanId the ID of the scan for which to retrieve diffs
     * @return a list of diffs associated with the scan, or an empty list if an
     *         error occurs
     */
    private List<Diff> safeGetDiffs(long scanId) {
        try {
            return scanService.getDiffs(scanId, (Integer.MAX_VALUE -1), null, false);
        } catch (GetScanDiffsException | ExecutionException | InterruptedException | JacksonException e) {
            return List.of();
        }
    }

    @Override
    public void reloadData() {
        super.reloadData();
        fetchDataAndRefreshView();
    }

    /**
     * Opens the "add a monitored directory" dialog over the home window and
     * refreshes the lists in place when a directory was added.
     */
    private void addNewDirectory() {
        if (newDirectoryController == null) {
            newDirectoryController = new NewDirectoryController(new NewDirectoryScreen());
        }
        if (newDirectoryController.showDialog(screen.getRootPanel())) {
            fetchDataAndRefreshView();
        }
    }

    /**
     * Opens the "export scan results" dialog for a monitored directory over the
     * home window.
     *
     * @param directory the directory whose scans can be exported
     */
    public void openExportDialog(MonitoredDirectory directory) {
        if (exportScanController == null) {
            exportScanController = new ExportScanController(new ExportScanScreen());
        }
        exportScanController.showDialog(screen.getRootPanel(), directory);
    }

    @Override
    protected void initListeners() {
        screen.getAddNewDirectoryButton().addActionListener(e -> addNewDirectory());
        screen.getScanButton().addActionListener(e -> handleScanButtonClick(false));
        screen.getMonitoredDirectoriesTable().addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                showPopupIfTriggered(e);
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                showPopupIfTriggered(e);
            }

            private void showPopupIfTriggered(MouseEvent e) {
                if (e.isPopupTrigger() && screen.getMonitoredDirectoriesTable().getSelectedRow() != -1) {
                    int viewRow = screen.getMonitoredDirectoriesTable().getSelectedRow();
                    int modelRow = screen.getMonitoredDirectoriesTable().convertRowIndexToModel(viewRow);

                    MonitoredDirectoryTableModel model = (MonitoredDirectoryTableModel) screen
                            .getMonitoredDirectoriesTable().getModel();
                    Optional<MonitoredDirectory> dir = model.getDirectoryAt(modelRow);

                    dir.ifPresent(d -> {
                        JPopupMenu popupMenu = monitoredDirectoryPopupFactory
                                .create(screen.getMonitoredDirectoriesTable(), viewRow);
                        popupMenu.show(e.getComponent(), e.getX(), e.getY());
                    });
                }
            }
        });
        // Double-click listener for recent scans table to view scan details
        screen.getRecentScanTable().addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && screen.getRecentScanTable().getSelectedRow() != -1) {
                    int viewRow = screen.getRecentScanTable().getSelectedRow();
                    int modelRow = screen.getRecentScanTable().convertRowIndexToModel(viewRow);

                    ScanTableModel model = (ScanTableModel) screen.getRecentScanTable().getModel();
                    Optional<Scan> scan = model.getScanAt(modelRow);

                    if (scan.isPresent()) {
                        NavigationContext context = new NavigationContext();
                        context.put("scanId", scan.get().id());
                        NavigationEvents.navigateTo(Screen.SCAN_SUMMARY, context);
                    }
                }
            }
        });
        // Selection listener for diffs table to show diff details
        screen.getDiffTable().getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && screen.getDiffTable().getSelectedRow() != -1) {
                int viewRow = screen.getDiffTable().getSelectedRow();
                int modelRow = screen.getDiffTable().convertRowIndexToModel(viewRow);

                DiffTableModel model = (DiffTableModel) screen.getDiffTable().getModel();
                Optional<Diff> diff = model.getDiffAt(modelRow);

                diff.ifPresent(d -> screen.getDiffDetails().show(d));
            } else {
                screen.getDiffDetails().clear();
            }
        });
        screen.getClearFeedButton().addActionListener(e -> clearLiveFeed());
        screen.getFileSearchField().addActionListener(e -> searchForFiles());
        screen.getSearchContainingCheckBox().addActionListener(e -> searchForFiles());
        screen.getSearchContainingCheckBox().setSelected(true);
        screen.getDescendingCheckBox().addActionListener(e -> searchForFiles());
        // Checksum search: Enter in the field or a change of search option runs the search
        screen.getChecksumSearchField().addActionListener(e -> searchByChecksum());
        screen.getSearchAllHashesRadioButton().addActionListener(e -> searchByChecksum());
        screen.getHashAlgorithmRadioButtons().values()
                .forEach(button -> button.addActionListener(e -> searchByChecksum()));
        // SHA-256 is the fast default, as in the backend
        screen.selectHashAlgorithm(HashAlgorithm.SHA256);
        screen.getChecksumFilesTable().getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && screen.getChecksumFilesTable().getSelectedRow() != -1) {
                int viewRow = screen.getChecksumFilesTable().getSelectedRow();
                int modelRow = screen.getChecksumFilesTable().convertRowIndexToModel(viewRow);

                FileTableModel model = (FileTableModel) screen.getChecksumFilesTable().getModel();
                Optional<File> file = model.getFileAt(modelRow);

                file.ifPresent(this::getChecksumSummaryForFile);
            }
        });
        screen.getChecksumFileScanSummaryTable().getSelectionModel().addListSelectionListener(e -> {
            int selectedRow = screen.getChecksumFileScanSummaryTable().getSelectedRow();
            if (checksumFileSummaries != null && selectedRow >= 0 && selectedRow < checksumFileSummaries.size()) {
                screen.getChecksumScanSummaryDetails().show(checksumFileSummaries.get(selectedRow));
            } else {
                screen.getChecksumScanSummaryDetails().clear();
            }
        });
        screen.getFilesTable().getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && screen.getFilesTable().getSelectedRow() != -1) {
                int viewRow = screen.getFilesTable().getSelectedRow();
                int modelRow = screen.getFilesTable().convertRowIndexToModel(viewRow);

                FileTableModel model = (FileTableModel) screen.getFilesTable().getModel();
                Optional<File> file = model.getFileAt(modelRow);

                file.ifPresent(this::getSummaryForFile);
            }
        });
        screen.getFileScanSummaryTable().getSelectionModel().addListSelectionListener(e -> {
            int selectedRow = screen.getFileScanSummaryTable().getSelectedRow();
            if (selectedRow >= 0 && selectedRow < fileSummaries.size()) {
                ScanSummary selectedSummary = fileSummaries.get(selectedRow);
                screen.getScanSummaryDetails().show(selectedSummary);
            } else {
                screen.getScanSummaryDetails().clear();
            }
        });
        screen.getThemePicker().addItemListener(e -> {
            if (e.getStateChange() == ItemEvent.SELECTED) {
                AppTheme selectedTheme = (AppTheme) e.getItem();
                if (selectedTheme != null) {
                    boolean result = AppConfig.setAppTheme(selectedTheme.getValue());
                    if (result) {
                        log.debug("Theme changed to {}. Restart application to apply.", selectedTheme.getDisplayName());
                    } else {
                        log.error("Failed to change theme to {}", selectedTheme.getDisplayName());
                    }
                }
            }
        });
        // Hash diff display: a display preference only. It applies at once to the
        // diff details and is saved for the next session.
        screen.getHashDiffDisplayPicker().addItemListener(e -> {
            if (e.getStateChange() == ItemEvent.SELECTED && e.getItem() instanceof HashDiffDisplay selected
                    && selected != AppConfig.getHashDiffDisplay()) {
                if (AppConfig.setHashDiffDisplay(selected)) {
                    log.debug("Hash diff display changed to {}.", selected.getDisplayName());
                } else {
                    log.error("Failed to save hash diff display {} in app config.", selected.getDisplayName());
                }
                ScanSummaryView.refreshHashDiffDisplay();
            }
        });
        screen.getRestartButton().addActionListener(e -> {
            try {
                appService.restartApp();
            } catch (URISyntaxException uriSyntaxException) {
                log.error("Could not convert the code source location to URI {}", uriSyntaxException.getMessage());

                log.debug("Could not convert the code source location to URI {}", uriSyntaxException);

            }
        });
        screen.getMaxHashExtractionFileSizeSlider().addChangeListener(l -> {
            long valueMegabytes = screen.getMaxHashExtractionFileSizeSlider().getValue();
            log.debug("Setting max hash extraction file size to {} MB", valueMegabytes);
            long valueBytes = ConversionUtil.megabytesToBytes(valueMegabytes);

            // Set App config value to size in bytes
            if (AppConfig.setMaxHashExtractionFileSize(valueBytes)) {
                screen.getMaxHashExtractionFileSizeValueLabel().setText(valueMegabytes + " MB");
                maxFileSizeForHashExtraction = ConversionUtil.megabytesToBytes(valueMegabytes);
            } else {
                log.error("Failed to update max hash extraction file size in app config.");
            }
        });
        screen.getMaxHashExtractionFileSizeUnlimitedCheckbox().addActionListener(l -> {
            // If checked set the max size to -1L
            boolean checked = screen.getMaxHashExtractionFileSizeUnlimitedCheckbox().isSelected();
            if (checked) {
                log.debug("Setting max hash extraction file size to unlimited.");
                if (AppConfig.setMaxHashExtractionFileSize(-1L)) {
                    maxFileSizeForHashExtraction = -1L;
                    screen.getMaxHashExtractionFileSizeValueLabel().setText("Unlimited");
                    screen.getMaxHashExtractionFileSizeSlider().setEnabled(false);
                } else {
                    log.error("Failed to update max hash extraction file size in app config.");
                }
            } else {
                // If unchecked set the size to the current slider value
                long sliderValueMegabytes = screen.getMaxHashExtractionFileSizeSlider().getValue();
                log.debug("Setting max hash extraction file size to {} MB", sliderValueMegabytes);
                long sliderValueBytes = ConversionUtil.megabytesToBytes(sliderValueMegabytes);
                if (AppConfig.setMaxHashExtractionFileSize(sliderValueBytes)) {
                    maxFileSizeForHashExtraction = sliderValueBytes;
                    screen.getMaxHashExtractionFileSizeValueLabel().setText(sliderValueMegabytes + " MB");
                    screen.getMaxHashExtractionFileSizeSlider().setEnabled(true);
                } else {
                    log.error("Failed to update max hash extraction file size in app config.");
                }
            }
        });
    }

    @Override
    protected void refreshView() {
        // Update UI components based on the current state
        screen.getScanButton().setText(scanRunning ? StringConstants.SCAN_STOP : StringConstants.SCAN_FULL);

        String notifications = MonitoredDirectoryUtil
                .getMonitoredDirectoryNotificationMessage(allMonitoredDirectories);
        boolean hasNotifications = !notifications.isEmpty();

        // Scan running views
        boolean showLiveFeed = !screen.getScanLog().isEmpty() || scanRunning;
        boolean showClearLiveFeed = !scanRunning && !screen.getScanLog().isEmpty();
        screen.getScanLog().setScanning(scanRunning);
        screen.getScanProgressContainer().setVisible(scanRunning);
        screen.getLiveFeedContainer().setVisible(showLiveFeed);
        screen.getLiveFeedTitle().setVisible(showLiveFeed);
        screen.getClearFeedButton().setVisible(showClearLiveFeed);
        screen.getNotificationPanel().setVisible(hasNotifications);

        screen.getShowSplashScreenCheckBox().setSelected(showSplashScreenSetting);

        // Set notification text area
        screen.getNotificationTextArea().setText(notifications);

        // File search views
        screen.getSearchResultCount()
                .setText(StringConstants.FILE_SEARCH_RESULTS_PREFIX + (fileResults != null ? fileResults.size() : 0));

        // Checksum search views
        screen.getChecksumResultCount().setText(checksumSearchRunning
                ? StringConstants.CHECKSUM_SEARCH_RUNNING
                : StringConstants.FILE_SEARCH_RESULTS_PREFIX
                        + (checksumFileResults != null ? checksumFileResults.size() : 0));

        ScanTableModel mostRecentScansListModel = new ScanTableModel(recentScans != null ? recentScans : List.of());
        screen.getRecentScanTable().setModel(mostRecentScansListModel);
        screen.getRecentScanTable().setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        DefaultListModel<MonitoredDirectory> monitoredDirsModel = new DefaultListModel<>();

        if (allMonitoredDirectories != null) {
            allMonitoredDirectories.forEach(monitoredDirsModel::addElement);
        }

        screen.getMonitoredDirectoryList().setModel(monitoredDirsModel);

        screen.getMonitoredDirectoryList().setCellRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                    boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);

                if (value instanceof MonitoredDirectory dir) {
                    setText(dir.path());
                    DirNotificationStatus status = MonitoredDirectoryUtil.getDirNotificationStatus(dir);
                    // A coloured dot carries the status; the path itself stays readable
                    setIcon(AppIcons.dot(status.getForegroundColor()));
                    setIconTextGap(10);
                    setToolTipText(status.getTooltipText());
                }
                return this;
            }
        });

        MonitoredDirectoryTableModel monitoredDirectoryTableModel = new MonitoredDirectoryTableModel(
                allMonitoredDirectories != null ? allMonitoredDirectories : List.of());
        screen.getMonitoredDirectoriesTable().setModel(monitoredDirectoryTableModel);
        // Give the path and the note the room; the remaining columns hold short values
        screen.getMonitoredDirectoriesTable().getColumnModel().getColumn(0).setPreferredWidth(320);
        screen.getMonitoredDirectoriesTable().getColumnModel().getColumn(1).setPreferredWidth(180);
        screen.getMonitoredDirectoriesTable().setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        // Update diffs count label
        screen.getDiffsCountLabel().setText("Diffs found: " + recentDiffsCount);

        DiffTableModel diffTableModel = new DiffTableModel(recentDiffs != null ? recentDiffs : List.of());
        screen.getDiffTable().setModel(diffTableModel);
        screen.getDiffTable().setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        UiStyle.fixColumnWidth(screen.getDiffTable(), DiffTableModel.columns[3], ButtonRenderer.COLUMN_WIDTH);
        // The file path gets the room; the dates next to it are short
        screen.getDiffTable().getColumnModel().getColumn(0).setPreferredWidth(420);
        screen.getDiffTable().getColumn(DiffTableModel.columns[3]).setCellRenderer(new ButtonRenderer());
        screen.getDiffTable().getColumn(DiffTableModel.columns[3])
                .setCellEditor(new ButtonEditor(DiffTableModel.ACTION_QUARANTINE, (row, column) -> {
                    DiffTableModel model = (DiffTableModel) screen.getDiffTable().getModel();
                    Optional<Diff> diff = model.getDiffAt(row);

                    diff.ifPresent(d -> {
                        int choice = screen.showOptionDialog(
                                JOptionPane.WARNING_MESSAGE,
                                OSUtil.getQuarantineWarningMessage(),
                                new String[] { StringConstants.GENERIC_YES, StringConstants.GENERIC_NO },
                                StringConstants.GENERIC_NO);
                        if (choice == 0) {
                            try {
                                boolean success = fileService.quarantineFile(d.integrityFail().file().id());
                                if (success) {
                                    screen.showInfo("File quarantined successfully.");
                                    fetchDataAndRefreshView();
                                } else {
                                    screen.showError("Failed to quarantine the file.");
                                }
                            } catch (Exception e) {
                                if (!isHandledByLoginRedirect(e)) {
                                    screen.showError(e.getMessage());
                                }
                            }
                        }
                    });
                }));

        FileTableModel fileTableModel = new FileTableModel(fileResults != null ? fileResults : List.of());
        screen.getFilesTable().setModel(fileTableModel);
        screen.getFilesTable().setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        ScanSummaryTableModel fileSummaryTableModel = new ScanSummaryTableModel(
                fileSummaries != null ? fileSummaries : List.of());
        screen.getFileScanSummaryTable().setModel(fileSummaryTableModel);
        screen.getFileScanSummaryTable().setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        FileTableModel checksumFileTableModel = new FileTableModel(
                checksumFileResults != null ? checksumFileResults : List.of());
        screen.getChecksumFilesTable().setModel(checksumFileTableModel);
        screen.getChecksumFilesTable().setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        ScanSummaryTableModel checksumFileSummaryTableModel = new ScanSummaryTableModel(
                checksumFileSummaries != null ? checksumFileSummaries : List.of());
        screen.getChecksumFileScanSummaryTable().setModel(checksumFileSummaryTableModel);
        screen.getChecksumFileScanSummaryTable().setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        QuarantineTableModel quarantineTableModel = new QuarantineTableModel(quarantinedFiles);
        screen.getQuarantineTable().setModel(quarantineTableModel);
        screen.getQuarantineTable().setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        UiStyle.fixColumnWidth(screen.getQuarantineTable(), QuarantineTableModel.columns[2],
                ButtonRenderer.COLUMN_WIDTH);
        screen.getQuarantineTable().getColumn(QuarantineTableModel.columns[2]).setCellRenderer(new ButtonRenderer());
        screen.getQuarantineTable().getColumn(QuarantineTableModel.columns[2])
                .setCellEditor(new ButtonEditor(QuarantineTableModel.ACTION_RESTORE, (row, column) -> {
                    QuarantineTableModel model = (QuarantineTableModel) screen.getQuarantineTable().getModel();
                    Optional<QuarantineMetadata> optMetadata = model.getMetadataAt(row);

                    optMetadata.ifPresent(metadata -> {
                        int choice = screen.showOptionDialog(
                                JOptionPane.WARNING_MESSAGE,
                                "Are you sure you want to unquarantine this file?",
                                new String[] { StringConstants.GENERIC_YES, StringConstants.GENERIC_NO },
                                StringConstants.GENERIC_NO);
                        if (choice == 0) {
                            try {
                                boolean success = fileService.unquarantineFile(metadata);
                                if (success) {
                                    screen.showInfo("The file has been unquarantined successfully.");
                                    fetchDataAndRefreshView();
                                } else {
                                    screen.showError("Failed to unquarantine the file.");
                                }
                            } catch (Exception e) {
                                if (!isHandledByLoginRedirect(e)) {
                                    screen.showError(e.getMessage());
                                }
                            }
                        }
                    });
                }));

        if (maxFileSizeForHashExtraction != -1L) {
            screen.getMaxHashExtractionFileSizeUnlimitedCheckbox().setSelected(false);
            screen.getMaxHashExtractionFileSizeSlider().setEnabled(true);

            final int maxSliderValueMegabytes = Math
                    .toIntExact(ConversionUtil.bytesToMegabytes(maxFileSizeForHashExtraction));
            screen.getMaxHashExtractionFileSizeSlider().setValue(maxSliderValueMegabytes);
            screen.getMaxHashExtractionFileSizeValueLabel().setText(maxSliderValueMegabytes + " MB");
        } else {
            screen.getMaxHashExtractionFileSizeUnlimitedCheckbox().setSelected(true);
            screen.getMaxHashExtractionFileSizeSlider().setEnabled(false);
            screen.getMaxHashExtractionFileSizeValueLabel().setText("Unlimited");
        }
    }

    /**
     * Handles the logic when the scan button is clicked.
     *
     * @param singleDirectory if true, scans only the selected directory; if false,
     *                        scans all directories.
     */
    private void handleScanButtonClick(boolean singleDirectory) {
        // Toggle scan state
        try {
            if (scanService.scanRunning()) {
                performStopScan();
            } else {
                performStartScan(singleDirectory);
            }
        } catch (ScanStatusException | ExecutionException | InterruptedException e) {
            log.debug(StringConstants.SCAN_START_ERROR, e);
            log.error(StringConstants.SCAN_START_ERROR + " {}", e.getMessage());
            if (!isHandledByLoginRedirect(e)) {
                SwingUtilities.invokeLater(() -> screen.showError(StringConstants.SCAN_START_ERROR));
            }
        }
    }

    /**
     * Initiates a scan operation.
     *
     * @param singleDirectory if true, scans only the selected directory; if false,
     *                        scans all directories.
     */
    public void performStartScan(boolean singleDirectory) {
        try {
            boolean startScanSuccess;
            boolean baseLineScan;
            JTable table = screen.getMonitoredDirectoriesTable();
            MonitoredDirectoryTableModel model = (MonitoredDirectoryTableModel) table.getModel();
            ArrayList<MonitoredDirectory> scanningDirs = new ArrayList<>();
            if (singleDirectory) {
                int viewRow = table.getSelectedRow();
                if (viewRow == -1) {
                    startScanSuccess = false;
                    baseLineScan = false;
                } else {
                    int modelRow = table.convertRowIndexToModel(viewRow);
                    Optional<MonitoredDirectory> dir = model.getDirectoryAt(modelRow);
                    if (dir.isPresent()) {
                        startScanSuccess = scanService.startScanById(dir.get().id(), maxFileSizeForHashExtraction);
                        scanningDirs.add(dir.get());
                        baseLineScan = !dir.get().baselineEstablished();
                    } else {
                        baseLineScan = false;
                        startScanSuccess = false;
                    }
                }
            } else {
                baseLineScan = false;
                startScanSuccess = scanService.startScan(maxFileSizeForHashExtraction);
                scanningDirs.addAll(allMonitoredDirectories);
            }
            SwingUtilities.invokeLater(() -> {
                if (startScanSuccess) {
                    clearLiveFeed();
                    if (baseLineScan) {
                        screen.showSuccess(StringConstants.SCAN_STARTED_BASELINE_SUCCESS);
                    } else {
                        log.info(StringConstants.SCAN_STARTED_SUCCESS);
                    }
                    startPollingScanLiveFeed(singleDirectory, scanningDirs);
                } else {
                    screen.showError(StringConstants.SCAN_STARTED_FAILURE);
                }
            });
        } catch (ExecutionException | InterruptedException | StartFullScanException | StartScanByIdException
                | JacksonException e) {
            log.debug(StringConstants.SCAN_START_ERROR, e);
            log.error(StringConstants.SCAN_START_ERROR + " {}", e.getMessage());
            if (!isHandledByLoginRedirect(e)) {
                SwingUtilities.invokeLater(() -> screen
                        .showError(ErrorUtil.formatErrorMessage(StringConstants.SCAN_START_ERROR, e.getMessage())));
            }
        }
    }

    /**
     * Stops an ongoing scan operation.
     */
    private void performStopScan() {
        try {
            boolean stopScanSuccess = scanService.stopScan();
            SwingUtilities.invokeLater(() -> {
                if (stopScanSuccess) {
                    screen.showSuccess(StringConstants.SCAN_STOPPED_SUCCESS);
                } else {
                    screen.showError(StringConstants.SCAN_STOPPED_FAILURE);
                }
            });
        } catch (ExecutionException | InterruptedException | StopScanException e) {
            log.debug(StringConstants.SCAN_STOP_ERROR, e);
            log.error(StringConstants.SCAN_STOP_ERROR + " {}", e.getMessage());
            if (!isHandledByLoginRedirect(e)) {
                SwingUtilities.invokeLater(() -> screen.showError(StringConstants.SCAN_STOP_ERROR));
            }
        }
    }

    private void onFinishScan(boolean completed, boolean singleDirectory) {
        // Refresh data to display the latest scan results
        fetchDataAndRefreshView();
        // Notify the user about the scan results
        if (completed) {
            int choice;
            // Prompt the user to view scan results based on whether differences were found
            if (totalDiffCount.get() > 0) {
                choice = screen.showOptionDialog(JOptionPane.WARNING_MESSAGE,
                        ScanUtil.constructDiffMessageString(totalDiffCount.get()),
                        new String[] { StringConstants.GENERIC_YES, StringConstants.GENERIC_NO },
                        StringConstants.GENERIC_YES);
            } else {
                String message;
                if (singleDirectory) {
                    try {
                        // If single directory scan, check if it was a baseline scan
                        Scan latestScan = scanService.getMostRecentScans(1).getFirst();
                        if (latestScan.isBaselineScan()) {
                            message = StringConstants.SCAN_BASELINE_COMPLETED;
                        } else {
                            message = StringConstants.SCAN_COMPLETED_NO_DIFFS;
                        }
                    } catch (GetMostRecentScansException | ExecutionException | InterruptedException
                            | JacksonException e) {
                        log.error(StringConstants.SCAN_SHOW_RESULTS_ERROR_PREFIX, e.getMessage());
                        log.debug(StringConstants.SCAN_SHOW_RESULTS_ERROR_PREFIX, e);
                        if (!isHandledByLoginRedirect(e)) {
                            screen.showError(StringConstants.SCAN_SHOW_RESULTS_ERROR_PREFIX);
                        }
                        return;
                    }
                } else {
                    message = StringConstants.SCAN_COMPLETED_NO_DIFFS;
                }
                choice = screen.showOptionDialog(JOptionPane.INFORMATION_MESSAGE,
                        message,
                        new String[] { StringConstants.GENERIC_YES, StringConstants.GENERIC_NO },
                        StringConstants.GENERIC_YES);
            }

            if (choice == 0) {
                if (singleDirectory) {
                    // If single directory scan, navigate to the scan summary of the most recent
                    // scan.
                    try {
                        Scan latestScan = scanService.getMostRecentScans(1).getFirst();
                        NavigationContext context = new NavigationContext();
                        context.put("scanId", latestScan.id());
                        NavigationEvents.navigateTo(Screen.SCAN_SUMMARY, context);
                    } catch (GetMostRecentScansException | ExecutionException | InterruptedException
                            | JacksonException e) {
                        log.error(StringConstants.SCAN_SHOW_RESULTS_ERROR_PREFIX, e.getMessage());
                        log.debug(StringConstants.SCAN_SHOW_RESULTS_ERROR_PREFIX, e);
                        if (!isHandledByLoginRedirect(e)) {
                            screen.showError(StringConstants.SCAN_SHOW_RESULTS_ERROR_PREFIX);
                        }
                    }
                } else {
                    if (totalDiffCount.get() > 0) {
                        // If full scan, and we have diffs, navigate to the diffs tab to show all
                        // differences.
                        screen.showRecentDiffsPage();
                    } else {
                        // If no diffs, navigate to the recent scans tab to show the most recent scan.
                        screen.showHomePage();
                    }
                }
            }
        } else {
            // Scan did not complete successfully
            screen.showError(StringConstants.SCAN_NOT_COMPLETED);
        }
    }

    /**
     * Clears the scan log and resets the total difference count.
     */
    private void clearLiveFeed() {
        // Clear the scan log
        screen.getScanLog().clear();
        // Reset diff count for the next scan
        totalDiffCount.set(0);
        // Refresh the view to reflect the cleared live feed
        refreshView();
    }

    /**
     * Starts polling the live feed for scan updates.
     * This method sets up a timer to periodically fetch live feed updates
     * and update the UI accordingly.
     *
     * @param singleDirectory if true, indicates that the scan is for a single
     *                        directory; otherwise, for all directories.
     * @param scanningDirs    the list of directories being scanned
     */
    private void startPollingScanLiveFeed(boolean singleDirectory, List<MonitoredDirectory> scanningDirs) {
        if (scanStatusTimer != null && scanStatusTimer.isRunning()) {
            return; // Polling is already active
        }

        // Log directories that are establishing their baseline
        for (MonitoredDirectory dir : scanningDirs) {
            if (!dir.baselineEstablished()) {
                log.debug("Establishing baseline for {}", dir.path());
                screen.getScanLog().append(List.of(ScanLogEntry.info(
                        StringConstants.SCAN_ESTABLISHING_BASELINE + dir.path(), LocalTime.now())));
            }
        }

        // Turns the raw text from the backend into log entries
        LiveFeedParser liveFeedParser = new LiveFeedParser();

        // The timer only schedules work; backend calls and parsing stay off the EDT.
        scanStatusTimer = new Timer(1000, e -> {
            SwingWorker<PollResult, Void> worker = new SwingWorker<>() {
                @Override
                protected PollResult doInBackground()
                        throws LiveFeedException, ExecutionException, InterruptedException, JacksonException {
                    LiveFeedResponse liveFeed = scanService.getLiveFeed();
                    List<ScanLogEntry> entries = liveFeedParser.parse(liveFeed.livefeed(), LocalTime.now());
                    int warnings = LiveFeedUtil.countWarnings(liveFeed.livefeed());
                    if (!liveFeed.isScanRunning()) {
                        log.debug("Scan completed, making final pull...");
                        LiveFeedResponse finalFeed = scanService.getLiveFeed();
                        entries.addAll(liveFeedParser.parse(finalFeed.livefeed(), LocalTime.now()));
                        entries.addAll(liveFeedParser.flush(LocalTime.now()));
                        warnings += LiveFeedUtil.countWarnings(finalFeed.livefeed());
                    }
                    return new PollResult(liveFeed, entries, warnings);
                }

                @Override
                protected void done() {
                    try {
                        PollResult result = get();
                        screen.getScanLog().append(result.entries());
                        totalDiffCount.addAndGet(result.warningCount());
                        if (result.liveFeed().isScanRunning() != scanRunning) {
                            scanRunning = result.liveFeed().isScanRunning();
                            refreshView();
                        }
                        if (!result.liveFeed().isScanRunning()) {
                            scanStatusTimer.stop();
                            onFinishScan(true, singleDirectory);
                        } else {
                            scanStatusTimer.start();
                        }
                    } catch (ExecutionException | InterruptedException ex) {
                        if (isHandledByLoginRedirect(ex)) {
                            // Session expired: stop polling quietly. After the next login,
                            // fetchDataAndRefreshView() starts polling again if the scan is still running.
                            scanStatusTimer.stop();
                            scanRunning = false;
                            return;
                        }
                        log.error("Error fetching live feed: {}", ex.getMessage());
                        log.debug("Live Feed Exception", ex);
                        screen.showError("Live feed error");
                        scanStatusTimer.stop();
                        onFinishScan(false, singleDirectory);
                        if (ex instanceof InterruptedException) {
                            Thread.currentThread().interrupt();
                        }
                    }
                }
            };
            scanStatusTimer.setRepeats(false);
            worker.execute();
        });
        scanStatusTimer.start();
    }

    private record PollResult(LiveFeedResponse liveFeed, List<ScanLogEntry> entries, int warningCount) {
    }

    /**
     * Searches for files based on user input and updates the view with the results.
     * This method retrieves the search query and options from the UI, performs
     * the search using the ScanSummaryService, and refreshes the view to display
     * the search results.
     */
    private void searchForFiles() {
        String query = screen.getFileSearchField().getText().trim();
        if (query.isEmpty()) {
            return;
        }

        boolean searchContainingInput = screen.getSearchContainingCheckBox().isSelected();
        boolean descendingOrder = screen.getDescendingCheckBox().isSelected();

        try {
            String searchQuery = searchContainingInput ? "%" + query + "%" : query;
            fileResults = scanSummaryService.searchFiles(searchQuery, !descendingOrder);
            refreshView();
        } catch (FileSearchException | ExecutionException | InterruptedException | JacksonException e) {
            log.error("Error when searching for files: {}", e.getMessage());
            log.debug("Debug File Search Exception", e);
            if (!isHandledByLoginRedirect(e)) {
                SwingUtilities.invokeLater(() -> screen.showError(e.getMessage()));
            }
        }
    }

    /**
     * Searches for files by checksum and updates the view with the results.
     * <p>
     * The results of the previous search are cleared first, so they can never be
     * read as matches for the new checksum. The checksum is then checked and
     * normalized, so that a mistake gets a clear message. In single hash mode the
     * algorithm follows the checksum's prefix or length (see
     * {@link ChecksumUtil#resolveAlgorithm}) and its radio button is selected, so
     * a checksum is never compared with hashes it cannot equal.
     * <p>
     * The request runs in the background so the window stays responsive while
     * the backend searches; the search options are disabled until it is done.
     */
    private void searchByChecksum() {
        String input = screen.getChecksumSearchField().getText().trim();
        if (input.isEmpty() || checksumSearchRunning) {
            return;
        }

        checksumFileResults = null;
        checksumFileSummaries = null;
        screen.getChecksumScanSummaryDetails().clear();
        refreshView();

        final ChecksumUtil.ParsedChecksum checksum;
        final ChecksumSearchMode searchMode;
        final HashAlgorithm algorithm;
        try {
            checksum = ChecksumUtil.parse(input);
            if (screen.getSearchAllHashesRadioButton().isSelected()) {
                searchMode = ChecksumSearchMode.ALL_HASHES;
                ChecksumUtil.requireKnownLength(checksum);
                algorithm = null;
            } else {
                searchMode = ChecksumSearchMode.SINGLE_HASH;
                algorithm = ChecksumUtil.resolveAlgorithm(checksum, screen.getSelectedHashAlgorithm());
                screen.selectHashAlgorithm(algorithm);
            }
        } catch (IllegalArgumentException e) {
            screen.showError(e.getMessage());
            return;
        }

        checksumSearchRunning = true;
        screen.setChecksumSearchEnabled(false);
        screen.getChecksumResultCount().setText(StringConstants.CHECKSUM_SEARCH_RUNNING);

        new SwingWorker<List<File>, Void>() {
            @Override
            protected List<File> doInBackground() throws ChecksumSearchException, ExecutionException,
                    InterruptedException {
                return scanSummaryService.searchFilesByChecksum(checksum.hash(), searchMode, algorithm);
            }

            @Override
            protected void done() {
                checksumSearchRunning = false;
                screen.setChecksumSearchEnabled(true);
                try {
                    checksumFileResults = get();
                    refreshView();
                } catch (ExecutionException | InterruptedException e) {
                    Throwable cause = e instanceof ExecutionException && e.getCause() != null ? e.getCause() : e;
                    refreshView();
                    log.error("Error when searching for files by checksum: {}", cause.getMessage());
                    log.debug("Debug Checksum Search Exception", cause);
                    if (e instanceof InterruptedException) {
                        Thread.currentThread().interrupt();
                    }
                    if (!isHandledByLoginRedirect(cause)) {
                        screen.showError(cause.getMessage());
                    }
                }
            }
        }.execute();
    }

    /**
     * Retrieves scan summaries for a file found by a checksum search and updates
     * the view.
     *
     * @param file the file for which to retrieve scan summaries
     */
    private void getChecksumSummaryForFile(File file) {
        try {
            checksumFileSummaries = scanSummaryService.getSummaryForFile(file.id());
            refreshView();
        } catch (GetSummaryForFileException | ExecutionException | InterruptedException | JacksonException e) {
            log.error("Error when getting summaries for a file: {}", e.getMessage());
            log.debug("Debug Getting Summaries for a file Exception", e);
            if (!isHandledByLoginRedirect(e)) {
                SwingUtilities.invokeLater(() -> screen.showError("Error getting summaries for a file"));
            }
        }
    }

    /**
     * Retrieves scan summaries for a specific file and updates the view.
     * This method fetches the scan summaries associated with the given file
     * using the ScanSummaryService and refreshes the view to display the summaries.
     *
     * @param file the file for which to retrieve scan summaries
     */
    private void getSummaryForFile(File file) {
        try {
            fileSummaries = scanSummaryService.getSummaryForFile(file.id());
            refreshView();
        } catch (GetSummaryForFileException | ExecutionException | InterruptedException | JacksonException e) {
            log.error("Error when getting summaries for a file: {}", e.getMessage());
            log.debug("Debug Getting Summaries for a file Exception", e);
            if (!isHandledByLoginRedirect(e)) {
                SwingUtilities.invokeLater(() -> screen.showError("Error getting summaries for a file"));
            }
        }
    }
}
