package org.pwss.util;

import java.util.HashSet;
import java.util.Set;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * This class contains unit tests for the AppTheme enum.
 */
public class AppThemeTest {

    /**
     * The values of the existing themes are stored in the app settings, so they
     * must never change.
     */
    @Test
    void existingThemeValuesAreStableTest() {
        Assertions.assertEquals(1, AppTheme.DARK.getValue());
        Assertions.assertEquals(2, AppTheme.LIGHT.getValue());
        Assertions.assertEquals(3, AppTheme.MAC_LIGHT.getValue());
        Assertions.assertEquals(4, AppTheme.MAC_DARK.getValue());
    }

    /**
     * Test to verify that the PWSS Hash theme is available alongside the others.
     */
    @Test
    void pwssHashThemeTest() {
        Assertions.assertEquals(5, AppTheme.PWSS_HASH.getValue());
        Assertions.assertEquals("PWSS Hash", AppTheme.PWSS_HASH.getDisplayName());
        Assertions.assertTrue(AppTheme.isValid(AppTheme.PWSS_HASH.getValue()));
    }

    /**
     * Test to verify that no two themes share a value.
     */
    @Test
    void themeValuesAreUniqueTest() {
        Set<Integer> values = new HashSet<>();
        for (AppTheme theme : AppTheme.values()) {
            Assertions.assertTrue(values.add(theme.getValue()), "Duplicate value " + theme.getValue());
        }
    }

    /**
     * Test to verify that only values belonging to a theme are valid.
     */
    @Test
    void isValidTest() {
        for (AppTheme theme : AppTheme.values()) {
            Assertions.assertTrue(AppTheme.isValid(theme.getValue()));
        }
        Assertions.assertFalse(AppTheme.isValid(0));
        Assertions.assertFalse(AppTheme.isValid(-1));
        Assertions.assertFalse(AppTheme.isValid(6));
    }
}
