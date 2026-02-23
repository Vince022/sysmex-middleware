package com.gpha.middleware.protocol;

import java.nio.charset.StandardCharsets;

/**
 * Calculates and validates ASTM E1381-95 frame checksums.
 *
 * Per the standard, the checksum is computed by summing all bytes from
 * the frame number (inclusive) through ETX/ETB (inclusive), taking mod 256,
 * and expressing the result as two uppercase hex characters.
 */
public final class AstmChecksumUtil {

    private AstmChecksumUtil() {}

    /**
     * Calculate the checksum for frame content bytes.
     *
     * @param frameContent bytes from frame number through ETX/ETB (inclusive)
     * @return two-character uppercase hex string (e.g., "3A")
     */
    public static String calculate(byte[] frameContent) {
        int sum = 0;
        for (byte b : frameContent) {
            sum += (b & 0xFF);
        }
        return String.format("%02X", sum & 0xFF);
    }

    /**
     * Calculate the checksum for frame content bytes within a larger buffer.
     *
     * @param data   the buffer
     * @param start  start index (inclusive, typically the frame number byte)
     * @param end    end index (inclusive, typically the ETX/ETB byte)
     * @return two-character uppercase hex string
     */
    public static String calculate(byte[] data, int start, int end) {
        int sum = 0;
        for (int i = start; i <= end; i++) {
            sum += (data[i] & 0xFF);
        }
        return String.format("%02X", sum & 0xFF);
    }

    /**
     * Validate a frame's checksum.
     *
     * @param data             the buffer containing the frame
     * @param frameNumberIndex index of the frame number byte (right after STX)
     * @param etxIndex         index of ETX or ETB
     * @param expectedChecksum the two-character hex checksum from the frame
     * @return true if the computed checksum matches the expected one
     */
    public static boolean validate(byte[] data, int frameNumberIndex, int etxIndex, String expectedChecksum) {
        String computed = calculate(data, frameNumberIndex, etxIndex);
        return computed.equalsIgnoreCase(expectedChecksum);
    }
}
