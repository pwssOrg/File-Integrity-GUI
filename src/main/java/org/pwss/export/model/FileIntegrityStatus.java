package org.pwss.export.model;

/**
 * The integrity status of one file in an exported scan.
 */
public enum FileIntegrityStatus {
    /**
     * The file no longer matches its baseline: at least one hash (or another
     * tracked attribute) differs.
     */
    CHANGED("Changed"),

    /**
     * The file matches its baseline.
     */
    UNCHANGED("Unchanged");

    private final String label;

    FileIntegrityStatus(String label) {
        this.label = label;
    }

    /**
     * @return the status as shown to people, for example "Changed"
     */
    public String label() {
        return label;
    }
}
