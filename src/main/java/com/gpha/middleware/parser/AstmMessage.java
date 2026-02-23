package com.gpha.middleware.parser;

import java.util.ArrayList;
import java.util.List;

/**
 * Represents a complete ASTM message (all records from H through L).
 */
public class AstmMessage {
    private HeaderRecord header;
    private PatientRecord patient;
    private OrderRecord order;
    private List<ResultRecord> results = new ArrayList<>();
    private TerminatorRecord terminator;

    public HeaderRecord getHeader() { return header; }
    public void setHeader(HeaderRecord header) { this.header = header; }

    public PatientRecord getPatient() { return patient; }
    public void setPatient(PatientRecord patient) { this.patient = patient; }

    public OrderRecord getOrder() { return order; }
    public void setOrder(OrderRecord order) { this.order = order; }

    public List<ResultRecord> getResults() { return results; }
    public void addResult(ResultRecord result) { this.results.add(result); }

    public TerminatorRecord getTerminator() { return terminator; }
    public void setTerminator(TerminatorRecord terminator) { this.terminator = terminator; }
}
