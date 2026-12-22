package org.pwss.view.theme;

import com.formdev.flatlaf.FlatDarkLaf;
import com.formdev.flatlaf.FlatLaf;

/**
 * The "PWSS Hash" theme: the brand look of the Integrity Hash logo and
 * pwss.dev.
 * <p>
 * It builds on {@link FlatDarkLaf}, so it picks up the shared
 * {@code FlatLaf.properties} and {@code FlatDarkLaf.properties} overrides first.
 * Everything that makes it look like PWSS (near-black surfaces, the logo's
 * signal red, the monospace wordmark) lives in {@code PwssHashLaf.properties}
 * under {@code src/main/resources/org/pwss/theme}, which FlatLaf finds by this
 * class's simple name.
 */
public class PwssHashLaf extends FlatDarkLaf {

    /**
     * Name of the look and feel, as shown by Swing.
     */
    public static final String NAME = "PWSS Hash";

    /**
     * Installs this look and feel.
     *
     * @return true if the look and feel was installed successfully
     */
    public static boolean setup() {
        return FlatLaf.setup(new PwssHashLaf());
    }

    @Override
    public String getName() {
        return NAME;
    }
}
