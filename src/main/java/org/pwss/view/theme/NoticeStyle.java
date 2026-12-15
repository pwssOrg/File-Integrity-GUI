package org.pwss.view.theme;

import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.Area;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.UIManager;
import javax.swing.border.AbstractBorder;

import com.formdev.flatlaf.FlatClientProperties;
import com.formdev.flatlaf.themes.FlatMacDarkLaf;
import com.formdev.flatlaf.util.UIScale;

/**
 * Themed look for the notifications card on the home screen.
 * <p>
 * Each theme gives the card its own character through the {@code App.notice*}
 * keys in the property files under {@code src/main/resources/org/pwss/theme}:
 * <ul>
 * <li><b>Dark</b> - "Midnight signal": a deep blue card lit by an amber-to-coral
 * signal stripe.</li>
 * <li><b>Light</b> - "Warm paper": a cream note with a sunset stripe and ink-brown
 * text.</li>
 * <li><b>Mac Light</b> - "Frosted aqua": an airy, blue-tinted glass card with a
 * cyan-to-indigo stripe.</li>
 * <li><b>PWSS Hash</b> - "Shield signal": a near-black card outlined in the
 * logo's red, with a red stripe and a monospace title like the wordmark.</li>
 * </ul>
 * The Mac Dark theme keeps its original banner look untouched.
 */
public final class NoticeStyle {

    /**
     * Corner radius of the card, in unscaled pixels.
     */
    private static final int ARC = 16;

    /**
     * Width of the coloured stripe on the leading edge, in unscaled pixels.
     */
    private static final int STRIPE_WIDTH = 5;

    private NoticeStyle() {
    }

    /**
     * @return true if the active theme keeps the original banner look (Mac Dark)
     */
    public static boolean usesClassicBanner() {
        return UIManager.getLookAndFeel() instanceof FlatMacDarkLaf;
    }

    /**
     * Styles the notifications card for the active theme.
     *
     * @param panel the notifications panel
     * @param title the "Notifications" heading
     * @param text  the text area holding the notification messages
     */
    public static void apply(JPanel panel, JLabel title, JTextArea text) {
        panel.putClientProperty(FlatClientProperties.STYLE,
                "arc: " + ARC + "; background: $App.noticeBackground");
        panel.setBorder(new NoticeBorder());

        if (title != null) {
            title.setForeground(color("App.noticeTitleForeground", Palette.accent()));
            title.setIcon(AppIcons.of(AppIcons.Glyph.CLOCK, 18, color("App.noticeStripeTop", Palette.accent())));
            title.setIconTextGap(10);

            // Optional: a theme may give the heading a font of its own
            Font titleFont = UIManager.getFont("App.noticeTitleFont");
            if (titleFont != null) {
                title.setFont(titleFont);
            }
        }

        text.setOpaque(false);
        text.setForeground(color("App.noticeForeground", UIManager.getColor("Label.foreground")));
        text.setMargin(new Insets(2, 30, 0, 2));
    }

    private static Color color(String key, Color fallback) {
        Color color = UIManager.getColor(key);
        return color != null ? color : fallback;
    }

    /**
     * Paints a hairline outline around the card and a gradient stripe along its
     * leading edge, clipped to the card's rounded shape.
     */
    private static final class NoticeBorder extends AbstractBorder {

        @Override
        public void paintBorder(Component c, Graphics g, int x, int y, int width, int height) {
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

                float arc = UIScale.scale((float) ARC);
                float stripe = UIScale.scale((float) STRIPE_WIDTH);
                Shape card = new RoundRectangle2D.Float(x, y, width, height, arc, arc);

                // Leading stripe, following the rounded corners of the card
                Color top = color("App.noticeStripeTop", Palette.accent());
                Color bottom = color("App.noticeStripeBottom", top);
                Area stripeArea = new Area(card);
                stripeArea.intersect(new Area(new Rectangle2D.Float(x, y, stripe, height)));
                g2.setPaint(new GradientPaint(x, y, top, x, y + height, bottom));
                g2.fill(stripeArea);

                // Hairline outline
                Color outline = UIManager.getColor("App.noticeBorderColor");
                if (outline != null) {
                    float lw = UIScale.scale(1f);
                    Area ring = new Area(card);
                    ring.subtract(new Area(new RoundRectangle2D.Float(x + lw, y + lw,
                            width - 2 * lw, height - 2 * lw, arc - lw, arc - lw)));
                    ring.subtract(stripeArea);
                    g2.setColor(outline);
                    g2.fill(ring);
                }
            } finally {
                g2.dispose();
            }
        }

        @Override
        public Insets getBorderInsets(Component c) {
            return getBorderInsets(c, new Insets(0, 0, 0, 0));
        }

        @Override
        public Insets getBorderInsets(Component c, Insets insets) {
            insets.top = UIScale.scale(12);
            insets.left = UIScale.scale(STRIPE_WIDTH + 16);
            insets.bottom = UIScale.scale(6);
            insets.right = UIScale.scale(16);
            return insets;
        }

        @Override
        public boolean isBorderOpaque() {
            return false;
        }
    }
}
