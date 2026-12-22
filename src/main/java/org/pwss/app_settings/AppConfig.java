package org.pwss.app_settings;

import org.pwss.util.HashDiffDisplay;

/**
 * The AppConfig class provides access to the application configuration
 * settings.
 * It uses a ConfigLoader instance to load and manage configuration values.
 * 
 * @author PWSS ORG
 */
public final class AppConfig {

    /**
     * Flag indicating whether to use splash screen or not. This value is loaded
     * from the configuration file
     * when the class is initialized.
     */
    public final static boolean USE_SPLASH_SCREEN;
    /**
     * Value representing the application theme. This value is loaded from the
     * configuration file
     * when the class is initialized.
     */
    public final static int APP_THEME;
    /**
     * License key for the application. This value is loaded from the configuration
     * file
     * when the class is initialized.
     */
    public final static String LICENSE_KEY;
    /**
     * Maximum file size (in bytes) for hash extraction. This value is loaded from
     * the configuration file
     * when the class is initialized.
     */
    public final static long MAX_HASH_EXTRACTION_FILE_SIZE;

    /**
     * Which hash algorithm differences are shown for a failed integrity check.
     * Loaded from the configuration file when the class is initialized; unlike
     * the other settings it can change while the application runs, because it
     * only affects how diffs are displayed.
     */
    private static volatile HashDiffDisplay hashDiffDisplay;

    /**
     * ConfigLoader instance used to load and manage configuration values.
     */
    private static ConfigLoader configLoader = new ConfigLoader();

    /**
     * Static block that initializes the static configuration fields by loading them
     * from the ConfigLoader.
     */
    static {
        USE_SPLASH_SCREEN = configLoader.isUseSplashScreen();
        APP_THEME = configLoader.getAppTheme();
        LICENSE_KEY = configLoader.getLicenseKey();
        MAX_HASH_EXTRACTION_FILE_SIZE = configLoader.getHashExtractionMaxFileSizeValue();
        hashDiffDisplay = configLoader.getHashDiffDisplay();
    }

    /**
     * Sets the splash screen flag in the configuration file. This change will take
     * effect only after
     * the frontend application is restarted.
     *
     * @param flag The value to set for the splash screen flag (true or false)
     * @return true if setting was successful, otherwise false
     */
    public static final boolean setSplashScreenFlagInAppConfig(boolean flag) {
        return configLoader.setSplashScreenFlag(String.valueOf(flag));
    }

    /**
     * Sets the application theme value in the configuration file. This change will
     * take effect only after
     * the frontend application is restarted.
     *
     * @param appTheme The value to set for the application theme (an integer
     *                 between 1 and 4)
     * @return true if setting was successful, otherwise false
     */
    public static final boolean setAppTheme(int appTheme) {
        return configLoader.setAppTheme(String.valueOf(appTheme));
    }

    /**
     * Sets the license key value in the configuration file. This change will take
     * effect only after
     * the frontend application is restarted.
     *
     * @param licenseKey The value to set for the license key (a string)
     * @return true if setting was successful, otherwise false
     */
    public static final boolean setLicenseKey(String licenseKey) {
        return configLoader.setLicenseKey(licenseKey);
    }

    /**
     * Sets the maximum file size for hash extraction in the configuration file.
     * This change will take effect only after
     * the frontend application is restarted.
     *
     * @param maxFileSize The value to set for the maximum file size (in bytes)
     * @return true if setting was successful, otherwise false
     */
    public static final boolean setMaxHashExtractionFileSize(long maxFileSize) {
        return configLoader.setMaxHashExtractionFileSize(String.valueOf(maxFileSize));
    }

    /**
     * Gets the current hash diff display preference. This is a display setting
     * only: it has no effect on hash calculation or integrity validation.
     *
     * @return the current hash diff display option, never null
     */
    public static HashDiffDisplay getHashDiffDisplay() {
        HashDiffDisplay current = hashDiffDisplay;
        return current != null ? current : HashDiffDisplay.DEFAULT;
    }

    /**
     * Sets the hash diff display preference. It takes effect immediately and is
     * saved to the configuration file so it is kept between sessions.
     *
     * @param display The option to use; null resets to the default
     * @return true if the value was saved to the configuration file, otherwise
     *         false (the value is still used for the current session)
     */
    public static boolean setHashDiffDisplay(HashDiffDisplay display) {
        HashDiffDisplay value = display != null ? display : HashDiffDisplay.DEFAULT;
        hashDiffDisplay = value;
        return configLoader.setHashDiffDisplay(value.getConfigValue());
    }

}
