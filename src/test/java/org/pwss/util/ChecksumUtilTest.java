package org.pwss.util;

import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.pwss.model.checksum.HashAlgorithm;
import org.pwss.util.ChecksumUtil.ParsedChecksum;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class ChecksumUtilTest {

    private static final String SHA256 = "F1426DB2796FA6E56071B2D7E0A6A1C3C2E3A4B5C6D7E8F9A0B1C2D3E4F5A6B7";

    @Test
    void testPlainChecksumIsLowercasedWithoutPrefix() {
        ParsedChecksum parsed = ChecksumUtil.parse("  " + SHA256 + "  ");
        assertEquals(SHA256.toLowerCase(), parsed.hash());
        assertEquals(Optional.empty(), parsed.prefixAlgorithm());
    }

    @Test
    void testPrefixesAreResolved() {
        assertEquals(Optional.of(HashAlgorithm.SHA256), ChecksumUtil.parse("sha256:" + SHA256).prefixAlgorithm());
        assertEquals(Optional.of(HashAlgorithm.SHA256), ChecksumUtil.parse("SHA-256: " + SHA256).prefixAlgorithm());
        assertEquals(Optional.of(HashAlgorithm.SHA3), ChecksumUtil.parse("sha3:" + SHA256).prefixAlgorithm());
        assertEquals(Optional.of(HashAlgorithm.SHA3), ChecksumUtil.parse("SHA-3 (256):" + SHA256).prefixAlgorithm());
        assertEquals(Optional.of(HashAlgorithm.BLAKE2B), ChecksumUtil.parse("BLAKE2b-512:" + SHA256).prefixAlgorithm());
        assertEquals(SHA256.toLowerCase(), ChecksumUtil.parse("sha3:" + SHA256).hash());
    }

    @Test
    void testWhitespaceInsideChecksumIsRemoved() {
        String split = SHA256.substring(0, 32) + " \n" + SHA256.substring(32);
        assertEquals(SHA256.toLowerCase(), ChecksumUtil.parse(split).hash());
    }

    @Test
    void testBlankIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> ChecksumUtil.parse("   "));
        assertThrows(IllegalArgumentException.class, () -> ChecksumUtil.parse(null));
    }

    @Test
    void testUnknownPrefixIsRejected() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> ChecksumUtil.parse("md5:" + SHA256));
        assertTrue(e.getMessage().contains("md5"));
    }

    @Test
    void testNonHexIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> ChecksumUtil.parse(SHA256.substring(1) + "g"));
    }

    @Test
    void testLengthLimits() {
        assertThrows(IllegalArgumentException.class,
                () -> ChecksumUtil.parse("a".repeat(ChecksumUtil.MIN_HEX_LENGTH - 1)));
        assertThrows(IllegalArgumentException.class,
                () -> ChecksumUtil.parse("a".repeat(ChecksumUtil.MAX_HEX_LENGTH + 1)));
        assertEquals(ChecksumUtil.MIN_HEX_LENGTH,
                ChecksumUtil.parse("a".repeat(ChecksumUtil.MIN_HEX_LENGTH)).hash().length());
        assertEquals(ChecksumUtil.MAX_HEX_LENGTH,
                ChecksumUtil.parse("a".repeat(ChecksumUtil.MAX_HEX_LENGTH)).hash().length());
    }

    private static final String BLAKE2B = "ab".repeat(64);

    @Test
    void testSelectedAlgorithmIsKeptWhenLengthFits() {
        assertEquals(HashAlgorithm.SHA3, ChecksumUtil.resolveAlgorithm(ChecksumUtil.parse(SHA256), HashAlgorithm.SHA3));
        assertEquals(HashAlgorithm.BLAKE2B,
                ChecksumUtil.resolveAlgorithm(ChecksumUtil.parse(BLAKE2B), HashAlgorithm.BLAKE2B));
    }

    @Test
    void testBlake2bLengthSwitchesFromSha256() {
        assertEquals(HashAlgorithm.BLAKE2B,
                ChecksumUtil.resolveAlgorithm(ChecksumUtil.parse(BLAKE2B), HashAlgorithm.SHA256));
    }

    @Test
    void test64CharactersWithBlake2bSelectedIsAmbiguous() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> ChecksumUtil.resolveAlgorithm(ChecksumUtil.parse(SHA256), HashAlgorithm.BLAKE2B));
        assertTrue(e.getMessage().contains("SHA-256 or SHA-3"));
    }

    @Test
    void testPrefixWinsOverSelection() {
        assertEquals(HashAlgorithm.SHA3,
                ChecksumUtil.resolveAlgorithm(ChecksumUtil.parse("sha3:" + SHA256), HashAlgorithm.SHA256));
    }

    @Test
    void testPrefixWithWrongLengthIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> ChecksumUtil.resolveAlgorithm(ChecksumUtil.parse("sha256:" + BLAKE2B), HashAlgorithm.SHA256));
    }

    @Test
    void testUnknownLengthIsRejected() {
        ParsedChecksum md5Sized = ChecksumUtil.parse("a".repeat(32));
        assertThrows(IllegalArgumentException.class,
                () -> ChecksumUtil.resolveAlgorithm(md5Sized, HashAlgorithm.SHA256));
        assertThrows(IllegalArgumentException.class, () -> ChecksumUtil.requireKnownLength(md5Sized));
        ChecksumUtil.requireKnownLength(ChecksumUtil.parse(SHA256));
        ChecksumUtil.requireKnownLength(ChecksumUtil.parse(BLAKE2B));
    }
}
