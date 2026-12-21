package org.pwss.view.screen;

import com.intellij.uiDesigner.core.GridConstraints;
import com.intellij.uiDesigner.core.GridLayoutManager;
import com.intellij.uiDesigner.core.Spacer;

import java.awt.Dimension;
import java.awt.Font;
import java.awt.Insets;
import java.util.Locale;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JRadioButton;
import javax.swing.JScrollPane;
import javax.swing.JSeparator;
import javax.swing.JSlider;
import javax.swing.JSplitPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.JTextPane;
import javax.swing.SwingConstants;
import javax.swing.plaf.FontUIResource;
import javax.swing.text.StyleContext;
import org.pwss.app_settings.AppConfig;
import org.pwss.model.checksum.HashAlgorithm;
import org.pwss.model.entity.MonitoredDirectory;
import org.pwss.util.AppTheme;
import org.pwss.util.HashDiffDisplay;
import org.pwss.util.StringConstants;
import org.pwss.view.component.ScanLogView;
import org.pwss.view.component.ScanSummaryView;
import org.pwss.view.theme.AppIcons;
import org.pwss.view.theme.NoticeStyle;
import org.pwss.view.theme.Palette;
import org.pwss.view.theme.UiStyle;

import com.formdev.flatlaf.FlatClientProperties;

/**
 * The HomeScreen class represents the main screen of the application.
 * It extends BaseScreen and contains various UI components that make up
 * the home screen's user interface. These components include panels,
 * buttons, tables, progress bars, text areas, and more.
 */
public class HomeScreen extends BaseScreen {

    /**
     * Width of the PWSS hash symbol header in the navigation rail (PWSS Hash
     * theme only): the rail's minimum tab width minus the brand label's insets.
     */
    private static final int BRAND_HEADER_WIDTH = 168;
    /**
     * The root panel containing all other UI components.
     */
    private JPanel rootPanel;

    /**
     * A tabbed pane that allows switching between different tabs in the home
     * screen.
     */
    private JTabbedPane tabbedPane;

    /**
     * Panel representing the home tab of the application.
     */
    private JPanel homeTab;

    /**
     * Panel representing the scan tab of the application.
     */
    private JPanel scanTab;

    /**
     * Panel representing the recent diffs tab of the application.
     */
    private JPanel recentDiffsTab;

    /**
     * Button to trigger a new scan operation.
     */
    private JButton scanButton;

    /**
     * Table displaying differences found during scans.
     */
    private JTable diffTable;

    /**
     * Button for adding a new directory to be monitored.
     */
    private JButton newDirectoryButton;

    /**
     * Table showing results of recent scans.
     */
    private JTable recentScanTable;

    /**
     * Table listing all currently monitored directories.
     */
    private JTable monitoredDirectoriesTable;

    /**
     * Progress bar for displaying scan progress.
     */
    private JProgressBar scanProgress;

    /**
     * Container panel that holds the scan progress bar and related elements.
     */
    private JPanel scanProgressContainer;

    /**
     * Label displaying text about the current status of the scan progress.
     */
    private JLabel scanProgressLabel;

    /**
     * Text pane for displaying live feed information.
     */
    private JTextPane liveFeedText;

    /**
     * Title label for the live feed section.
     */
    private JLabel liveFeedTitle;

    /**
     * Scroll pane container for the live feed text pane.
     */
    private JScrollPane liveFeedContainer;

    /**
     * Label displaying the count of diffs in the live feed.
     */
    private JLabel liveFeedDiffCount;

    /**
     * The scan log shown inside the live feed container. It takes the place of
     * the designer's text pane and diff count label.
     */
    private final ScanLogView scanLog = new ScanLogView();
    /**
     * Card view replacing the designer's scan summary text pane.
     */
    private final ScanSummaryView scanSummaryView = new ScanSummaryView();
    /**
     * Card view replacing the designer's diff text pane.
     */
    private final ScanSummaryView diffView = new ScanSummaryView("Select a diff to see its details");

    /**
     * Panel representing the settings tab of the application.
     */
    private JPanel settingsTab;

    /**
     * Text pane for displaying details about differences (diffs).
     */
    private JTextPane diffDetails;

    /**
     * Button to clear the live feed text.
     */
    private JButton clearFeedButton;

    /**
     * Panel representing the files tab of the application.
     */
    private JPanel filesTab;

    /**
     * Table for displaying files.
     */
    private JTable filesTable;

    /**
     * Search field for searching through files.
     */
    private JTextField fileSearchField;

    /**
     * Checkbox to include containing directories in search results.
     */
    private JCheckBox searchContainingCheckBox;

    /**
     * Checkbox to sort search results in descending order.
     */
    private JCheckBox descendingCheckBox;

    /**
     * Table for displaying a summary of file scans.
     */
    private JTable fileSummaryTable;

    /**
     * Text pane for displaying details about scan summaries.
     */
    private JTextPane scanSummaryDetails;

    /**
     * Label to display the count of search results.
     */
    private JLabel searchResultCount;

    /**
     * Combo box for selecting application themes.
     */
    private JComboBox<AppTheme> themePicker;

    /**
     * Combo box for choosing which hash algorithm differences are shown for a
     * file that failed its integrity check.
     */
    private JComboBox<HashDiffDisplay> hashDiffDisplayPicker;

    /**
     * Button to restart an operation or the application.
     */
    private JButton restartButton;

    /**
     * List displaying monitored directories.
     */
    private JList<MonitoredDirectory> monitoredDirectoryList;

    /**
     * Panel for displaying notifications.
     */
    private JPanel notificationPanel;

    /**
     * Text area for displaying detailed notification messages.
     */
    private JTextArea notificationTextArea;

    /**
     * Table for displaying quarantined items.
     */
    private JTable quarantineTable;

    /**
     * Checkbox to show or hide the splash screen on application startup.
     */
    private JCheckBox showSplashScreenCheckBox;

    /**
     * Slider for setting the maximum file size for hash extraction.
     */
    private JSlider maxHashExtractionFileSizeSlider;

    /**
     * Label displaying the value of the maximum file size for hash extraction.
     */
    private JLabel maxHashExtractionFileSizeValueLabel;

    /**
     * Checkbox to set the maximum hash extraction file size to unlimited.
     */
    private JCheckBox maxHashExtractionFileSizeUnlimitedCheckbox;

    /**
     * Label to display the count of differences (diffs) detected.
     */
    private JLabel diffsCountLabel;

    /**
     * Panel representing the checksum search tab of the application.
     */
    private JPanel checksumTab;

    /**
     * Search field for the checksum to search for.
     */
    private JTextField checksumSearchField;

    /**
     * Radio button to search the checksum among all hash algorithms (slower).
     */
    private JRadioButton searchAllHashesRadioButton;

    /**
     * Radio button to search the checksum among SHA-256 hashes only.
     */
    private JRadioButton sha256RadioButton;

    /**
     * Radio button to search the checksum among SHA-3 hashes only.
     */
    private JRadioButton sha3RadioButton;

    /**
     * Radio button to search the checksum among BLAKE2b hashes only.
     */
    private JRadioButton blake2bRadioButton;

    /**
     * Label explaining how the checksum search works.
     */
    private JLabel checksumHelpLabel;

    /**
     * Label to display the count of checksum search results.
     */
    private JLabel checksumResultCount;

    /**
     * Table for displaying the files that match the searched checksum.
     */
    private JTable checksumFilesTable;

    /**
     * Table for displaying a summary of the scans of the selected matching file.
     */
    private JTable checksumFileSummaryTable;

    /**
     * Text pane for scan summary details on the checksum tab; replaced by
     * {@link #checksumSummaryView}.
     */
    private JTextPane checksumSummaryDetails;

    /**
     * Card view replacing the designer's checksum scan summary text pane.
     */
    private final ScanSummaryView checksumSummaryView = new ScanSummaryView();

    /**
     * The radio button for each hash algorithm that can be searched on its own.
     */
    private Map<HashAlgorithm, JRadioButton> hashAlgorithmRadioButtons;

    /**
     * The home page, as shown in the tabbed pane.
     */
    private JComponent homePage;

    /**
     * The recent diffs page, as shown in the tabbed pane.
     */
    private JComponent recentDiffsPage;

    @Override
    public String getScreenName() {
        return "Home";
    }

    @Override
    public JPanel getRootPanel() {
        return rootPanel;
    }

    /**
     * Returns the button used to add a new directory.
     *
     * @return JButton representing the "Add New Directory" button.
     */
    public JButton getAddNewDirectoryButton() {
        return newDirectoryButton;
    }

    /**
     * Returns the scan button.
     *
     * @return JButton representing the "Scan" button.
     */
    public JButton getScanButton() {
        return scanButton;
    }

    /**
     * Returns the recent scans table.
     *
     * @return JTable displaying results of recent scans.
     */
    public JTable getRecentScanTable() {
        return recentScanTable;
    }

    /**
     * Returns the monitored directories table.
     *
     * @return JTable listing all currently monitored directories.
     */
    public JTable getMonitoredDirectoriesTable() {
        return monitoredDirectoriesTable;
    }

    /**
     * Returns the diffs table.
     *
     * @return JTable displaying differences found during scans.
     */
    public JTable getDiffTable() {
        return diffTable;
    }

    /**
     * Returns the container panel for scan progress elements.
     *
     * @return JPanel containing the scan progress bar and label.
     */
    public JPanel getScanProgressContainer() {
        return scanProgressContainer;
    }

    /**
     * Returns the scroll pane container for live feed text.
     *
     * @return JScrollPane that contains the live feed JTextPane.
     */
    public JScrollPane getLiveFeedContainer() {
        return liveFeedContainer;
    }

    /**
     * Returns the scan log.
     *
     * @return the view listing what the running scan found.
     */
    public ScanLogView getScanLog() {
        return scanLog;
    }

    /**
     * Returns the title label for the live feed section.
     *
     * @return JLabel representing the live feed title.
     */
    public JLabel getLiveFeedTitle() {
        return liveFeedTitle;
    }

    /**
     * Returns the tabbed pane component.
     *
     * @return JTabbedPane allowing switching between different tabs.
     */
    public JTabbedPane getTabbedPane() {
        return tabbedPane;
    }

    /**
     * Returns the view displaying diff details.
     *
     * @return the diff view
     */
    public ScanSummaryView getDiffDetails() {
        return diffView;
    }

    /**
     * Returns the button used to clear the live feed.
     *
     * @return JButton representing the "Clear Feed" button.
     */
    public JButton getClearFeedButton() {
        return clearFeedButton;
    }

    /**
     * Returns the file search field.
     *
     * @return JTextField for searching through files.
     */
    public JTextField getFileSearchField() {
        return fileSearchField;
    }

    /**
     * Returns the table displaying a summary of file scans.
     *
     * @return JTable showing file scan summaries.
     */
    public JTable getFileScanSummaryTable() {
        return fileSummaryTable;
    }

    /**
     * Returns the checkbox for sorting search results in descending order.
     *
     * @return JCheckBox representing the "Descending" option.
     */
    public JCheckBox getDescendingCheckBox() {
        return descendingCheckBox;
    }

    /**
     * Returns the table displaying files.
     *
     * @return JTable listing files.
     */
    public JTable getFilesTable() {
        return filesTable;
    }

    /**
     * Returns the checkbox for including containing directories in search results.
     *
     * @return JCheckBox representing the "Search Containing" option.
     */
    public JCheckBox getSearchContainingCheckBox() {
        return searchContainingCheckBox;
    }

    /**
     * Returns the view displaying scan summary details.
     *
     * @return the scan summary view
     */
    public ScanSummaryView getScanSummaryDetails() {
        return scanSummaryView;
    }

    /**
     * Returns the label displaying the count of search results.
     *
     * @return JLabel representing the search result count.
     */
    public JLabel getSearchResultCount() {
        return searchResultCount;
    }

    /**
     * Returns the combo box for selecting application themes.
     *
     * @return JComboBox containing AppTheme options.
     */
    public JComboBox<AppTheme> getThemePicker() {
        return themePicker;
    }

    /**
     * Returns the combo box for choosing which hash algorithm differences are
     * shown in the diff details.
     *
     * @return JComboBox containing HashDiffDisplay options.
     */
    public JComboBox<HashDiffDisplay> getHashDiffDisplayPicker() {
        return hashDiffDisplayPicker;
    }

    /**
     * Returns the checkbox to show or hide the splash screen on startup.
     *
     * @return JCheckBox representing the "Show Splash Screen" option.
     */
    public JCheckBox getShowSplashScreenCheckBox() {
        return showSplashScreenCheckBox;
    }

    /**
     * Returns the button used to restart an operation or the application.
     *
     * @return JButton representing the "Restart" button.
     */
    public JButton getRestartButton() {
        return restartButton;
    }

    /**
     * Returns the list displaying monitored directories.
     *
     * @return JList containing MonitoredDirectory objects.
     */
    public JList<MonitoredDirectory> getMonitoredDirectoryList() {
        return monitoredDirectoryList;
    }

    /**
     * Returns the panel for displaying notifications.
     *
     * @return JPanel showing notification messages.
     */
    public JPanel getNotificationPanel() {
        return notificationPanel;
    }

    /**
     * Returns the text area for displaying detailed notification messages.
     *
     * @return JTextArea containing notification details.
     */
    public JTextArea getNotificationTextArea() {
        return notificationTextArea;
    }

    /**
     * Returns the table displaying quarantined items.
     *
     * @return JTable listing quarantined items.
     */
    public JTable getQuarantineTable() {
        return quarantineTable;
    }

    /**
     * Returns the slider for setting the maximum file size for hash extraction.
     *
     * @return JSlider for maximum hash extraction file size.
     */
    public JLabel getMaxHashExtractionFileSizeValueLabel() {
        return maxHashExtractionFileSizeValueLabel;
    }

    /**
     * Returns the slider for setting the maximum file size for hash extraction.
     *
     * @return JSlider for maximum hash extraction file size.
     */
    public JSlider getMaxHashExtractionFileSizeSlider() {
        return maxHashExtractionFileSizeSlider;
    }

    /**
     * Returns the checkbox to set the maximum hash extraction file size to
     * unlimited.
     *
     * @return JCheckBox representing the "Unlimited" option for max hash extraction
     * file size.
     */
    public JCheckBox getMaxHashExtractionFileSizeUnlimitedCheckbox() {
        return maxHashExtractionFileSizeUnlimitedCheckbox;
    }

    /**
     * Returns the label that displays the count of differences (diffs) detected.
     *
     * @return The JLabel instance showing the diffs count
     */
    public JLabel getDiffsCountLabel() {
        return diffsCountLabel;
    }

    /**
     * Returns the checksum search field.
     *
     * @return JTextField for the checksum to search for.
     */
    public JTextField getChecksumSearchField() {
        return checksumSearchField;
    }

    /**
     * Returns the radio button that searches the checksum among all hash
     * algorithms.
     *
     * @return JRadioButton representing the "Search all hashes" option.
     */
    public JRadioButton getSearchAllHashesRadioButton() {
        return searchAllHashesRadioButton;
    }

    /**
     * Returns the radio buttons that search the checksum among one hash algorithm
     * only.
     *
     * @return the radio button for each hash algorithm
     */
    public Map<HashAlgorithm, JRadioButton> getHashAlgorithmRadioButtons() {
        return hashAlgorithmRadioButtons;
    }

    /**
     * Returns the hash algorithm whose radio button is selected.
     *
     * @return the selected algorithm, or null if "Search all hashes" is selected
     */
    public HashAlgorithm getSelectedHashAlgorithm() {
        return hashAlgorithmRadioButtons.entrySet().stream()
                .filter(e -> e.getValue().isSelected())
                .map(Map.Entry::getKey)
                .findFirst()
                .orElse(null);
    }

    /**
     * Selects the radio button of a hash algorithm.
     *
     * @param algorithm the algorithm to search
     */
    public void selectHashAlgorithm(HashAlgorithm algorithm) {
        hashAlgorithmRadioButtons.get(algorithm).setSelected(true);
    }

    /**
     * Enables or disables the checksum search field and options, for example
     * while a search is running.
     *
     * @param enabled true to let the user search
     */
    public void setChecksumSearchEnabled(boolean enabled) {
        checksumSearchField.setEnabled(enabled);
        searchAllHashesRadioButton.setEnabled(enabled);
        hashAlgorithmRadioButtons.values().forEach(button -> button.setEnabled(enabled));
    }

    /**
     * Returns the label displaying the count of checksum search results.
     *
     * @return JLabel representing the checksum search result count.
     */
    public JLabel getChecksumResultCount() {
        return checksumResultCount;
    }

    /**
     * Returns the table displaying the files that match the searched checksum.
     *
     * @return JTable listing matching files.
     */
    public JTable getChecksumFilesTable() {
        return checksumFilesTable;
    }

    /**
     * Returns the table displaying a summary of the scans of the selected
     * matching file.
     *
     * @return JTable showing file scan summaries on the checksum tab.
     */
    public JTable getChecksumFileScanSummaryTable() {
        return checksumFileSummaryTable;
    }

    /**
     * Returns the view displaying scan summary details on the checksum tab.
     *
     * @return the scan summary view of the checksum tab
     */
    public ScanSummaryView getChecksumScanSummaryDetails() {
        return checksumSummaryView;
    }

    /**
     * Shows the home page.
     */
    public void showHomePage() {
        if (homePage != null) {
            tabbedPane.setSelectedComponent(homePage);
        }
    }

    /**
     * Shows the recent diffs page.
     */
    public void showRecentDiffsPage() {
        if (recentDiffsPage != null) {
            tabbedPane.setSelectedComponent(recentDiffsPage);
        }
    }

    /**
     * Creates the home screen and applies the application styling on top of the
     * designer generated layout.
     */
    public HomeScreen() {
        applyStyle();
    }

    /**
     * Turns the designer layout into the final look: a navigation rail on the
     * left, a header with the main action on every page and themed components.
     */
    private void applyStyle() {
        UiStyle.polish(rootPanel);

        // ---- Navigation rail ----
        tabbedPane.setTabPlacement(JTabbedPane.LEFT);
        tabbedPane.putClientProperty(FlatClientProperties.TABBED_PANE_TAB_ALIGNMENT, SwingConstants.LEADING);
        tabbedPane.putClientProperty(FlatClientProperties.TABBED_PANE_MINIMUM_TAB_WIDTH, 208);
        tabbedPane.putClientProperty(FlatClientProperties.TABBED_PANE_TAB_HEIGHT, 44);
        tabbedPane.putClientProperty(FlatClientProperties.TABBED_PANE_TAB_INSETS, new Insets(6, 22, 6, 22));
        tabbedPane.putClientProperty(FlatClientProperties.TABBED_PANE_TAB_AREA_INSETS, new Insets(0, 0, 12, 0));
        tabbedPane.putClientProperty(FlatClientProperties.TABBED_PANE_SHOW_CONTENT_SEPARATOR, true);
        tabbedPane.putClientProperty(FlatClientProperties.STYLE,
                "tabSelectionHeight: 0; tabArc: 10; selectedInsets: 10,3,10,3;"
                        + " selectedBackground: $App.navSelectedBackground; hoverColor: $App.navHoverBackground");

        JLabel brand;
        if (AppConfig.APP_THEME == AppTheme.PWSS_HASH.getValue()) {
            // PWSS Hash theme only: the full PWSS hash symbol header (symbol + wordmark)
            brand = new JLabel(AppIcons.wordmark(BRAND_HEADER_WIDTH));
            brand.setToolTipText("Hashing every file, trusting none");
            brand.getAccessibleContext().setAccessibleName("Integrity Hash");
            brand.setHorizontalAlignment(SwingConstants.LEADING);
        } else {
            brand = new JLabel("Integrity Hash", AppIcons.logo(30), SwingConstants.LEADING);
            brand.setFont(UiStyle.font("h3.font"));
            brand.setIconTextGap(12);
        }
        brand.setBorder(BorderFactory.createEmptyBorder(20, 20, 18, 20));
        tabbedPane.putClientProperty(FlatClientProperties.TABBED_PANE_LEADING_COMPONENT, brand);

        // ---- Pages ----
        homePage = setUpPage(homeTab, "Home", AppIcons.Glyph.HOME, Palette.BLUE,
                "Recent activity and the state of your monitored directories.", newDirectoryButton);
        setUpPage(scanTab, "Scan", AppIcons.Glyph.SCAN, Palette.TEAL,
                "Run integrity scans and follow their progress live.", scanButton);
        setUpPage(filesTab, "Files", AppIcons.Glyph.FILES, Palette.VIOLET,
                "Search scanned files and review their scan history.");
        setUpPage(checksumTab, "Checksum", AppIcons.Glyph.HASH, Palette.TEAL,
                "Find every scanned file whose content matches a checksum.");
        recentDiffsPage = setUpPage(recentDiffsTab, "Recent diffs", AppIcons.Glyph.WARNING, Palette.ORANGE,
                "Files whose contents no longer match their baseline.");
        setUpPage(settingsTab, "Settings", AppIcons.Glyph.SETTINGS, Palette.PINK,
                "Appearance, scan limits and quarantined files.");

        // The page headers replace these in-page headings
        UiStyle.findLabel(recentDiffsTab, "Most recently detected diffs").ifPresent(l -> l.setVisible(false));
        UiStyle.findLabel(settingsTab, "Settings").ifPresent(l -> l.setText("Preferences"));

        // ---- Actions ----
        newDirectoryButton.setIcon(AppIcons.of(AppIcons.Glyph.PLUS));
        UiStyle.styleClass(newDirectoryButton, UiStyle.PRIMARY);
        styleScanButton();
        scanButton.addPropertyChangeListener("text", e -> styleScanButton());
        clearFeedButton.setIcon(AppIcons.of(AppIcons.Glyph.TRASH));
        restartButton.setIcon(AppIcons.of(AppIcons.Glyph.RESTART));

        // ---- Notifications banner ----
        if (NoticeStyle.usesClassicBanner()) {
            // Mac Dark keeps the original banner look
            UiStyle.styleClass(notificationPanel, "banner");
            notificationPanel.setBorder(BorderFactory.createEmptyBorder(10, 16, 2, 16));
            notificationTextArea.setOpaque(false);
            notificationTextArea.setMargin(new Insets(0, 2, 0, 2));
            UiStyle.findLabel(notificationPanel, "Notifications")
                    .ifPresent(l -> l.setIcon(AppIcons.of(AppIcons.Glyph.WARNING, 18, null)));
        } else {
            // The other themes get a notice card of their own (see NoticeStyle)
            NoticeStyle.apply(notificationPanel,
                    UiStyle.findLabel(notificationPanel, "Notifications").orElse(null),
                    notificationTextArea);
        }

        // ---- Fields ----
        fileSearchField.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT,
                "Type a file name and press Enter");
        fileSearchField.putClientProperty(FlatClientProperties.TEXT_FIELD_LEADING_ICON,
                AppIcons.of(AppIcons.Glyph.SCAN));
        fileSearchField.putClientProperty(FlatClientProperties.TEXT_FIELD_SHOW_CLEAR_BUTTON, true);
        UiStyle.styleClass(searchResultCount, UiStyle.MUTED);
        styleChecksumSearch();
        UiStyle.styleClass(diffsCountLabel, UiStyle.MUTED);
        UiStyle.styleClass(maxHashExtractionFileSizeValueLabel, UiStyle.MUTED);
        UiStyle.findLabel(settingsTab, "© 2026 PWSS ORG").ifPresent(l -> UiStyle.styleClass(l, UiStyle.MUTED));

        scanProgressContainer.setBorder(BorderFactory.createEmptyBorder(2, 14, 2, 14));

        // ---- Scan log ----
        scanLog.installIn(liveFeedContainer);

        // ---- Scan summary ----
        UiStyle.find(rootPanel, JScrollPane.class, s -> s.getViewport().getView() == scanSummaryDetails)
                .ifPresent(scanSummaryView::installIn);
        UiStyle.find(rootPanel, JScrollPane.class, s -> s.getViewport().getView() == diffDetails)
                .ifPresent(diffView::installIn);
        UiStyle.find(rootPanel, JScrollPane.class, s -> s.getViewport().getView() == checksumSummaryDetails)
                .ifPresent(checksumSummaryView::installIn);
        liveFeedDiffCount.setVisible(false);
        clearFeedButton.setText("Clear log");
    }

    /**
     * Sets up the checksum search options: the field placeholder, the help text
     * and a tooltip for every search option.
     */
    private void styleChecksumSearch() {
        hashAlgorithmRadioButtons = Map.of(
                HashAlgorithm.SHA256, sha256RadioButton,
                HashAlgorithm.SHA3, sha3RadioButton,
                HashAlgorithm.BLAKE2B, blake2bRadioButton);

        checksumSearchField.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT,
                "Paste a checksum and press Enter, e.g. sha256:F1426DB2...");
        checksumSearchField.putClientProperty(FlatClientProperties.TEXT_FIELD_LEADING_ICON,
                AppIcons.of(AppIcons.Glyph.HASH));
        checksumSearchField.putClientProperty(FlatClientProperties.TEXT_FIELD_SHOW_CLEAR_BUTTON, true);

        searchAllHashesRadioButton.setToolTipText(
                "Compare the checksum with the SHA-256, SHA-3 and BLAKE2b hash of every file. "
                        + "Use it when you do not know the algorithm; it takes longer.");
        hashAlgorithmRadioButtons.forEach((algorithm, button) -> button.setToolTipText(
                "Compare the checksum with the " + algorithm.getDisplayName() + " hash of every file only (faster)."));

        checksumHelpLabel.setText("<html>Finds files with identical content under any name, or checks a known (e.g. malicious) hash."
                + "<br>Copy a checksum from a file's scan details on the Files page, or paste one from elsewhere."
                + "<br>A specific hash is fast. Not sure of the algorithm? Search all hashes."
                + " A prefix such as <b>sha3:</b>, or the checksum's length, picks it when it can.</html>");
        UiStyle.styleClass(checksumHelpLabel, UiStyle.MUTED);
        UiStyle.styleClass(checksumResultCount, UiStyle.MUTED);
    }

    /**
     * Gives a tab its icon and plain title, and wraps its content in a page with
     * a header.
     *
     * @param tab      the designer panel holding the tab content
     * @param title    the tab and page title
     * @param glyph    the tab icon
     * @param hue      the page colour, one of the {@link Palette} hues
     * @param subtitle a one-line description of the page
     * @param actions  the main actions of the page, shown in its header
     * @return the page now shown in the tabbed pane, or null if the tab was not
     *         found
     */
    private JComponent setUpPage(JPanel tab, String title, AppIcons.Glyph glyph, int hue, String subtitle,
            JComponent... actions) {
        int index = tabbedPane.indexOfComponent(tab);
        if (index < 0) {
            return null;
        }
        // Swap in an empty page first: moving the tab content to a new parent
        // while it still belongs to the tabbed pane would remove the whole tab.
        JPanel page = new JPanel();
        tabbedPane.setComponentAt(index, page);
        UiStyle.fillPage(page, title, subtitle, tab, null, glyph, () -> Palette.hue(hue), actions);
        tabbedPane.setTitleAt(index, title);
        tabbedPane.setIconAt(index, AppIcons.tile(glyph, () -> Palette.hue(hue), 28));
        return page;
    }

    /**
     * Keeps the look of the scan button in sync with what it currently does.
     */
    private void styleScanButton() {
        boolean stop = StringConstants.SCAN_STOP.equals(scanButton.getText());
        scanButton.setIcon(AppIcons.of(stop ? AppIcons.Glyph.STOP : AppIcons.Glyph.PLAY));
        UiStyle.styleClass(scanButton, stop ? UiStyle.DANGER : UiStyle.PRIMARY);
    }

    {
// GUI initializer generated by IntelliJ IDEA GUI Designer
// >>> IMPORTANT!! <<<
// DO NOT EDIT OR ADD ANY CODE HERE!
        $$$setupUI$$$();
    }

    /**
     * Method generated by IntelliJ IDEA GUI Designer
     * >>> IMPORTANT!! <<<
     * DO NOT edit this method OR call it in your code!
     *
     * @noinspection ALL
     */
    private void $$$setupUI$$$() {
        rootPanel = new JPanel();
        rootPanel.setLayout(new GridLayoutManager(2, 1, new Insets(0, 0, 0, 0), -1, -1));
        tabbedPane = new JTabbedPane();
        Font tabbedPaneFont = this.$$$getFont$$$(null, -1, 14, tabbedPane.getFont());
        if (tabbedPaneFont != null) tabbedPane.setFont(tabbedPaneFont);
        tabbedPane.setTabPlacement(1);
        tabbedPane.setToolTipText("");
        rootPanel.add(tabbedPane, new GridConstraints(1, 0, 1, 1, GridConstraints.ANCHOR_CENTER, GridConstraints.FILL_BOTH, GridConstraints.SIZEPOLICY_FIXED, GridConstraints.SIZEPOLICY_CAN_SHRINK | GridConstraints.SIZEPOLICY_CAN_GROW, null, null, null, 0, false));
        homeTab = new JPanel();
        homeTab.setLayout(new GridLayoutManager(4, 1, new Insets(10, 10, 10, 10), -1, -1));
        tabbedPane.addTab("\uD83C\uDFE0 Home", homeTab);
        newDirectoryButton = new JButton();
        newDirectoryButton.setText("New directory");
        homeTab.add(newDirectoryButton, new GridConstraints(3, 0, 1, 1, GridConstraints.ANCHOR_CENTER, GridConstraints.FILL_HORIZONTAL, GridConstraints.SIZEPOLICY_CAN_SHRINK | GridConstraints.SIZEPOLICY_CAN_GROW, GridConstraints.SIZEPOLICY_FIXED, null, null, null, 0, false));
        final JSplitPane splitPane1 = new JSplitPane();
        homeTab.add(splitPane1, new GridConstraints(1, 0, 2, 1, GridConstraints.ANCHOR_CENTER, GridConstraints.FILL_BOTH, GridConstraints.SIZEPOLICY_CAN_SHRINK | GridConstraints.SIZEPOLICY_CAN_GROW, GridConstraints.SIZEPOLICY_CAN_SHRINK | GridConstraints.SIZEPOLICY_CAN_GROW, null, new Dimension(200, 200), null, 0, false));
        final JPanel panel1 = new JPanel();
        panel1.setLayout(new GridLayoutManager(2, 1, new Insets(0, 0, 0, 0), -1, -1));
        splitPane1.setLeftComponent(panel1);
        final JLabel label1 = new JLabel();
        Font label1Font = this.$$$getFont$$$(null, Font.BOLD, 16, label1.getFont());
        if (label1Font != null) label1.setFont(label1Font);
        label1.setText("Most recent scans");
        panel1.add(label1, new GridConstraints(0, 0, 1, 1, GridConstraints.ANCHOR_WEST, GridConstraints.FILL_NONE, GridConstraints.SIZEPOLICY_CAN_SHRINK | GridConstraints.SIZEPOLICY_CAN_GROW, GridConstraints.SIZEPOLICY_FIXED, null, null, null, 0, false));
        final JScrollPane scrollPane1 = new JScrollPane();
        scrollPane1.setToolTipText("Double click a scan to see details");
        panel1.add(scrollPane1, new GridConstraints(1, 0, 1, 1, GridConstraints.ANCHOR_CENTER, GridConstraints.FILL_BOTH, GridConstraints.SIZEPOLICY_CAN_SHRINK | GridConstraints.SIZEPOLICY_WANT_GROW, GridConstraints.SIZEPOLICY_CAN_SHRINK | GridConstraints.SIZEPOLICY_WANT_GROW, null, null, null, 0, false));
        recentScanTable = new JTable();
        recentScanTable.setAutoResizeMode(2);
        recentScanTable.setShowHorizontalLines(true);
        scrollPane1.setViewportView(recentScanTable);
        final JPanel panel2 = new JPanel();
        panel2.setLayout(new GridLayoutManager(2, 1, new Insets(0, 0, 0, 0), -1, -1));
        splitPane1.setRightComponent(panel2);
        final JLabel label2 = new JLabel();
        Font label2Font = this.$$$getFont$$$(null, Font.BOLD, 16, label2.getFont());
        if (label2Font != null) label2.setFont(label2Font);
        label2.setText("Monitored directories");
        panel2.add(label2, new GridConstraints(0, 0, 1, 1, GridConstraints.ANCHOR_WEST, GridConstraints.FILL_NONE, GridConstraints.SIZEPOLICY_FIXED, GridConstraints.SIZEPOLICY_FIXED, null, null, null, 0, false));
        final JScrollPane scrollPane2 = new JScrollPane();
        panel2.add(scrollPane2, new GridConstraints(1, 0, 1, 1, GridConstraints.ANCHOR_CENTER, GridConstraints.FILL_BOTH, GridConstraints.SIZEPOLICY_CAN_SHRINK | GridConstraints.SIZEPOLICY_WANT_GROW, GridConstraints.SIZEPOLICY_CAN_SHRINK | GridConstraints.SIZEPOLICY_WANT_GROW, null, null, null, 0, false));
        monitoredDirectoryList = new JList();
        monitoredDirectoryList.setEnabled(true);
        monitoredDirectoryList.setSelectionMode(0);
        monitoredDirectoryList.setToolTipText("Monitored directories list");
        scrollPane2.setViewportView(monitoredDirectoryList);
        notificationPanel = new JPanel();
        notificationPanel.setLayout(new GridLayoutManager(2, 1, new Insets(0, 0, 10, 0), -1, -1));
        homeTab.add(notificationPanel, new GridConstraints(0, 0, 1, 1, GridConstraints.ANCHOR_CENTER, GridConstraints.FILL_BOTH, GridConstraints.SIZEPOLICY_CAN_SHRINK | GridConstraints.SIZEPOLICY_CAN_GROW, GridConstraints.SIZEPOLICY_CAN_SHRINK | GridConstraints.SIZEPOLICY_CAN_GROW, null, null, null, 0, true));
        final JLabel label3 = new JLabel();
        Font label3Font = this.$$$getFont$$$(null, Font.BOLD, 16, label3.getFont());
        if (label3Font != null) label3.setFont(label3Font);
        label3.setText("Notifications");
        notificationPanel.add(label3, new GridConstraints(0, 0, 1, 1, GridConstraints.ANCHOR_WEST, GridConstraints.FILL_NONE, GridConstraints.SIZEPOLICY_FIXED, GridConstraints.SIZEPOLICY_FIXED, null, null, null, 0, false));
        notificationTextArea = new JTextArea();
        notificationTextArea.setEditable(false);
        notificationPanel.add(notificationTextArea, new GridConstraints(1, 0, 1, 1, GridConstraints.ANCHOR_CENTER, GridConstraints.FILL_BOTH, GridConstraints.SIZEPOLICY_WANT_GROW, GridConstraints.SIZEPOLICY_WANT_GROW, null, new Dimension(150, 50), null, 0, false));
        scanTab = new JPanel();
        scanTab.setLayout(new GridLayoutManager(10, 4, new Insets(10, 10, 10, 10), -1, -1));
        tabbedPane.addTab("\uD83D\uDD0E Scan", scanTab);
        final JLabel label4 = new JLabel();
        Font label4Font = this.$$$getFont$$$(null, Font.BOLD, 16, label4.getFont());
        if (label4Font != null) label4.setFont(label4Font);
        label4.setHorizontalAlignment(0);
        label4.setText("Monitored directories");
        scanTab.add(label4, new GridConstraints(0, 0, 1, 1, GridConstraints.ANCHOR_WEST, GridConstraints.FILL_NONE, GridConstraints.SIZEPOLICY_CAN_SHRINK | GridConstraints.SIZEPOLICY_CAN_GROW, GridConstraints.SIZEPOLICY_FIXED, null, null, null, 0, false));
        final JScrollPane scrollPane3 = new JScrollPane();
        scrollPane3.setToolTipText("Right click a monitored directory for different actions");
        scanTab.add(scrollPane3, new GridConstraints(1, 0, 5, 1, GridConstraints.ANCHOR_CENTER, GridConstraints.FILL_BOTH, GridConstraints.SIZEPOLICY_CAN_SHRINK | GridConstraints.SIZEPOLICY_WANT_GROW, GridConstraints.SIZEPOLICY_CAN_SHRINK | GridConstraints.SIZEPOLICY_WANT_GROW, null, null, null, 0, false));
        monitoredDirectoriesTable = new JTable();
        monitoredDirectoriesTable.setAutoResizeMode(2);
        scrollPane3.setViewportView(monitoredDirectoriesTable);
        liveFeedContainer = new JScrollPane();
        scanTab.add(liveFeedContainer, new GridConstraints(1, 1, 8, 3, GridConstraints.ANCHOR_CENTER, GridConstraints.FILL_BOTH, GridConstraints.SIZEPOLICY_CAN_SHRINK | GridConstraints.SIZEPOLICY_CAN_GROW, GridConstraints.SIZEPOLICY_CAN_SHRINK | GridConstraints.SIZEPOLICY_CAN_GROW, new Dimension(450, -1), new Dimension(450, -1), null, 0, false));
        liveFeedText = new JTextPane();
        liveFeedText.setEditable(false);
        liveFeedText.setText("");
        liveFeedContainer.setViewportView(liveFeedText);
        liveFeedTitle = new JLabel();
        Font liveFeedTitleFont = this.$$$getFont$$$(null, Font.BOLD, 16, liveFeedTitle.getFont());
        if (liveFeedTitleFont != null) liveFeedTitle.setFont(liveFeedTitleFont);
        liveFeedTitle.setHorizontalAlignment(0);
        liveFeedTitle.setText("Scan logs");
        scanTab.add(liveFeedTitle, new GridConstraints(0, 1, 1, 2, GridConstraints.ANCHOR_WEST, GridConstraints.FILL_NONE, GridConstraints.SIZEPOLICY_CAN_SHRINK | GridConstraints.SIZEPOLICY_CAN_GROW, GridConstraints.SIZEPOLICY_FIXED, null, null, null, 0, false));
        liveFeedDiffCount = new JLabel();
        liveFeedDiffCount.setText("");
        scanTab.add(liveFeedDiffCount, new GridConstraints(9, 2, 1, 2, GridConstraints.ANCHOR_EAST, GridConstraints.FILL_NONE, GridConstraints.SIZEPOLICY_FIXED, GridConstraints.SIZEPOLICY_FIXED, null, null, null, 0, false));
        scanButton = new JButton();
        scanButton.setText("Full scan");
        scanTab.add(scanButton, new GridConstraints(6, 0, 4, 1, GridConstraints.ANCHOR_CENTER, GridConstraints.FILL_HORIZONTAL, GridConstraints.SIZEPOLICY_CAN_SHRINK | GridConstraints.SIZEPOLICY_CAN_GROW, GridConstraints.SIZEPOLICY_FIXED, null, null, null, 0, false));
        clearFeedButton = new JButton();
        clearFeedButton.setText("Clear feed");
        scanTab.add(clearFeedButton, new GridConstraints(0, 3, 1, 1, GridConstraints.ANCHOR_EAST, GridConstraints.FILL_NONE, GridConstraints.SIZEPOLICY_CAN_SHRINK | GridConstraints.SIZEPOLICY_CAN_GROW, GridConstraints.SIZEPOLICY_FIXED, null, null, null, 0, false));
        filesTab = new JPanel();
        filesTab.setLayout(new GridLayoutManager(2, 1, new Insets(10, 10, 10, 10), -1, -1));
        tabbedPane.addTab("\uD83D\uDCC1 Files", filesTab);
        final JSplitPane splitPane2 = new JSplitPane();
        filesTab.add(splitPane2, new GridConstraints(1, 0, 1, 1, GridConstraints.ANCHOR_CENTER, GridConstraints.FILL_BOTH, GridConstraints.SIZEPOLICY_CAN_SHRINK | GridConstraints.SIZEPOLICY_CAN_GROW, GridConstraints.SIZEPOLICY_CAN_SHRINK | GridConstraints.SIZEPOLICY_CAN_GROW, null, new Dimension(200, 200), null, 0, false));
        final JScrollPane scrollPane4 = new JScrollPane();
        splitPane2.setLeftComponent(scrollPane4);
        filesTable = new JTable();
        scrollPane4.setViewportView(filesTable);
        final JPanel panel3 = new JPanel();
        panel3.setLayout(new GridLayoutManager(1, 1, new Insets(0, 0, 0, 0), -1, -1));
        splitPane2.setRightComponent(panel3);
        final JSplitPane splitPane3 = new JSplitPane();
        splitPane3.setOrientation(0);
        panel3.add(splitPane3, new GridConstraints(0, 0, 1, 1, GridConstraints.ANCHOR_CENTER, GridConstraints.FILL_BOTH, GridConstraints.SIZEPOLICY_CAN_SHRINK | GridConstraints.SIZEPOLICY_CAN_GROW, GridConstraints.SIZEPOLICY_CAN_SHRINK | GridConstraints.SIZEPOLICY_CAN_GROW, null, new Dimension(200, 200), null, 0, false));
        final JScrollPane scrollPane5 = new JScrollPane();
        splitPane3.setLeftComponent(scrollPane5);
        fileSummaryTable = new JTable();
        scrollPane5.setViewportView(fileSummaryTable);
        final JScrollPane scrollPane6 = new JScrollPane();
        splitPane3.setRightComponent(scrollPane6);
        scanSummaryDetails = new JTextPane();
        scanSummaryDetails.setEditable(false);
        scrollPane6.setViewportView(scanSummaryDetails);
        final JPanel panel4 = new JPanel();
        panel4.setLayout(new GridLayoutManager(5, 2, new Insets(0, 0, 0, 0), -1, -1));
        filesTab.add(panel4, new GridConstraints(0, 0, 1, 1, GridConstraints.ANCHOR_NORTH, GridConstraints.FILL_HORIZONTAL, GridConstraints.SIZEPOLICY_CAN_SHRINK | GridConstraints.SIZEPOLICY_CAN_GROW, GridConstraints.SIZEPOLICY_CAN_SHRINK | GridConstraints.SIZEPOLICY_CAN_GROW, null, null, null, 0, true));
        fileSearchField = new JTextField();
        panel4.add(fileSearchField, new GridConstraints(1, 0, 1, 2, GridConstraints.ANCHOR_WEST, GridConstraints.FILL_HORIZONTAL, GridConstraints.SIZEPOLICY_WANT_GROW, GridConstraints.SIZEPOLICY_FIXED, null, new Dimension(150, -1), null, 0, false));
        final JLabel label5 = new JLabel();
        label5.setText("Search for file");
        panel4.add(label5, new GridConstraints(0, 0, 1, 2, GridConstraints.ANCHOR_WEST, GridConstraints.FILL_NONE, GridConstraints.SIZEPOLICY_FIXED, GridConstraints.SIZEPOLICY_FIXED, null, null, null, 0, false));
        searchContainingCheckBox = new JCheckBox();
        searchContainingCheckBox.setText("File name contains");
        panel4.add(searchContainingCheckBox, new GridConstraints(2, 0, 1, 1, GridConstraints.ANCHOR_WEST, GridConstraints.FILL_NONE, GridConstraints.SIZEPOLICY_CAN_SHRINK | GridConstraints.SIZEPOLICY_CAN_GROW, GridConstraints.SIZEPOLICY_FIXED, null, null, null, 0, false));
        descendingCheckBox = new JCheckBox();
        descendingCheckBox.setText("Descending");
        panel4.add(descendingCheckBox, new GridConstraints(3, 0, 1, 1, GridConstraints.ANCHOR_WEST, GridConstraints.FILL_NONE, GridConstraints.SIZEPOLICY_CAN_SHRINK | GridConstraints.SIZEPOLICY_CAN_GROW, GridConstraints.SIZEPOLICY_FIXED, null, null, null, 0, false));
        searchResultCount = new JLabel();
        searchResultCount.setText("");
        panel4.add(searchResultCount, new GridConstraints(4, 0, 1, 1, GridConstraints.ANCHOR_WEST, GridConstraints.FILL_NONE, GridConstraints.SIZEPOLICY_FIXED, GridConstraints.SIZEPOLICY_FIXED, null, null, null, 0, false));
        checksumTab = new JPanel();
        checksumTab.setLayout(new GridLayoutManager(2, 1, new Insets(10, 10, 10, 10), -1, -1));
        tabbedPane.addTab("#\uFE0F\u20E3 Checksum", checksumTab);
        final JSplitPane splitPane6 = new JSplitPane();
        checksumTab.add(splitPane6, new GridConstraints(1, 0, 1, 1, GridConstraints.ANCHOR_CENTER, GridConstraints.FILL_BOTH, GridConstraints.SIZEPOLICY_CAN_SHRINK | GridConstraints.SIZEPOLICY_CAN_GROW, GridConstraints.SIZEPOLICY_CAN_SHRINK | GridConstraints.SIZEPOLICY_CAN_GROW, null, new Dimension(200, 200), null, 0, false));
        final JScrollPane scrollPane10 = new JScrollPane();
        splitPane6.setLeftComponent(scrollPane10);
        checksumFilesTable = new JTable();
        scrollPane10.setViewportView(checksumFilesTable);
        final JPanel panel8 = new JPanel();
        panel8.setLayout(new GridLayoutManager(1, 1, new Insets(0, 0, 0, 0), -1, -1));
        splitPane6.setRightComponent(panel8);
        final JSplitPane splitPane7 = new JSplitPane();
        splitPane7.setOrientation(0);
        panel8.add(splitPane7, new GridConstraints(0, 0, 1, 1, GridConstraints.ANCHOR_CENTER, GridConstraints.FILL_BOTH, GridConstraints.SIZEPOLICY_CAN_SHRINK | GridConstraints.SIZEPOLICY_CAN_GROW, GridConstraints.SIZEPOLICY_CAN_SHRINK | GridConstraints.SIZEPOLICY_CAN_GROW, null, new Dimension(200, 200), null, 0, false));
        final JScrollPane scrollPane11 = new JScrollPane();
        splitPane7.setLeftComponent(scrollPane11);
        checksumFileSummaryTable = new JTable();
        scrollPane11.setViewportView(checksumFileSummaryTable);
        final JScrollPane scrollPane12 = new JScrollPane();
        splitPane7.setRightComponent(scrollPane12);
        checksumSummaryDetails = new JTextPane();
        checksumSummaryDetails.setEditable(false);
        scrollPane12.setViewportView(checksumSummaryDetails);
        final JPanel panel9 = new JPanel();
        panel9.setLayout(new GridLayoutManager(6, 1, new Insets(0, 0, 0, 0), -1, -1));
        checksumTab.add(panel9, new GridConstraints(0, 0, 1, 1, GridConstraints.ANCHOR_NORTH, GridConstraints.FILL_HORIZONTAL, GridConstraints.SIZEPOLICY_CAN_SHRINK | GridConstraints.SIZEPOLICY_CAN_GROW, GridConstraints.SIZEPOLICY_CAN_SHRINK | GridConstraints.SIZEPOLICY_CAN_GROW, null, null, null, 0, true));
        final JLabel label12 = new JLabel();
        label12.setText("Search for checksum");
        panel9.add(label12, new GridConstraints(0, 0, 1, 1, GridConstraints.ANCHOR_WEST, GridConstraints.FILL_NONE, GridConstraints.SIZEPOLICY_FIXED, GridConstraints.SIZEPOLICY_FIXED, null, null, null, 0, false));
        checksumSearchField = new JTextField();
        panel9.add(checksumSearchField, new GridConstraints(1, 0, 1, 1, GridConstraints.ANCHOR_WEST, GridConstraints.FILL_HORIZONTAL, GridConstraints.SIZEPOLICY_WANT_GROW, GridConstraints.SIZEPOLICY_FIXED, null, new Dimension(150, -1), null, 0, false));
        searchAllHashesRadioButton = new JRadioButton();
        searchAllHashesRadioButton.setText("Search all hashes (slower)");
        panel9.add(searchAllHashesRadioButton, new GridConstraints(2, 0, 1, 1, GridConstraints.ANCHOR_WEST, GridConstraints.FILL_NONE, GridConstraints.SIZEPOLICY_CAN_SHRINK | GridConstraints.SIZEPOLICY_CAN_GROW, GridConstraints.SIZEPOLICY_FIXED, null, null, null, 0, false));
        final JPanel panel10 = new JPanel();
        panel10.setLayout(new GridLayoutManager(1, 5, new Insets(0, 0, 0, 0), -1, -1));
        panel9.add(panel10, new GridConstraints(3, 0, 1, 1, GridConstraints.ANCHOR_CENTER, GridConstraints.FILL_BOTH, GridConstraints.SIZEPOLICY_CAN_SHRINK | GridConstraints.SIZEPOLICY_CAN_GROW, GridConstraints.SIZEPOLICY_CAN_SHRINK | GridConstraints.SIZEPOLICY_CAN_GROW, null, null, null, 0, false));
        final JLabel label13 = new JLabel();
        label13.setText("Search specific hash (faster):");
        panel10.add(label13, new GridConstraints(0, 0, 1, 1, GridConstraints.ANCHOR_WEST, GridConstraints.FILL_NONE, GridConstraints.SIZEPOLICY_FIXED, GridConstraints.SIZEPOLICY_FIXED, null, null, null, 0, false));
        sha256RadioButton = new JRadioButton();
        sha256RadioButton.setText("SHA-256");
        panel10.add(sha256RadioButton, new GridConstraints(0, 1, 1, 1, GridConstraints.ANCHOR_WEST, GridConstraints.FILL_NONE, GridConstraints.SIZEPOLICY_CAN_SHRINK | GridConstraints.SIZEPOLICY_CAN_GROW, GridConstraints.SIZEPOLICY_FIXED, null, null, null, 0, false));
        sha3RadioButton = new JRadioButton();
        sha3RadioButton.setText("SHA-3");
        panel10.add(sha3RadioButton, new GridConstraints(0, 2, 1, 1, GridConstraints.ANCHOR_WEST, GridConstraints.FILL_NONE, GridConstraints.SIZEPOLICY_CAN_SHRINK | GridConstraints.SIZEPOLICY_CAN_GROW, GridConstraints.SIZEPOLICY_FIXED, null, null, null, 0, false));
        blake2bRadioButton = new JRadioButton();
        blake2bRadioButton.setText("BLAKE2b");
        panel10.add(blake2bRadioButton, new GridConstraints(0, 3, 1, 1, GridConstraints.ANCHOR_WEST, GridConstraints.FILL_NONE, GridConstraints.SIZEPOLICY_CAN_SHRINK | GridConstraints.SIZEPOLICY_CAN_GROW, GridConstraints.SIZEPOLICY_FIXED, null, null, null, 0, false));
        final Spacer spacer2 = new Spacer();
        panel10.add(spacer2, new GridConstraints(0, 4, 1, 1, GridConstraints.ANCHOR_CENTER, GridConstraints.FILL_HORIZONTAL, GridConstraints.SIZEPOLICY_WANT_GROW, 1, null, null, null, 0, false));
        checksumHelpLabel = new JLabel();
        checksumHelpLabel.setText("");
        panel9.add(checksumHelpLabel, new GridConstraints(4, 0, 1, 1, GridConstraints.ANCHOR_WEST, GridConstraints.FILL_NONE, GridConstraints.SIZEPOLICY_FIXED, GridConstraints.SIZEPOLICY_FIXED, null, null, null, 0, false));
        checksumResultCount = new JLabel();
        checksumResultCount.setText("");
        panel9.add(checksumResultCount, new GridConstraints(5, 0, 1, 1, GridConstraints.ANCHOR_WEST, GridConstraints.FILL_NONE, GridConstraints.SIZEPOLICY_FIXED, GridConstraints.SIZEPOLICY_FIXED, null, null, null, 0, false));
        recentDiffsTab = new JPanel();
        recentDiffsTab.setLayout(new GridLayoutManager(3, 1, new Insets(10, 10, 10, 10), -1, -1));
        tabbedPane.addTab("⚠\uFE0F Recent diffs", recentDiffsTab);
        final JSplitPane splitPane4 = new JSplitPane();
        recentDiffsTab.add(splitPane4, new GridConstraints(2, 0, 1, 1, GridConstraints.ANCHOR_CENTER, GridConstraints.FILL_BOTH, GridConstraints.SIZEPOLICY_CAN_SHRINK | GridConstraints.SIZEPOLICY_CAN_GROW, GridConstraints.SIZEPOLICY_CAN_SHRINK | GridConstraints.SIZEPOLICY_CAN_GROW, null, new Dimension(200, 200), null, 0, false));
        final JScrollPane scrollPane7 = new JScrollPane();
        splitPane4.setLeftComponent(scrollPane7);
        diffTable = new JTable();
        diffTable.setAutoResizeMode(4);
        diffTable.setFillsViewportHeight(true);
        scrollPane7.setViewportView(diffTable);
        final JScrollPane scrollPane8 = new JScrollPane();
        splitPane4.setRightComponent(scrollPane8);
        diffDetails = new JTextPane();
        scrollPane8.setViewportView(diffDetails);
        final JLabel label6 = new JLabel();
        Font label6Font = this.$$$getFont$$$(null, Font.BOLD, 16, label6.getFont());
        if (label6Font != null) label6.setFont(label6Font);
        label6.setText("Most recently detected diffs");
        recentDiffsTab.add(label6, new GridConstraints(0, 0, 1, 1, GridConstraints.ANCHOR_WEST, GridConstraints.FILL_NONE, GridConstraints.SIZEPOLICY_FIXED, GridConstraints.SIZEPOLICY_FIXED, null, null, null, 0, false));
        diffsCountLabel = new JLabel();
        diffsCountLabel.setText("Label");
        recentDiffsTab.add(diffsCountLabel, new GridConstraints(1, 0, 1, 1, GridConstraints.ANCHOR_WEST, GridConstraints.FILL_NONE, GridConstraints.SIZEPOLICY_FIXED, GridConstraints.SIZEPOLICY_FIXED, null, null, null, 0, false));
        settingsTab = new JPanel();
        settingsTab.setLayout(new GridLayoutManager(4, 1, new Insets(10, 10, 10, 10), -1, -1));
        tabbedPane.addTab("⚙\uFE0F Settings", settingsTab);
        final JSplitPane splitPane5 = new JSplitPane();
        settingsTab.add(splitPane5, new GridConstraints(0, 0, 4, 1, GridConstraints.ANCHOR_CENTER, GridConstraints.FILL_BOTH, GridConstraints.SIZEPOLICY_CAN_SHRINK | GridConstraints.SIZEPOLICY_CAN_GROW, GridConstraints.SIZEPOLICY_CAN_SHRINK | GridConstraints.SIZEPOLICY_CAN_GROW, null, new Dimension(200, 200), null, 0, false));
        final JPanel panel5 = new JPanel();
        panel5.setLayout(new GridLayoutManager(7, 1, new Insets(0, 0, 0, 0), -1, -1));
        splitPane5.setLeftComponent(panel5);
        final JLabel label7 = new JLabel();
        Font label7Font = this.$$$getFont$$$(null, Font.BOLD, 14, label7.getFont());
        if (label7Font != null) label7.setFont(label7Font);
        label7.setText("Settings");
        panel5.add(label7, new GridConstraints(0, 0, 1, 1, GridConstraints.ANCHOR_WEST, GridConstraints.FILL_NONE, GridConstraints.SIZEPOLICY_FIXED, GridConstraints.SIZEPOLICY_FIXED, null, null, null, 0, false));
        final Spacer spacer1 = new Spacer();
        panel5.add(spacer1, new GridConstraints(4, 0, 1, 1, GridConstraints.ANCHOR_CENTER, GridConstraints.FILL_VERTICAL, 1, GridConstraints.SIZEPOLICY_WANT_GROW, null, null, null, 0, false));
        themePicker = new JComboBox();
        panel5.add(themePicker, new GridConstraints(2, 0, 1, 1, GridConstraints.ANCHOR_WEST, GridConstraints.FILL_HORIZONTAL, GridConstraints.SIZEPOLICY_CAN_GROW, GridConstraints.SIZEPOLICY_FIXED, null, null, null, 0, false));
        restartButton = new JButton();
        restartButton.setText("Restart");
        panel5.add(restartButton, new GridConstraints(5, 0, 1, 1, GridConstraints.ANCHOR_CENTER, GridConstraints.FILL_HORIZONTAL, GridConstraints.SIZEPOLICY_CAN_SHRINK | GridConstraints.SIZEPOLICY_CAN_GROW, GridConstraints.SIZEPOLICY_FIXED, null, null, null, 0, false));
        final JLabel label8 = new JLabel();
        label8.setText("© 2026 PWSS ORG");
        panel5.add(label8, new GridConstraints(6, 0, 1, 1, GridConstraints.ANCHOR_CENTER, GridConstraints.FILL_NONE, GridConstraints.SIZEPOLICY_FIXED, GridConstraints.SIZEPOLICY_FIXED, null, null, null, 0, false));
        final JPanel panel6 = new JPanel();
        panel6.setLayout(new GridLayoutManager(9, 1, new Insets(0, 0, 0, 0), -1, -1));
        panel5.add(panel6, new GridConstraints(3, 0, 1, 1, GridConstraints.ANCHOR_CENTER, GridConstraints.FILL_BOTH, GridConstraints.SIZEPOLICY_CAN_SHRINK | GridConstraints.SIZEPOLICY_CAN_GROW, GridConstraints.SIZEPOLICY_CAN_SHRINK | GridConstraints.SIZEPOLICY_CAN_GROW, null, null, null, 0, false));
        showSplashScreenCheckBox = new JCheckBox();
        showSplashScreenCheckBox.setText("Show splash screen");
        panel6.add(showSplashScreenCheckBox, new GridConstraints(0, 0, 1, 1, GridConstraints.ANCHOR_WEST, GridConstraints.FILL_NONE, GridConstraints.SIZEPOLICY_CAN_SHRINK | GridConstraints.SIZEPOLICY_CAN_GROW, GridConstraints.SIZEPOLICY_FIXED, null, null, null, 0, false));
        maxHashExtractionFileSizeSlider = new JSlider();
        maxHashExtractionFileSizeSlider.setMajorTickSpacing(5120);
        maxHashExtractionFileSizeSlider.setMaximum(102400);
        maxHashExtractionFileSizeSlider.setMinimum(100);
        maxHashExtractionFileSizeSlider.setMinorTickSpacing(1024);
        maxHashExtractionFileSizeSlider.setPaintLabels(false);
        maxHashExtractionFileSizeSlider.setPaintTicks(true);
        maxHashExtractionFileSizeSlider.setPaintTrack(true);
        maxHashExtractionFileSizeSlider.setSnapToTicks(true);
        panel6.add(maxHashExtractionFileSizeSlider, new GridConstraints(4, 0, 1, 1, GridConstraints.ANCHOR_WEST, GridConstraints.FILL_HORIZONTAL, GridConstraints.SIZEPOLICY_WANT_GROW, GridConstraints.SIZEPOLICY_FIXED, null, null, null, 0, false));
        final JLabel label9 = new JLabel();
        label9.setText("Max hash extraction file size (MB)");
        panel6.add(label9, new GridConstraints(2, 0, 1, 1, GridConstraints.ANCHOR_WEST, GridConstraints.FILL_NONE, GridConstraints.SIZEPOLICY_FIXED, GridConstraints.SIZEPOLICY_FIXED, null, null, null, 0, false));
        final JSeparator separator1 = new JSeparator();
        panel6.add(separator1, new GridConstraints(1, 0, 1, 1, GridConstraints.ANCHOR_CENTER, GridConstraints.FILL_BOTH, GridConstraints.SIZEPOLICY_WANT_GROW, GridConstraints.SIZEPOLICY_WANT_GROW, null, null, null, 0, false));
        maxHashExtractionFileSizeValueLabel = new JLabel();
        maxHashExtractionFileSizeValueLabel.setText("Selected:");
        panel6.add(maxHashExtractionFileSizeValueLabel, new GridConstraints(3, 0, 1, 1, GridConstraints.ANCHOR_WEST, GridConstraints.FILL_NONE, GridConstraints.SIZEPOLICY_FIXED, GridConstraints.SIZEPOLICY_FIXED, null, null, null, 0, false));
        maxHashExtractionFileSizeUnlimitedCheckbox = new JCheckBox();
        maxHashExtractionFileSizeUnlimitedCheckbox.setText("Unlimited");
        panel6.add(maxHashExtractionFileSizeUnlimitedCheckbox, new GridConstraints(5, 0, 1, 1, GridConstraints.ANCHOR_WEST, GridConstraints.FILL_NONE, GridConstraints.SIZEPOLICY_CAN_SHRINK | GridConstraints.SIZEPOLICY_CAN_GROW, GridConstraints.SIZEPOLICY_FIXED, null, null, null, 0, false));
        final JSeparator separator2 = new JSeparator();
        panel6.add(separator2, new GridConstraints(6, 0, 1, 1, GridConstraints.ANCHOR_CENTER, GridConstraints.FILL_BOTH, GridConstraints.SIZEPOLICY_WANT_GROW, GridConstraints.SIZEPOLICY_WANT_GROW, null, null, null, 0, false));
        
        label12.setText("Hash diff display");
        label12.setToolTipText("Which hash differences are shown when a file that failed its integrity check is selected");
        panel6.add(label12, new GridConstraints(7, 0, 1, 1, GridConstraints.ANCHOR_WEST, GridConstraints.FILL_NONE, GridConstraints.SIZEPOLICY_FIXED, GridConstraints.SIZEPOLICY_FIXED, null, null, null, 0, false));
        hashDiffDisplayPicker = new JComboBox();
        hashDiffDisplayPicker.setToolTipText("Display only: all hashes are still calculated and checked during scans");
        panel6.add(hashDiffDisplayPicker, new GridConstraints(8, 0, 1, 1, GridConstraints.ANCHOR_WEST, GridConstraints.FILL_HORIZONTAL, GridConstraints.SIZEPOLICY_CAN_GROW, GridConstraints.SIZEPOLICY_FIXED, null, null, null, 0, false));
        final JLabel label10 = new JLabel();
        label10.setText("Theme");
        panel5.add(label10, new GridConstraints(1, 0, 1, 1, GridConstraints.ANCHOR_WEST, GridConstraints.FILL_NONE, GridConstraints.SIZEPOLICY_FIXED, GridConstraints.SIZEPOLICY_FIXED, null, null, null, 0, false));
        final JPanel panel7 = new JPanel();
        panel7.setLayout(new GridLayoutManager(2, 1, new Insets(0, 0, 0, 0), -1, -1));
        splitPane5.setRightComponent(panel7);
        final JScrollPane scrollPane9 = new JScrollPane();
        panel7.add(scrollPane9, new GridConstraints(1, 0, 1, 1, GridConstraints.ANCHOR_CENTER, GridConstraints.FILL_BOTH, GridConstraints.SIZEPOLICY_CAN_SHRINK | GridConstraints.SIZEPOLICY_CAN_GROW, GridConstraints.SIZEPOLICY_CAN_SHRINK | GridConstraints.SIZEPOLICY_CAN_GROW, null, null, null, 0, false));
        quarantineTable = new JTable();
        scrollPane9.setViewportView(quarantineTable);
        final JLabel label11 = new JLabel();
        Font label11Font = this.$$$getFont$$$(null, Font.BOLD, 14, label11.getFont());
        if (label11Font != null) label11.setFont(label11Font);
        label11.setText("Quarantined files");
        panel7.add(label11, new GridConstraints(0, 0, 1, 1, GridConstraints.ANCHOR_WEST, GridConstraints.FILL_NONE, GridConstraints.SIZEPOLICY_FIXED, GridConstraints.SIZEPOLICY_FIXED, null, null, null, 0, false));
        scanProgressContainer = new JPanel();
        scanProgressContainer.setLayout(new GridLayoutManager(1, 2, new Insets(10, 10, 10, 10), -1, -1));
        rootPanel.add(scanProgressContainer, new GridConstraints(0, 0, 1, 1, GridConstraints.ANCHOR_CENTER, GridConstraints.FILL_BOTH, GridConstraints.SIZEPOLICY_FIXED, GridConstraints.SIZEPOLICY_CAN_SHRINK | GridConstraints.SIZEPOLICY_CAN_GROW, null, null, null, 0, true));
        scanProgress = new JProgressBar();
        scanProgress.setIndeterminate(true);
        scanProgressContainer.add(scanProgress, new GridConstraints(0, 1, 1, 1, GridConstraints.ANCHOR_CENTER, GridConstraints.FILL_HORIZONTAL, GridConstraints.SIZEPOLICY_WANT_GROW, GridConstraints.SIZEPOLICY_FIXED, null, null, null, 0, false));
        scanProgressLabel = new JLabel();
        scanProgressLabel.setText("Scan in progress");
        scanProgressContainer.add(scanProgressLabel, new GridConstraints(0, 0, 1, 1, GridConstraints.ANCHOR_WEST, GridConstraints.FILL_NONE, GridConstraints.SIZEPOLICY_FIXED, GridConstraints.SIZEPOLICY_FIXED, null, null, null, 0, false));
        ButtonGroup buttonGroup;
        buttonGroup = new ButtonGroup();
        buttonGroup.add(searchAllHashesRadioButton);
        buttonGroup.add(sha256RadioButton);
        buttonGroup.add(sha3RadioButton);
        buttonGroup.add(blake2bRadioButton);
    }

    /**
     * @noinspection ALL
     */
    private Font $$$getFont$$$(String fontName, int style, int size, Font currentFont) {
        if (currentFont == null) return null;
        String resultName;
        if (fontName == null) {
            resultName = currentFont.getName();
        } else {
            Font testFont = new Font(fontName, Font.PLAIN, 10);
            if (testFont.canDisplay('a') && testFont.canDisplay('1')) {
                resultName = fontName;
            } else {
                resultName = currentFont.getName();
            }
        }
        Font font = new Font(resultName, style >= 0 ? style : currentFont.getStyle(), size >= 0 ? size : currentFont.getSize());
        boolean isMac = System.getProperty("os.name", "").toLowerCase(Locale.ENGLISH).startsWith("mac");
        Font fontWithFallback = isMac ? new Font(font.getFamily(), font.getStyle(), font.getSize()) : new StyleContext().getFont(font.getFamily(), font.getStyle(), font.getSize());
        return fontWithFallback instanceof FontUIResource ? fontWithFallback : new FontUIResource(fontWithFallback);
    }

    /**
     * @noinspection ALL
     */
    public JComponent $$$getRootComponent$$$() {
        return rootPanel;
    }

}
