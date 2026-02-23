package com.gpha.middleware.protocol;

/**
 * ASTM E1381-95 control signals exchanged between analyzer and middleware.
 */
public enum ControlSignal {
    ENQ(AstmConstants.ENQ),
    ACK(AstmConstants.ACK),
    NAK(AstmConstants.NAK),
    EOT(AstmConstants.EOT);

    private final byte value;

    ControlSignal(byte value) {
        this.value = value;
    }

    public byte getValue() {
        return value;
    }

    public static ControlSignal fromByte(byte b) {
        for (ControlSignal signal : values()) {
            if (signal.value == b) {
                return signal;
            }
        }
        return null;
    }
}
