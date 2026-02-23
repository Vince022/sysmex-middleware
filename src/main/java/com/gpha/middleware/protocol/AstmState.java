package com.gpha.middleware.protocol;

/**
 * States for the ASTM E1381-95 transport layer state machine.
 */
public enum AstmState {
    /** Waiting for ENQ from analyzer */
    IDLE,
    /** Session established after ENQ/ACK handshake, receiving data frames */
    ESTABLISHED,
    /** Unrecoverable error occurred */
    ERROR
}
