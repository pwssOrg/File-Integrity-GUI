package org.pwss.util;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * This class contains unit tests for the HashDiffDisplay enum.
 */
public class HashDiffDisplayTest {

    /**
     * The default shows all three hashes, as before the setting existed.
     */
    @Test
    void defaultShowsAllHashesTest() {
        Assertions.assertEquals(HashDiffDisplay.ALL, HashDiffDisplay.DEFAULT);
        Assertions.assertTrue(HashDiffDisplay.DEFAULT.showsSha256());
        Assertions.assertTrue(HashDiffDisplay.DEFAULT.showsBlake2b());
        Assertions.assertTrue(HashDiffDisplay.DEFAULT.showsSha3());
        Assertions.assertFalse(HashDiffDisplay.DEFAULT.isSingleAlgorithm());
    }

    /**
     * Each single-algorithm option shows exactly its own algorithm.
     */
    @Test
    void singleAlgorithmOptionsTest() {
        Assertions.assertTrue(HashDiffDisplay.SHA256.showsSha256());
        Assertions.assertFalse(HashDiffDisplay.SHA256.showsBlake2b());
        Assertions.assertFalse(HashDiffDisplay.SHA256.showsSha3());

        Assertions.assertFalse(HashDiffDisplay.BLAKE2B.showsSha256());
        Assertions.assertTrue(HashDiffDisplay.BLAKE2B.showsBlake2b());
        Assertions.assertFalse(HashDiffDisplay.BLAKE2B.showsSha3());

        Assertions.assertFalse(HashDiffDisplay.SHA3.showsSha256());
        Assertions.assertFalse(HashDiffDisplay.SHA3.showsBlake2b());
        Assertions.assertTrue(HashDiffDisplay.SHA3.showsSha3());

        Assertions.assertTrue(HashDiffDisplay.SHA256.isSingleAlgorithm());
        Assertions.assertTrue(HashDiffDisplay.BLAKE2B.isSingleAlgorithm());
        Assertions.assertTrue(HashDiffDisplay.SHA3.isSingleAlgorithm());
    }

    /**
     * Every option reads back from the value it stores.
     */
    @Test
    void configValueRoundTripTest() {
        for (HashDiffDisplay option : HashDiffDisplay.values()) {
            Assertions.assertEquals(option, HashDiffDisplay.fromConfigValue(option.getConfigValue()));
        }
    }

    /**
     * Stored values are read regardless of case and surrounding spaces.
     */
    @Test
    void fromConfigValueIsLenientTest() {
        Assertions.assertEquals(HashDiffDisplay.BLAKE2B, HashDiffDisplay.fromConfigValue(" blake2b "));
        Assertions.assertEquals(HashDiffDisplay.SHA3, HashDiffDisplay.fromConfigValue("sha3"));
    }

    /**
     * Missing or unknown values (such as in older config files) fall back to
     * showing all hashes.
     */
    @Test
    void fromConfigValueFallsBackToDefaultTest() {
        Assertions.assertEquals(HashDiffDisplay.ALL, HashDiffDisplay.fromConfigValue(null));
        Assertions.assertEquals(HashDiffDisplay.ALL, HashDiffDisplay.fromConfigValue(""));
        Assertions.assertEquals(HashDiffDisplay.ALL, HashDiffDisplay.fromConfigValue("   "));
        Assertions.assertEquals(HashDiffDisplay.ALL, HashDiffDisplay.fromConfigValue("MD5"));
    }
}
