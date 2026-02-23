package com.gpha.middleware.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "test_result", indexes = {
        @Index(name = "idx_order_id", columnList = "order_id"),
        @Index(name = "idx_test_code", columnList = "test_code")
})
public class TestResult {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id", nullable = false)
    private AnalysisOrder order;

    @Column(name = "test_code", nullable = false, length = 30)
    private String testCode;

    @Column(name = "test_name", length = 100)
    private String testName;

    @Column(name = "result_value", length = 20)
    private String resultValue;

    @Column(name = "result_numeric", precision = 10, scale = 4)
    private BigDecimal resultNumeric;

    @Column(name = "unit", length = 30)
    private String unit;

    @Column(name = "reference_range", length = 30)
    private String referenceRange;

    @Column(name = "abnormal_flag", length = 10)
    private String abnormalFlag;

    @Column(name = "abnormal_flag_text", length = 30)
    private String abnormalFlagText;

    @Column(name = "result_status", length = 5)
    private String resultStatus;

    @Column(name = "test_completed_at")
    private LocalDateTime testCompletedAt;

    @Column(name = "instrument_id", length = 50)
    private String instrumentId;

    @Column(name = "operator_id", length = 50)
    private String operatorId;

    @Column(name = "sequence_number")
    private Integer sequenceNumber;

    // Getters and setters

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public AnalysisOrder getOrder() { return order; }
    public void setOrder(AnalysisOrder order) { this.order = order; }

    public String getTestCode() { return testCode; }
    public void setTestCode(String testCode) { this.testCode = testCode; }

    public String getTestName() { return testName; }
    public void setTestName(String testName) { this.testName = testName; }

    public String getResultValue() { return resultValue; }
    public void setResultValue(String resultValue) { this.resultValue = resultValue; }

    public BigDecimal getResultNumeric() { return resultNumeric; }
    public void setResultNumeric(BigDecimal resultNumeric) { this.resultNumeric = resultNumeric; }

    public String getUnit() { return unit; }
    public void setUnit(String unit) { this.unit = unit; }

    public String getReferenceRange() { return referenceRange; }
    public void setReferenceRange(String referenceRange) { this.referenceRange = referenceRange; }

    public String getAbnormalFlag() { return abnormalFlag; }
    public void setAbnormalFlag(String abnormalFlag) { this.abnormalFlag = abnormalFlag; }

    public String getAbnormalFlagText() { return abnormalFlagText; }
    public void setAbnormalFlagText(String abnormalFlagText) { this.abnormalFlagText = abnormalFlagText; }

    public String getResultStatus() { return resultStatus; }
    public void setResultStatus(String resultStatus) { this.resultStatus = resultStatus; }

    public LocalDateTime getTestCompletedAt() { return testCompletedAt; }
    public void setTestCompletedAt(LocalDateTime testCompletedAt) { this.testCompletedAt = testCompletedAt; }

    public String getInstrumentId() { return instrumentId; }
    public void setInstrumentId(String instrumentId) { this.instrumentId = instrumentId; }

    public String getOperatorId() { return operatorId; }
    public void setOperatorId(String operatorId) { this.operatorId = operatorId; }

    public Integer getSequenceNumber() { return sequenceNumber; }
    public void setSequenceNumber(Integer sequenceNumber) { this.sequenceNumber = sequenceNumber; }
}
