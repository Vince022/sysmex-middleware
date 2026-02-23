package com.gpha.middleware.parser;

/**
 * ASTM E1394-97 Terminator record (L).
 * Example: L|1|N
 */
public class TerminatorRecord {
    private int sequenceNumber;
    private String terminationCode;

    public int getSequenceNumber() { return sequenceNumber; }
    public void setSequenceNumber(int sequenceNumber) { this.sequenceNumber = sequenceNumber; }

    public String getTerminationCode() { return terminationCode; }
    public void setTerminationCode(String terminationCode) { this.terminationCode = terminationCode; }
}
