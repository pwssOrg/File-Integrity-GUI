package org.pwss.util;

import java.util.Locale;

/**
 * Enum representing which hash algorithm differences are shown when a file
 * that failed its integrity check is selected.
 * <p>
 * This is a display preference only: all three hashes are always calculated
 * and checked during integrity verification, whichever option is chosen.
 */
public enum HashDiffDisplay {
    ALL("All hashes (Default)", true, true, true),
    SHA256("SHA256 only", true, false, false),
    BLAKE2B("BLAKE2b only", false, true, false),
    SHA3("SHA3 only", false, false, true);

    /**
     * The option used when nothing (or nothing valid) is stored in the app
     * settings, which keeps the original behaviour of showing every hash.
     */
    public static final HashDiffDisplay DEFAULT = ALL;

    private final String displayName;
    private final boolean showSha256;
    private final boolean showBlake2b;
    private final boolean showSha3;

    HashDiffDisplay(String displayName, boolean showSha256, boolean showBlake2b, boolean showSha3) {
        this.displayName = displayName;
        this.showSha256 = showSha256;
        this.showBlake2b = showBlake2b;
        this.showSha3 = showSha3;
    }

    /**
     * @return the name shown in the settings menu
     */
    public String getDisplayName() {
        return displayName;
    }

    /**
     * @return the value stored in the app settings for this option
     */
    public String getConfigValue() {
        return name();
    }

    /**
     * @return true if SHA-256 differences are shown
     */
    public boolean showsSha256() {
        return showSha256;
    }

    /**
     * @return true if BLAKE2b differences are shown
     */
    public boolean showsBlake2b() {
        return showBlake2b;
    }

    /**
     * @return true if SHA-3 differences are shown
     */
    public boolean showsSha3() {
        return showSha3;
    }

    /**
     * @return true if only one algorithm is shown
     */
    public boolean isSingleAlgorithm() {
        return this != ALL;
    }

    /**
     * Reads an option from its value in the app settings.
     *
     * @param configValue the stored value, may be null
     * @return the matching option, or {@link #DEFAULT} if the value is missing
     *         or not recognised
     */
    public static HashDiffDisplay fromConfigValue(String configValue) {
        if (configValue == null || configValue.isBlank()) {
            return DEFAULT;
        }
        String normalized = configValue.trim().toUpperCase(Locale.ROOT);
        for (HashDiffDisplay option : values()) {
            if (option.name().equals(normalized)) {
                return option;
            }
        }
        return DEFAULT;
    }
}
