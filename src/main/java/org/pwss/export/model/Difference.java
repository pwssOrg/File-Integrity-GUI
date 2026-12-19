package org.pwss.export.model;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;

/**
 * One attribute of a file that differs from its baseline.
 *
 * @param attribute the attribute that differs: {@code sha256}, {@code sha3},
 *                  {@code blake2b}, {@code size} or {@code lastModified}
 * @param expected  the value recorded in the baseline
 * @param actual    the value found by the scan
 */
@JsonPropertyOrder({ "attribute", "expected", "actual" })
public record Difference(String attribute, String expected, String actual) {
}
