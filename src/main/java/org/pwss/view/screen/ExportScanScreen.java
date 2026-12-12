package org.pwss.view.screen;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.LayoutManager;
import java.util.Calendar;
import java.util.Date;
import java.util.EnumMap;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JToggleButton;
import javax.swing.ListSelectionModel;
import javax.swing.SpinnerDateModel;
import org.pwss.export.ExportFormat;
import org.pwss.util.StringConstants;
import org.pwss.view.component.Card;
import org.pwss.view.theme.AppIcons;
import org.pwss.view.theme.Palette;
import org.pwss.view.theme.TableStyle;
import org.pwss.view.theme.UiStyle;

/**
 * The "Export scan results" dialog: pick a scan of a monitored directory (the
 * newest ones, or those in a date range), a file format and a destination.
 * <p>
 * Unlike the older screens this one is laid out in code; it has no
 * GUI-designer form.
 */
public class ExportScanScreen extends BaseScreen {

    /**
     * Width of the form, in pixels.
     */
    private static final int FORM_WIDTH = 680;

    /**
     * Number of table rows visible without scrolling.
     */
    private static final int VISIBLE_ROWS = 6;

    private static final String CARD_RECENT = "recent";
    private static final String CARD_RANGE = "range";

    private final JPanel container;

    private final JLabel directoryLabel = new JLabel();
    private final JToggleButton recentToggle = new JToggleButton(StringConstants.EXPORT_MODE_RECENT);
    private final JToggleButton rangeToggle = new JToggleButton(StringConstants.EXPORT_MODE_RANGE);
    private final JSpinner fromSpinner = dateSpinner();
    private final JSpinner toSpinner = dateSpinner();
    private final JButton findButton = new JButton(StringConstants.EXPORT_FIND_SCANS);
    private final JPanel modeCards = new JPanel(new CardLayout());
    private final JLabel resultLabel = UiStyle.mutedLabel(" ");
    private final JProgressBar loadingBar = new JProgressBar();
    private final JTable scanTable = new JTable();
    private final Map<ExportFormat, JToggleButton> formatButtons = new EnumMap<>(ExportFormat.class);
    private final JLabel formatDescription = UiStyle.mutedLabel(" ");
    private final JLabel pathLabel = new JLabel();
    private final JButton browseButton = new JButton(StringConstants.EXPORT_BROWSE);
    private final JCheckBox openAfterExportCheckBox = new JCheckBox(StringConstants.EXPORT_OPEN_AFTER);
    private final JLabel statusLabel = UiStyle.mutedLabel(" ");
    private final JButton cancelButton = new JButton(StringConstants.GENERIC_CLOSE);
    private final JButton exportButton = new JButton(StringConstants.EXPORT_BUTTON);

    /**
     * Creates the screen.
     */
    public ExportScanScreen() {
        // Header
        JLabel tile = new JLabel(AppIcons.tile(AppIcons.Glyph.FILE, () -> Palette.hue(Palette.VIOLET), 48));
        JLabel title = new JLabel(StringConstants.EXPORT_TITLE);
        title.setFont(UiStyle.font("h2.font"));
        directoryLabel.setIcon(AppIcons.of(AppIcons.Glyph.FOLDER));
        directoryLabel.setIconTextGap(8);
        UiStyle.styleClass(directoryLabel, UiStyle.MUTED);
        JPanel titles = transparent(null);
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));
        titles.add(title);
        titles.add(Box.createVerticalStrut(4));
        titles.add(directoryLabel);
        JPanel header = transparent(new BorderLayout(16, 0));
        header.add(tile, BorderLayout.LINE_START);
        header.add(titles, BorderLayout.CENTER);

        // 1. Scan
        ButtonGroup modeGroup = new ButtonGroup();
        modeGroup.add(recentToggle);
        modeGroup.add(rangeToggle);
        recentToggle.setSelected(true);
        recentToggle.setIcon(AppIcons.of(AppIcons.Glyph.CLOCK));
        rangeToggle.setIcon(AppIcons.of(AppIcons.Glyph.LIST));
        JPanel modeRow = transparent(new FlowLayout(FlowLayout.LEADING, 6, 0));
        modeRow.add(recentToggle);
        modeRow.add(rangeToggle);

        JPanel recentCard = transparent(new BorderLayout());
        recentCard.add(UiStyle.mutedLabel(StringConstants.EXPORT_RECENT_HINT), BorderLayout.CENTER);
        JPanel rangeCard = transparent(new FlowLayout(FlowLayout.LEADING, 8, 0));
        rangeCard.add(new JLabel(StringConstants.EXPORT_FROM));
        rangeCard.add(fromSpinner);
        rangeCard.add(new JLabel(StringConstants.EXPORT_TO));
        rangeCard.add(toSpinner);
        rangeCard.add(findButton);
        modeCards.setOpaque(false);
        modeCards.add(recentCard, CARD_RECENT);
        modeCards.add(rangeCard, CARD_RANGE);

        JPanel modeBar = transparent(new BorderLayout(12, 0));
        modeBar.add(modeRow, BorderLayout.LINE_START);
        modeBar.add(modeCards, BorderLayout.CENTER);

        loadingBar.setIndeterminate(true);
        loadingBar.setVisible(false);
        loadingBar.setPreferredSize(new Dimension(120, 6));
        JPanel resultRow = transparent(new BorderLayout(10, 0));
        resultRow.add(resultLabel, BorderLayout.CENTER);
        resultRow.add(loadingBar, BorderLayout.LINE_END);

        TableStyle.install(scanTable);
        scanTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        scanTable.setAutoCreateRowSorter(false);
        JScrollPane tableScroll = new JScrollPane(scanTable);
        UiStyle.styleScrollPane(tableScroll);
        tableScroll.setPreferredSize(new Dimension(FORM_WIDTH,
                TableStyle.ROW_HEIGHT * VISIBLE_ROWS + scanTable.getTableHeader().getPreferredSize().height + 8));

        // 2. Format
        ButtonGroup formatGroup = new ButtonGroup();
        JPanel formatRow = transparent(new FlowLayout(FlowLayout.LEADING, 6, 0));
        for (ExportFormat format : ExportFormat.values()) {
            JToggleButton button = new JToggleButton(format == ExportFormat.JSON
                    ? format.displayName() + "  " + StringConstants.EXPORT_RECOMMENDED
                    : format.displayName());
            button.setToolTipText(format.description());
            formatGroup.add(button);
            formatButtons.put(format, button);
            formatRow.add(button);
        }
        JPanel formatBar = transparent(new BorderLayout(14, 0));
        formatBar.add(formatRow, BorderLayout.LINE_START);
        formatBar.add(formatDescription, BorderLayout.CENTER);

        // 3. Destination
        JPanel pathWell = new JPanel(new BorderLayout());
        UiStyle.styleClass(pathWell, "well");
        pathWell.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        pathLabel.setIcon(AppIcons.of(AppIcons.Glyph.FILE));
        pathLabel.setIconTextGap(10);
        pathLabel.setMinimumSize(new Dimension(0, 0));
        pathLabel.setPreferredSize(new Dimension(0, 20));
        pathWell.add(pathLabel, BorderLayout.CENTER);
        JPanel pathRow = transparent(new BorderLayout(8, 0));
        pathRow.add(pathWell, BorderLayout.CENTER);
        pathRow.add(browseButton, BorderLayout.LINE_END);
        openAfterExportCheckBox.setOpaque(false);

        // Actions
        UiStyle.styleClass(exportButton, UiStyle.PRIMARY);
        exportButton.setIcon(AppIcons.of(AppIcons.Glyph.CHECK));
        JPanel buttons = transparent(new FlowLayout(FlowLayout.TRAILING, 8, 0));
        buttons.add(cancelButton);
        buttons.add(exportButton);
        JPanel actions = transparent(new BorderLayout(12, 0));
        actions.add(statusLabel, BorderLayout.CENTER);
        actions.add(buttons, BorderLayout.LINE_END);

        JPanel form = transparent(new GridBagLayout());
        form.setBorder(BorderFactory.createEmptyBorder(26, 32, 26, 32));
        int row = 0;
        addRow(form, header, row++, 0);
        addRow(form, Box.createHorizontalStrut(FORM_WIDTH), row++, 0);
        addRow(form, caption("1", StringConstants.EXPORT_SECTION_SCAN), row++, 22);
        addRow(form, modeBar, row++, 8);
        addRow(form, resultRow, row++, 10);
        addRow(form, tableScroll, row++, 6, true);
        addRow(form, caption("2", StringConstants.EXPORT_SECTION_FORMAT), row++, 20);
        addRow(form, formatBar, row++, 8);
        addRow(form, caption("3", StringConstants.EXPORT_SECTION_DESTINATION), row++, 20);
        addRow(form, pathRow, row++, 8);
        addRow(form, openAfterExportCheckBox, row++, 6);
        addRow(form, actions, row, 24);

        Card card = Card.gradient(new BorderLayout(), () -> Palette.hue(Palette.VIOLET), Palette::accent).arc(24);
        card.add(form, BorderLayout.CENTER);

        container = new JPanel(new BorderLayout());
        container.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        container.add(card, BorderLayout.CENTER);
    }

    /**
     * Shows the date range fields or the "most recent" hint.
     *
     * @param range true for the date range fields
     */
    public void showRangeMode(boolean range) {
        ((CardLayout) modeCards.getLayout()).show(modeCards, range ? CARD_RANGE : CARD_RECENT);
    }

    /**
     * Shows or hides the loading indicator.
     *
     * @param loading true while scans are being fetched
     */
    public void setLoading(boolean loading) {
        loadingBar.setVisible(loading);
        findButton.setEnabled(!loading);
        recentToggle.setEnabled(!loading);
        rangeToggle.setEnabled(!loading);
    }

    /**
     * Gives the scan table columns their widths. Call after setting a model.
     */
    public void applyScanColumnWidths() {
        int[] widths = { 200, 140, 130, 120, 80 };
        for (int i = 0; i < widths.length && i < scanTable.getColumnCount(); i++) {
            scanTable.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }
    }

    private static JLabel caption(String step, String text) {
        JLabel label = new JLabel(step + ".  " + text);
        label.setFont(UiStyle.font("semibold.font"));
        label.setIcon(AppIcons.bar(() -> Palette.hue(Palette.VIOLET)));
        label.setIconTextGap(10);
        return label;
    }

    private static JSpinner dateSpinner() {
        JSpinner spinner = new JSpinner(new SpinnerDateModel(new Date(), null, null, Calendar.DAY_OF_MONTH));
        spinner.setEditor(new JSpinner.DateEditor(spinner, "yyyy-MM-dd"));
        spinner.setPreferredSize(new Dimension(150, spinner.getPreferredSize().height));
        return spinner;
    }

    private static JPanel transparent(LayoutManager layout) {
        JPanel panel = layout != null ? new JPanel(layout) : new JPanel();
        panel.setOpaque(false);
        return panel;
    }

    private static void addRow(JPanel form, Component component, int row, int gapAbove) {
        addRow(form, component, row, gapAbove, false);
    }

    private static void addRow(JPanel form, Component component, int row, int gapAbove, boolean grow) {
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.gridx = 0;
        constraints.gridy = row;
        constraints.weightx = 1;
        constraints.weighty = grow ? 1 : 0;
        constraints.fill = grow ? GridBagConstraints.BOTH : GridBagConstraints.HORIZONTAL;
        constraints.insets = new Insets(gapAbove, 0, 0, 0);
        form.add(component, constraints);
    }

    public JLabel getDirectoryLabel() {
        return directoryLabel;
    }

    public JToggleButton getRecentToggle() {
        return recentToggle;
    }

    public JToggleButton getRangeToggle() {
        return rangeToggle;
    }

    public JSpinner getFromSpinner() {
        return fromSpinner;
    }

    public JSpinner getToSpinner() {
        return toSpinner;
    }

    public JButton getFindButton() {
        return findButton;
    }

    public JLabel getResultLabel() {
        return resultLabel;
    }

    public JTable getScanTable() {
        return scanTable;
    }

    public Map<ExportFormat, JToggleButton> getFormatButtons() {
        return formatButtons;
    }

    public JLabel getFormatDescription() {
        return formatDescription;
    }

    public JLabel getPathLabel() {
        return pathLabel;
    }

    public JButton getBrowseButton() {
        return browseButton;
    }

    public JCheckBox getOpenAfterExportCheckBox() {
        return openAfterExportCheckBox;
    }

    public JLabel getStatusLabel() {
        return statusLabel;
    }

    public JButton getCancelButton() {
        return cancelButton;
    }

    public JButton getExportButton() {
        return exportButton;
    }

    @Override
    public String getScreenName() {
        return StringConstants.EXPORT_TITLE;
    }

    @Override
    public JPanel getRootPanel() {
        return container;
    }
}
