package org.pwss.view.screen;

import com.intellij.uiDesigner.core.GridConstraints;
import com.intellij.uiDesigner.core.GridLayoutManager;
import java.awt.Dimension;
import java.awt.Insets;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextPane;
import org.pwss.view.component.ScanSummaryView;
import org.pwss.view.theme.AppIcons;
import org.pwss.view.theme.Palette;
import org.pwss.view.theme.UiStyle;

import com.formdev.flatlaf.FlatClientProperties;

/**
 * Screen class that represents the details of a scan, providing UI components
 * to display and interact with scan
 * data.
 */
public class ScanDetailsScreen extends BaseScreen {
    /**
     * Button to navigate back from this screen.
     */
    private JButton backButton;
    /**
     * Table to display scan summary information.
     */
    private JTable scanSummaryTable;
    /**
     * Root panel that contains all UI components of this screen.
     */
    private JPanel rootPanel;
    /**
     * Table to display differences (diffs) between scans.
     */
    private JTable diffTable;
    /**
     * Text pane to show detailed information about a selected scan summary.
     */
    private JTextPane scanSummaryDetails;
    /**
     * Card view replacing the designer's scan summary text pane.
     */
    private final ScanSummaryView scanSummaryView = new ScanSummaryView();
    /**
     * Card view replacing the designer's diff text pane.
     */
    private final ScanSummaryView diffView = new ScanSummaryView("Select a diff to see its details");
    /**
     * Text pane to show details of the differences (diffs) between scans.
     */
    private JTextPane diffDetails;
    /**
     * Label to display the count of differences (diffs) detected.
     */
    private JLabel diffsCountLabel;
    /**
     * The panel shown in the application window: a header with the back button
     * above the designer layout.
     */
    private JPanel container;

    /**
     * Creates the scan details screen and applies the application styling on top
     * of the designer generated layout.
     */
    public ScanDetailsScreen() {
        applyStyle();
    }

    /**
     * Moves the back button into a page header and themes the tabs.
     */
    private void applyStyle() {
        UiStyle.polish(rootPanel);
        UiStyle.find(rootPanel, JScrollPane.class, s -> s.getViewport().getView() == scanSummaryDetails)
                .ifPresent(scanSummaryView::installIn);
        UiStyle.find(rootPanel, JScrollPane.class, s -> s.getViewport().getView() == diffDetails)
                .ifPresent(diffView::installIn);

        // The back button moves from its full-width row at the bottom to the header
        rootPanel.remove(backButton.getParent());
        backButton.setIcon(AppIcons.of(AppIcons.Glyph.BACK));
        backButton.setToolTipText("Back to the home screen");

        UiStyle.find(rootPanel, JTabbedPane.class).ifPresent(tabs -> {
            tabs.setTitleAt(0, "Summaries");
            tabs.setIconAt(0, AppIcons.of(AppIcons.Glyph.LIST, 16, Palette.accent()));
            tabs.setTitleAt(1, "Diffs detected");
            tabs.setIconAt(1, AppIcons.of(AppIcons.Glyph.WARNING, 16, Palette.hue(Palette.ORANGE)));
            tabs.putClientProperty(FlatClientProperties.TABBED_PANE_SHOW_CONTENT_SEPARATOR, true);
        });
        UiStyle.styleClass(diffsCountLabel, UiStyle.MUTED);

        container = UiStyle.page("Scan details", "Every file covered by this scan and the diffs it detected.",
                rootPanel, backButton, AppIcons.Glyph.LIST, () -> Palette.hue(Palette.VIOLET));
    }

    @Override
    public String getScreenName() {
        return "Scan Details";
    }

    /**
     * Returns the back button component.
     *
     * @return The JButton instance used for navigating back
     */
    public JButton getBackButton() {
        return backButton;
    }

    /**
     * Returns the scan summary table component.
     *
     * @return The JTable instance displaying scan summaries
     */
    public JTable getScanSummaryTable() {
        return scanSummaryTable;
    }

    /**
     * Returns the root panel of this screen which contains all UI components.
     *
     * @return The JPanel instance representing the root panel
     */
    @Override
    public JPanel getRootPanel() {
        return container;
    }

    /**
     * Returns the differences (diffs) table component.
     *
     * @return The JTable instance displaying scan diffs
     */
    public JTable getDiffTable() {
        return diffTable;
    }

    /**
     * Returns the view used to display details of differences (diffs) between
     * scans.
     *
     * @return the diff view
     */
    public ScanSummaryView getDiffDetails() {
        return diffView;
    }

    /**
     * Returns the view used to display details about a selected scan summary.
     *
     * @return the scan summary view
     */
    public ScanSummaryView getScanSummaryDetails() {
        return scanSummaryView;
    }

    /**
     * Returns the label that displays the count of differences (diffs) detected.
     *
     * @return The JLabel instance showing the diffs count
     */
    public JLabel getDiffsCountLabel() {
        return diffsCountLabel;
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
        final JTabbedPane tabbedPane1 = new JTabbedPane();
        rootPanel.add(tabbedPane1, new GridConstraints(0, 0, 1, 1, GridConstraints.ANCHOR_CENTER, GridConstraints.FILL_BOTH, GridConstraints.SIZEPOLICY_CAN_SHRINK | GridConstraints.SIZEPOLICY_CAN_GROW, GridConstraints.SIZEPOLICY_CAN_SHRINK | GridConstraints.SIZEPOLICY_CAN_GROW, null, null, null, 0, false));
        final JPanel panel1 = new JPanel();
        panel1.setLayout(new GridLayoutManager(1, 1, new Insets(10, 10, 10, 10), -1, -1));
        tabbedPane1.addTab("\uD83D\uDCCB Summaries", null, panel1, "Here you can see file summaries");
        final JSplitPane splitPane1 = new JSplitPane();
        panel1.add(splitPane1, new GridConstraints(0, 0, 1, 1, GridConstraints.ANCHOR_CENTER, GridConstraints.FILL_BOTH, GridConstraints.SIZEPOLICY_CAN_SHRINK | GridConstraints.SIZEPOLICY_CAN_GROW, GridConstraints.SIZEPOLICY_CAN_SHRINK | GridConstraints.SIZEPOLICY_CAN_GROW, null, new Dimension(200, 200), null, 0, false));
        final JScrollPane scrollPane1 = new JScrollPane();
        splitPane1.setLeftComponent(scrollPane1);
        scanSummaryTable = new JTable();
        scrollPane1.setViewportView(scanSummaryTable);
        final JScrollPane scrollPane2 = new JScrollPane();
        splitPane1.setRightComponent(scrollPane2);
        scanSummaryDetails = new JTextPane();
        scanSummaryDetails.setEditable(false);
        scrollPane2.setViewportView(scanSummaryDetails);
        final JPanel panel2 = new JPanel();
        panel2.setLayout(new GridLayoutManager(2, 1, new Insets(10, 10, 10, 10), -1, -1));
        tabbedPane1.addTab("⚠\uFE0F Diffs detected", null, panel2, "Here you can see the diffs detected for the scan");
        final JSplitPane splitPane2 = new JSplitPane();
        panel2.add(splitPane2, new GridConstraints(1, 0, 1, 1, GridConstraints.ANCHOR_CENTER, GridConstraints.FILL_BOTH, GridConstraints.SIZEPOLICY_CAN_SHRINK | GridConstraints.SIZEPOLICY_CAN_GROW, GridConstraints.SIZEPOLICY_CAN_SHRINK | GridConstraints.SIZEPOLICY_CAN_GROW, null, new Dimension(200, 200), null, 0, false));
        final JScrollPane scrollPane3 = new JScrollPane();
        splitPane2.setLeftComponent(scrollPane3);
        diffTable = new JTable();
        scrollPane3.setViewportView(diffTable);
        final JScrollPane scrollPane4 = new JScrollPane();
        splitPane2.setRightComponent(scrollPane4);
        diffDetails = new JTextPane();
        diffDetails.setEditable(false);
        scrollPane4.setViewportView(diffDetails);
        diffsCountLabel = new JLabel();
        diffsCountLabel.setText("Label");
        panel2.add(diffsCountLabel, new GridConstraints(0, 0, 1, 1, GridConstraints.ANCHOR_WEST, GridConstraints.FILL_NONE, GridConstraints.SIZEPOLICY_FIXED, GridConstraints.SIZEPOLICY_FIXED, null, null, null, 0, false));
        final JPanel panel3 = new JPanel();
        panel3.setLayout(new GridLayoutManager(1, 1, new Insets(0, 10, 10, 10), -1, -1));
        rootPanel.add(panel3, new GridConstraints(1, 0, 1, 1, GridConstraints.ANCHOR_CENTER, GridConstraints.FILL_BOTH, GridConstraints.SIZEPOLICY_CAN_SHRINK | GridConstraints.SIZEPOLICY_CAN_GROW, GridConstraints.SIZEPOLICY_CAN_SHRINK | GridConstraints.SIZEPOLICY_CAN_GROW, null, null, null, 0, true));
        backButton = new JButton();
        backButton.setText("Back");
        panel3.add(backButton, new GridConstraints(0, 0, 1, 1, GridConstraints.ANCHOR_CENTER, GridConstraints.FILL_HORIZONTAL, GridConstraints.SIZEPOLICY_CAN_SHRINK | GridConstraints.SIZEPOLICY_CAN_GROW, GridConstraints.SIZEPOLICY_FIXED, null, null, null, 0, false));
    }

    /**
     * @noinspection ALL
     */
    public JComponent $$$getRootComponent$$$() {
        return rootPanel;
    }

}
