package org.pwss.view.theme;

import java.awt.Color;
import java.awt.Font;
import javax.swing.LookAndFeel;
import javax.swing.UIManager;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.pwss.util.AppTheme;

import com.formdev.flatlaf.FlatDarkLaf;
import com.formdev.flatlaf.FlatLaf;
import com.formdev.flatlaf.FlatLightLaf;
import com.formdev.flatlaf.themes.FlatMacDarkLaf;
import com.formdev.flatlaf.themes.FlatMacLightLaf;

/**
 * This class contains unit tests for installing the application themes.
 */
public class AppLookAndFeelTest {

    private static LookAndFeel originalLaf;

    @BeforeAll
    static void rememberLaf() {
        originalLaf = UIManager.getLookAndFeel();
    }

    @AfterAll
    static void restoreLaf() throws Exception {
        if (originalLaf != null) {
            UIManager.setLookAndFeel(originalLaf);
        }
    }

    /**
     * Test to verify that every theme installs its own look and feel.
     */
    @Test
    void installEveryThemeTest() {
        assertInstalls(AppTheme.DARK, FlatDarkLaf.class);
        assertInstalls(AppTheme.LIGHT, FlatLightLaf.class);
        assertInstalls(AppTheme.MAC_LIGHT, FlatMacLightLaf.class);
        assertInstalls(AppTheme.MAC_DARK, FlatMacDarkLaf.class);
        assertInstalls(AppTheme.PWSS_HASH, PwssHashLaf.class);
    }

    /**
     * Test to verify that the PWSS Hash theme uses the brand palette and gives
     * the notifications card its own look.
     */
    @Test
    void pwssHashPaletteTest() {
        Assertions.assertTrue(AppLookAndFeel.install(AppTheme.PWSS_HASH.getValue()));

        Assertions.assertTrue(FlatLaf.isLafDark());
        Assertions.assertFalse(NoticeStyle.usesClassicBanner());
        Assertions.assertEquals(PwssHashLaf.NAME, UIManager.getLookAndFeel().getName());

        Assertions.assertEquals(new Color(0x0a0a0a), UIManager.getColor("Panel.background"));
        Assertions.assertEquals(new Color(0xdc2828), Palette.accent());
        Assertions.assertEquals(new Color(0x1a1a1a), Palette.surface());
        Assertions.assertEquals(new Color(0xa1a1aa), Palette.muted());

        Assertions.assertEquals(new Color(0xf82830), UIManager.getColor("App.noticeStripeTop"));
        Assertions.assertEquals(new Color(0x9a1919), UIManager.getColor("App.noticeStripeBottom"));
        Assertions.assertEquals(new Color(0xf5f5f5), UIManager.getColor("App.noticeTitleForeground"));
        Assertions.assertNotNull(UIManager.getColor("App.noticeBackground"));
        Assertions.assertNotNull(UIManager.getColor("App.noticeBorderColor"));

        Font titleFont = UIManager.getFont("App.noticeTitleFont");
        Assertions.assertNotNull(titleFont);
        Assertions.assertTrue(titleFont.isBold());

        // Danger buttons get a deeper red so their white text stays readable
        Assertions.assertEquals(new Color(0xb91c1c), UIManager.getColor("App.dangerButtonBackground"));
        Assertions.assertTrue(String.valueOf(UIManager.get("[style]Button.danger"))
                .contains("App.dangerButtonBackground"));
    }

    /**
     * Test to verify that the existing themes keep their notifications card.
     */
    @Test
    void existingThemesUnchangedTest() {
        Assertions.assertTrue(AppLookAndFeel.install(AppTheme.DARK.getValue()));
        Assertions.assertEquals(new Color(0x1c1f26), UIManager.getColor("Panel.background"));
        Assertions.assertEquals(new Color(0x5b9cf5), Palette.accent());
        Assertions.assertEquals(new Color(0xf5b955), UIManager.getColor("App.noticeStripeTop"));
        Assertions.assertNull(UIManager.getFont("App.noticeTitleFont"));
        Assertions.assertFalse(String.valueOf(UIManager.get("[style]Button.danger"))
                .contains("App.dangerButtonBackground"));

        Assertions.assertTrue(AppLookAndFeel.install(AppTheme.LIGHT.getValue()));
        Assertions.assertEquals(new Color(0x2f6fe4), Palette.accent());
        Assertions.assertEquals(new Color(0xfffaf0), UIManager.getColor("App.noticeBackground"));
        Assertions.assertNull(UIManager.getFont("App.noticeTitleFont"));

        Assertions.assertTrue(AppLookAndFeel.install(AppTheme.MAC_LIGHT.getValue()));
        Assertions.assertEquals(new Color(0x40c8f4), UIManager.getColor("App.noticeStripeTop"));
        Assertions.assertNull(UIManager.getFont("App.noticeTitleFont"));

        Assertions.assertTrue(AppLookAndFeel.install(AppTheme.MAC_DARK.getValue()));
        Assertions.assertTrue(NoticeStyle.usesClassicBanner());
        Assertions.assertNull(UIManager.getFont("App.noticeTitleFont"));
    }

    private static void assertInstalls(AppTheme theme, Class<?> lafClass) {
        Assertions.assertTrue(AppLookAndFeel.install(theme.getValue()), theme.getDisplayName());
        Assertions.assertEquals(lafClass, UIManager.getLookAndFeel().getClass(), theme.getDisplayName());
    }
}
