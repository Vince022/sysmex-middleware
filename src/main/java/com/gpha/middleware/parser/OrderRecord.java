package com.gpha.middleware.parser;

import java.util.ArrayList;
import java.util.List;

/**
 * ASTM E1394-97 Order record (O).
 * Example: O|1|SMPL001||^^^^WBC\^^^^RBC\^^^^HGB|R||20241124153000
 */
public class OrderRecord {
    private int sequenceNumber;
    private String sampleId;
    private List<String> testIds = new ArrayList<>();
    private String priority;
    private String orderDateTime;
    private String specimenDescriptor;
    private String resultsReportedDateTime;
    private String reportType;

    public int getSequenceNumber() { return sequenceNumber; }
    public void setSequenceNumber(int sequenceNumber) { this.sequenceNumber = sequenceNumber; }

    public String getSampleId() { return sampleId; }
    public void setSampleId(String sampleId) { this.sampleId = sampleId; }

    public List<String> getTestIds() { return testIds; }
    public void setTestIds(List<String> testIds) { this.testIds = testIds; }

    public String getPriority() { return priority; }
    public void setPriority(String priority) { this.priority = priority; }

    public String getOrderDateTime() { return orderDateTime; }
    public void setOrderDateTime(String orderDateTime) { this.orderDateTime = orderDateTime; }

    public String getSpecimenDescriptor() { return specimenDescriptor; }
    public void setSpecimenDescriptor(String specimenDescriptor) { this.specimenDescriptor = specimenDescriptor; }

    public String getResultsReportedDateTime() { return resultsReportedDateTime; }
    public void setResultsReportedDateTime(String resultsReportedDateTime) { this.resultsReportedDateTime = resultsReportedDateTime; }

    public String getReportType() { return reportType; }
    public void setReportType(String reportType) { this.reportType = reportType; }
}
