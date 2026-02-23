package com.gpha.middleware.protocol;

/**
 * Represents a decoded ASTM E1381-95 data frame.
 *
 * A frame has the structure: STX FN DATA CR ETX/ETB CS1 CS2 CR LF
 * where FN is frame number (0-7), CS1CS2 is the checksum.
 */
public record AstmFrame(
        int frameNumber,
        String recordData,
        String expectedChecksum,
        boolean checksumValid,
        boolean complete  // true if ETX (final frame), false if ETB (intermediate)
) {}
