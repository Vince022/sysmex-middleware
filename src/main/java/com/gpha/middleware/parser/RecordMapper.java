package com.gpha.middleware.parser;

import com.gpha.middleware.entity.AnalysisOrder;
import com.gpha.middleware.entity.PatientInfo;
import com.gpha.middleware.entity.TestResult;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Maps parsed ASTM records to JPA entities.
 */
@Component
public class RecordMapper {

    private static final DateTimeFormatter ASTM_DATETIME = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
    private static final DateTimeFormatter ASTM_DATE = DateTimeFormatter.ofPattern("yyyyMMdd");

    /** XN-series test code to human-readable name mapping */
    private static final Map<String, String> TEST_CODE_NAMES = Map.ofEntries(
            Map.entry("WBC", "White Blood Cells"),
            Map.entry("RBC", "Red Blood Cells"),
            Map.entry("HGB", "Hemoglobin"),
            Map.entry("HCT", "Hematocrit"),
            Map.entry("MCV", "Mean Corpuscular Volume"),
            Map.entry("MCH", "Mean Corpuscular Hemoglobin"),
            Map.entry("MCHC", "Mean Corpuscular Hemoglobin Concentration"),
            Map.entry("PLT", "Platelets"),
            Map.entry("RDW-SD", "Red Cell Distribution Width (SD)"),
            Map.entry("RDW-CV", "Red Cell Distribution Width (CV)"),
            Map.entry("MPV", "Mean Platelet Volume"),
            Map.entry("PDW", "Platelet Distribution Width"),
            Map.entry("PCT", "Plateletcrit"),
            Map.entry("P-LCR", "Platelet Large Cell Ratio"),
            Map.entry("NEUT#", "Neutrophils (Absolute)"),
            Map.entry("NEUT%", "Neutrophils (Percentage)"),
            Map.entry("LYMPH#", "Lymphocytes (Absolute)"),
            Map.entry("LYMPH%", "Lymphocytes (Percentage)"),
            Map.entry("MONO#", "Monocytes (Absolute)"),
            Map.entry("MONO%", "Monocytes (Percentage)"),
            Map.entry("EO#", "Eosinophils (Absolute)"),
            Map.entry("EO%", "Eosinophils (Percentage)"),
            Map.entry("BASO#", "Basophils (Absolute)"),
            Map.entry("BASO%", "Basophils (Percentage)"),
            Map.entry("IG#", "Immature Granulocytes (Absolute)"),
            Map.entry("IG%", "Immature Granulocytes (Percentage)"),
            Map.entry("NRBC#", "Nucleated Red Blood Cells (Absolute)"),
            Map.entry("NRBC%", "Nucleated Red Blood Cells (Percentage)"),
            Map.entry("RET%", "Reticulocytes (Percentage)"),
            Map.entry("RET#", "Reticulocytes (Absolute)"),
            Map.entry("IRF", "Immature Reticulocyte Fraction"),
            Map.entry("RET-He", "Reticulocyte Hemoglobin Equivalent"),
            Map.entry("IPF", "Immature Platelet Fraction")
    );

    /** Abnormal flag code to human-readable text */
    private static final Map<String, String> ABNORMAL_FLAG_TEXT = Map.of(
            "N", "Normal",
            "L", "Low",
            "H", "High",
            "LL", "Critical Low",
            "HH", "Critical High",
            "A", "Abnormal"
    );

    public PatientInfo toPatientEntity(PatientRecord record) {
        if (record == null) return null;

        PatientInfo entity = new PatientInfo();
        entity.setPatientId(record.getPatientId());
        entity.setLastName(record.getLastName());
        entity.setFirstName(record.getFirstName());
        entity.setMiddleName(record.getMiddleName());
        entity.setDateOfBirth(parseDate(record.getDateOfBirth()));
        entity.setSex(record.getSex());
        entity.setAttendingPhysician(record.getAttendingPhysician());
        return entity;
    }

    public void updatePatientEntity(PatientInfo entity, PatientRecord record) {
        if (record.getLastName() != null) entity.setLastName(record.getLastName());
        if (record.getFirstName() != null) entity.setFirstName(record.getFirstName());
        if (record.getMiddleName() != null) entity.setMiddleName(record.getMiddleName());
        if (record.getDateOfBirth() != null) entity.setDateOfBirth(parseDate(record.getDateOfBirth()));
        if (record.getSex() != null) entity.setSex(record.getSex());
        if (record.getAttendingPhysician() != null) entity.setAttendingPhysician(record.getAttendingPhysician());
    }

    public AnalysisOrder toOrderEntity(AstmMessage message, PatientInfo patient) {
        AnalysisOrder order = new AnalysisOrder();
        order.setPatient(patient);
        order.setReceivedAt(LocalDateTime.now());

        if (message.getHeader() != null) {
            String senderName = message.getHeader().getSenderName();
            if (senderName != null) {
                // Sender may have components: XN-1000^00-12^V5.0
                String[] parts = senderName.split("\\^", -1);
                order.setAnalyzerName(parts[0]);
            }
            order.setMessageDatetime(parseDateTime(message.getHeader().getMessageDateTime()));
        }

        if (message.getOrder() != null) {
            order.setSampleId(message.getOrder().getSampleId());
            order.setOrderDateTime(parseDateTime(message.getOrder().getOrderDateTime()));
            order.setResultsReportedAt(parseDateTime(message.getOrder().getResultsReportedDateTime()));
            order.setReportType(message.getOrder().getReportType());
            order.setSpecimenDescriptor(message.getOrder().getSpecimenDescriptor());
        } else {
            order.setSampleId("UNKNOWN-" + System.currentTimeMillis());
        }

        return order;
    }

    public List<TestResult> toResultEntities(List<ResultRecord> records, AnalysisOrder order) {
        List<TestResult> entities = new ArrayList<>();

        for (ResultRecord record : records) {
            TestResult entity = new TestResult();
            entity.setOrder(order);
            entity.setSequenceNumber(record.getSequenceNumber());
            entity.setTestCode(record.getTestCode());
            entity.setTestName(resolveTestName(record.getTestCode()));
            entity.setResultValue(record.getResultValue());
            entity.setResultNumeric(parseNumeric(record.getResultValue()));
            entity.setUnit(record.getUnit());
            entity.setReferenceRange(record.getReferenceRange());
            entity.setAbnormalFlag(record.getAbnormalFlag());
            entity.setAbnormalFlagText(resolveAbnormalFlagText(record.getAbnormalFlag()));
            entity.setResultStatus(record.getResultStatus());
            entity.setTestCompletedAt(parseDateTime(record.getTestCompletedDateTime()));
            entity.setInstrumentId(record.getInstrumentId());
            entity.setOperatorId(record.getOperatorId());

            entities.add(entity);
        }

        return entities;
    }

    public String resolveTestName(String testCode) {
        if (testCode == null) return null;
        return TEST_CODE_NAMES.getOrDefault(testCode, testCode);
    }

    String resolveAbnormalFlagText(String flag) {
        if (flag == null || flag.isEmpty()) return null;
        return ABNORMAL_FLAG_TEXT.getOrDefault(flag, flag);
    }

    LocalDateTime parseDateTime(String value) {
        if (value == null || value.isEmpty()) return null;
        try {
            return LocalDateTime.parse(value, ASTM_DATETIME);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    LocalDate parseDate(String value) {
        if (value == null || value.isEmpty()) return null;
        try {
            return LocalDate.parse(value, ASTM_DATE);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    private BigDecimal parseNumeric(String value) {
        if (value == null || value.isEmpty()) return null;
        try {
            return new BigDecimal(value);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
