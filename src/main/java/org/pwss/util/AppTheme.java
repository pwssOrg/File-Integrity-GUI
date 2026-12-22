package org.pwss.util;

/**
 * Enum representing different application themes.
 * Each theme has an associated integer value and a display name.
 */
public enum AppTheme {
    DARK(1, "Dark"),
    LIGHT(2, "Light"),
    MAC_LIGHT(3, "Mac Light"),
    MAC_DARK(4, "Mac Dark"),
    PWSS_HASH(5, "PWSS Hash");

    private final int value;
    private final String displayName;

    AppTheme(int value, String displayName) {
        this.value = value;
        this.displayName = displayName;
    }

    public int getValue() {
        return value;
    }

    public String getDisplayName() {
        return displayName;
    }

    /**
     * Checks whether a value (as stored in the app settings) belongs to a theme.
     *
     * @param value the value to check
     * @return true if one of the themes has this value
     */
    public static boolean isValid(int value) {
        for (AppTheme theme : values()) {
            if (theme.value == value) {
                return true;
            }
        }
        return false;
    }
}
