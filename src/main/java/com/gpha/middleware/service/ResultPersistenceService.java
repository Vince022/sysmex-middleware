package com.gpha.middleware.service;

import com.gpha.middleware.entity.AnalysisOrder;
import com.gpha.middleware.entity.PatientInfo;
import com.gpha.middleware.entity.RawMessage;
import com.gpha.middleware.entity.TestResult;
import com.gpha.middleware.parser.AstmMessage;
import com.gpha.middleware.parser.AstmRecordParser;
import com.gpha.middleware.parser.RecordMapper;
import com.gpha.middleware.repository.AnalysisOrderRepository;
import com.gpha.middleware.repository.PatientInfoRepository;
import com.gpha.middleware.repository.RawMessageRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class ResultPersistenceService {

    private static final Logger log = LoggerFactory.getLogger(ResultPersistenceService.class);

    private final AstmRecordParser parser;
    private final RecordMapper mapper;
    private final PatientInfoRepository patientRepo;
    private final AnalysisOrderRepository orderRepo;
    private final RawMessageRepository rawRepo;

    public ResultPersistenceService(AstmRecordParser parser,
                                    RecordMapper mapper,
                                    PatientInfoRepository patientRepo,
                                    AnalysisOrderRepository orderRepo,
                                    RawMessageRepository rawRepo) {
        this.parser = parser;
        this.mapper = mapper;
        this.patientRepo = patientRepo;
        this.orderRepo = orderRepo;
        this.rawRepo = rawRepo;
    }

    /**
     * Process a complete ASTM message (all records between ENQ and EOT).
     * Archives the raw message and persists parsed results to the database.
     */
    @Transactional
    public void processMessage(List<String> rawRecords, String sourceIp) {
        String rawContent = String.join("\n", rawRecords);

        // Always archive the raw message
        RawMessage rawMessage = new RawMessage();
        rawMessage.setSourceIp(sourceIp);
        rawMessage.setRawContent(rawContent);
        rawMessage.setReceivedAt(LocalDateTime.now());

        try {
            // Parse ASTM records
            AstmMessage message = parser.parse(rawRecords);

            // Upsert patient
            PatientInfo patient = findOrCreatePatient(message);

            // Create order entity
            AnalysisOrder order = mapper.toOrderEntity(message, patient);

            // Create test result entities
            List<TestResult> results = mapper.toResultEntities(message.getResults(), order);
            for (TestResult result : results) {
                order.addResult(result);
            }

            // Save
            if (patient != null) {
                patientRepo.save(patient);
            }
            orderRepo.save(order);

            rawMessage.setParsedSuccessfully(true);

            log.info("Processed message from {}: sampleId={}, patient={}, results={}",
                     sourceIp, order.getSampleId(),
                     patient != null ? patient.getPatientId() : "N/A",
                     results.size());

        } catch (Exception e) {
            rawMessage.setParsedSuccessfully(false);
            rawMessage.setErrorMessage(truncate(e.getMessage(), 500));
            log.error("Failed to parse/persist ASTM message from {}: {}", sourceIp, e.getMessage(), e);
        }

        rawRepo.save(rawMessage);
    }

    private PatientInfo findOrCreatePatient(AstmMessage message) {
        if (message.getPatient() == null) {
            return null;
        }

        String patientId = message.getPatient().getPatientId();
        if (patientId == null || patientId.isEmpty()) {
            // No patient ID — create a new patient record without deduplication
            return mapper.toPatientEntity(message.getPatient());
        }

        // Find existing patient or create new
        return patientRepo.findByPatientId(patientId)
                .map(existing -> {
                    mapper.updatePatientEntity(existing, message.getPatient());
                    return existing;
                })
                .orElseGet(() -> mapper.toPatientEntity(message.getPatient()));
    }

    private String truncate(String value, int maxLength) {
        if (value == null) return null;
        return value.length() <= maxLength ? value : value.substring(0, maxLength);
    }
}
