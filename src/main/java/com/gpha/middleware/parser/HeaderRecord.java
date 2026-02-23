package com.gpha.middleware.parser;

/**
 * ASTM E1394-97 Header record (H).
 * Example: H|\^&|||XN-1000^00-12^V5.0|||||||P|1|20241124153200
 */
public class HeaderRecord {
    private String delimiterDefinition;
    private String senderName;
    private String processingId;
    private String versionNumber;
    private String messageDateTime;

    public String getDelimiterDefinition() { return delimiterDefinition; }
    public void setDelimiterDefinition(String delimiterDefinition) { this.delimiterDefinition = delimiterDefinition; }

    public String getSenderName() { return senderName; }
    public void setSenderName(String senderName) { this.senderName = senderName; }

    public String getProcessingId() { return processingId; }
    public void setProcessingId(String processingId) { this.processingId = processingId; }

    public String getVersionNumber() { return versionNumber; }
    public void setVersionNumber(String versionNumber) { this.versionNumber = versionNumber; }

    public String getMessageDateTime() { return messageDateTime; }
    public void setMessageDateTime(String messageDateTime) { this.messageDateTime = messageDateTime; }
}
