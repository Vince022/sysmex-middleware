package com.gpha.middleware.parser;

/**
 * ASTM E1394-97 Result record (R).
 * Example: R|1|^^^^WBC|5.23|10*3/uL|3.50~9.50|N||F||||20241124153200|XN-1000
 */
public class ResultRecord {
    private int sequenceNumber;
    private String testCode;
    private String resultValue;
    private String unit;
    private String referenceRange;
    private String abnormalFlag;
    private String resultStatus;
    private String operatorId;
    private String testCompletedDateTime;
    private String instrumentId;

    public int getSequenceNumber() { return sequenceNumber; }
    public void setSequenceNumber(int sequenceNumber) { this.sequenceNumber = sequenceNumber; }

    public String getTestCode() { return testCode; }
    public void setTestCode(String testCode) { this.testCode = testCode; }

    public String getResultValue() { return resultValue; }
    public void setResultValue(String resultValue) { this.resultValue = resultValue; }

    public String getUnit() { return unit; }
    public void setUnit(String unit) { this.unit = unit; }

    public String getReferenceRange() { return referenceRange; }
    public void setReferenceRange(String referenceRange) { this.referenceRange = referenceRange; }

    public String getAbnormalFlag() { return abnormalFlag; }
    public void setAbnormalFlag(String abnormalFlag) { this.abnormalFlag = abnormalFlag; }

    public String getResultStatus() { return resultStatus; }
    public void setResultStatus(String resultStatus) { this.resultStatus = resultStatus; }

    public String getOperatorId() { return operatorId; }
    public void setOperatorId(String operatorId) { this.operatorId = operatorId; }

    public String getTestCompletedDateTime() { return testCompletedDateTime; }
    public void setTestCompletedDateTime(String testCompletedDateTime) { this.testCompletedDateTime = testCompletedDateTime; }

    public String getInstrumentId() { return instrumentId; }
    public void setInstrumentId(String instrumentId) { this.instrumentId = instrumentId; }
}
