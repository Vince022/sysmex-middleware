package com.gpha.middleware.protocol;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

class AstmChecksumUtilTest {

    @Test
    void calculateChecksum_simpleFrame() {
        // Frame content: "1H|\^&" followed by ETX
        // This simulates bytes from frame number through ETX
        byte[] content = buildFrameContent("1H|\\^&", AstmConstants.ETX);
        String checksum = AstmChecksumUtil.calculate(content);
        assertNotNull(checksum);
        assertEquals(2, checksum.length());
        // Verify it's uppercase hex
        assertTrue(checksum.matches("[0-9A-F]{2}"));
    }

    @Test
    void calculateChecksum_knownValue() {
        // Manually compute: sum of ASCII values mod 256
        // '1' = 0x31, 'A' = 0x41, 'B' = 0x42, ETX = 0x03
        // Sum = 0x31 + 0x41 + 0x42 + 0x03 = 0xB7
        byte[] content = new byte[] { '1', 'A', 'B', AstmConstants.ETX };
        String checksum = AstmChecksumUtil.calculate(content);
        assertEquals("B7", checksum);
    }

    @Test
    void calculateChecksum_withRange() {
        byte[] data = new byte[] { 0x00, '1', 'A', 'B', AstmConstants.ETX, 0x00 };
        // Calculate from index 1 to 4
        String checksum = AstmChecksumUtil.calculate(data, 1, 4);
        assertEquals("B7", checksum);
    }

    @Test
    void validate_correctChecksum() {
        byte[] data = new byte[] { '1', 'A', 'B', AstmConstants.ETX };
        assertTrue(AstmChecksumUtil.validate(data, 0, 3, "B7"));
    }

    @Test
    void validate_incorrectChecksum() {
        byte[] data = new byte[] { '1', 'A', 'B', AstmConstants.ETX };
        assertFalse(AstmChecksumUtil.validate(data, 0, 3, "00"));
    }

    @Test
    void validate_caseInsensitive() {
        byte[] data = new byte[] { '1', 'A', 'B', AstmConstants.ETX };
        assertTrue(AstmChecksumUtil.validate(data, 0, 3, "b7"));
    }

    @Test
    void calculateChecksum_wrapsAt256() {
        // Create content that sums to more than 256
        // 0xFF + 0xFF + 0x03 = 0x201 -> mod 256 = 0x01
        byte[] content = new byte[] { (byte) 0xFF, (byte) 0xFF, AstmConstants.ETX };
        String checksum = AstmChecksumUtil.calculate(content);
        assertEquals("01", checksum);
    }

    @Test
    void calculateChecksum_emptyContent() {
        byte[] content = new byte[0];
        String checksum = AstmChecksumUtil.calculate(content);
        assertEquals("00", checksum);
    }

    private byte[] buildFrameContent(String data, byte terminator) {
        byte[] dataBytes = data.getBytes(StandardCharsets.US_ASCII);
        byte[] result = new byte[dataBytes.length + 1];
        System.arraycopy(dataBytes, 0, result, 0, dataBytes.length);
        result[dataBytes.length] = terminator;
        return result;
    }
}
