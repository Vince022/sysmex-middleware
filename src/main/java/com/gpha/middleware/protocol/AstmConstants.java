package com.gpha.middleware.protocol;

/**
 * ASTM E1381-95 control characters and E1394-97 delimiters.
 */
public final class AstmConstants {

    private AstmConstants() {}

    // ASTM E1381-95 control characters
    public static final byte STX = 0x02;  // Start of Text
    public static final byte ETX = 0x03;  // End of Text
    public static final byte EOT = 0x04;  // End of Transmission
    public static final byte ENQ = 0x05;  // Enquiry
    public static final byte ACK = 0x06;  // Acknowledge
    public static final byte NAK = 0x15;  // Negative Acknowledge
    public static final byte ETB = 0x17;  // End of Transmission Block (intermediate frame)
    public static final byte CR  = 0x0D;  // Carriage Return
    public static final byte LF  = 0x0A;  // Line Feed

    // ASTM E1394-97 delimiters
    public static final char FIELD_DELIMITER     = '|';
    public static final char COMPONENT_DELIMITER = '^';
    public static final char REPEAT_DELIMITER    = '\\';
    public static final char ESCAPE_CHAR         = '&';
}
