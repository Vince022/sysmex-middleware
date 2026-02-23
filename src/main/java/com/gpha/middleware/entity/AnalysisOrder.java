package com.gpha.middleware.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "analysis_order", indexes = {
        @Index(name = "idx_sample_id", columnList = "sample_id"),
        @Index(name = "idx_received_at", columnList = "received_at")
})
public class AnalysisOrder {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sample_id", nullable = false, length = 50)
    private String sampleId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "patient_id")
    private PatientInfo patient;

    @Column(name = "order_date_time")
    private LocalDateTime orderDateTime;

    @Column(name = "results_reported_at")
    private LocalDateTime resultsReportedAt;

    @Column(name = "report_type", length = 10)
    private String reportType;

    @Column(name = "specimen_descriptor", length = 50)
    private String specimenDescriptor;

    @Column(name = "analyzer_name", length = 100)
    private String analyzerName;

    @Column(name = "message_datetime")
    private LocalDateTime messageDatetime;

    @Column(name = "received_at", nullable = false)
    private LocalDateTime receivedAt;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<TestResult> results = new ArrayList<>();

    @PrePersist
    protected void onCreate() {
        if (receivedAt == null) {
            receivedAt = LocalDateTime.now();
        }
    }

    // Getters and setters

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getSampleId() { return sampleId; }
    public void setSampleId(String sampleId) { this.sampleId = sampleId; }

    public PatientInfo getPatient() { return patient; }
    public void setPatient(PatientInfo patient) { this.patient = patient; }

    public LocalDateTime getOrderDateTime() { return orderDateTime; }
    public void setOrderDateTime(LocalDateTime orderDateTime) { this.orderDateTime = orderDateTime; }

    public LocalDateTime getResultsReportedAt() { return resultsReportedAt; }
    public void setResultsReportedAt(LocalDateTime resultsReportedAt) { this.resultsReportedAt = resultsReportedAt; }

    public String getReportType() { return reportType; }
    public void setReportType(String reportType) { this.reportType = reportType; }

    public String getSpecimenDescriptor() { return specimenDescriptor; }
    public void setSpecimenDescriptor(String specimenDescriptor) { this.specimenDescriptor = specimenDescriptor; }

    public String getAnalyzerName() { return analyzerName; }
    public void setAnalyzerName(String analyzerName) { this.analyzerName = analyzerName; }

    public LocalDateTime getMessageDatetime() { return messageDatetime; }
    public void setMessageDatetime(LocalDateTime messageDatetime) { this.messageDatetime = messageDatetime; }

    public LocalDateTime getReceivedAt() { return receivedAt; }
    public void setReceivedAt(LocalDateTime receivedAt) { this.receivedAt = receivedAt; }

    public List<TestResult> getResults() { return results; }
    public void setResults(List<TestResult> results) { this.results = results; }

    public void addResult(TestResult result) {
        results.add(result);
        result.setOrder(this);
    }
}
