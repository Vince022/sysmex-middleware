package com.gpha.middleware.parser;

import com.gpha.middleware.protocol.AstmConstants;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Parses raw ASTM E1394-97 record strings into typed record objects.
 */
@Component
public class AstmRecordParser {

    private static final Logger log = LoggerFactory.getLogger(AstmRecordParser.class);

    /**
     * Parse a list of raw record strings (accumulated between ENQ and EOT)
     * into a structured AstmMessage.
     */
    public AstmMessage parse(List<String> rawRecords) {
        AstmMessage message = new AstmMessage();

        for (String record : rawRecords) {
            if (record == null || record.isEmpty()) {
                continue;
            }

            char type = record.charAt(0);
            try {
                switch (type) {
                    case 'H' -> message.setHeader(parseHeader(record));
                    case 'P' -> message.setPatient(parsePatient(record));
                    case 'O' -> message.setOrder(parseOrder(record));
                    case 'R' -> message.addResult(parseResult(record));
                    case 'L' -> message.setTerminator(parseTerminator(record));
                    default -> log.debug("Skipping unknown record type: {}", type);
                }
            } catch (Exception e) {
                log.warn("Failed to parse {} record: {}", type, e.getMessage());
            }
        }

        return message;
    }

    private HeaderRecord parseHeader(String record) {
        String[] fields = splitFields(record);
        HeaderRecord header = new HeaderRecord();

        header.setDelimiterDefinition(getField(fields, 1));
        header.setSenderName(getField(fields, 4));
        header.setProcessingId(getField(fields, 11));
        header.setVersionNumber(getField(fields, 12));
        header.setMessageDateTime(getField(fields, 13));

        log.debug("Parsed Header: sender={}, dateTime={}",
                  header.getSenderName(), header.getMessageDateTime());
        return header;
    }

    private PatientRecord parsePatient(String record) {
        String[] fields = splitFields(record);
        PatientRecord patient = new PatientRecord();

        patient.setSequenceNumber(parseIntSafe(getField(fields, 1)));

        // Field 3 = laboratory-assigned patient ID, field 2 = practice-assigned
        // Use lab ID (index 3) as primary, fall back to practice ID (index 2)
        String labPatientId = getField(fields, 3);
        String practicePatientId = getField(fields, 2);
        patient.setPatientId(labPatientId != null ? labPatientId : practicePatientId);

        // Name field (index 5): Last^First^Middle
        String nameField = getField(fields, 5);
        if (nameField != null && !nameField.isEmpty()) {
            String[] nameParts = nameField.split("\\^", -1);
            patient.setLastName(getComponent(nameParts, 0));
            patient.setFirstName(getComponent(nameParts, 1));
            patient.setMiddleName(getComponent(nameParts, 2));
        }

        patient.setDateOfBirth(getField(fields, 7));
        patient.setSex(getField(fields, 8));
        patient.setAttendingPhysician(getField(fields, 13));

        log.debug("Parsed Patient: id={}, name={} {}",
                  patient.getPatientId(), patient.getFirstName(), patient.getLastName());
        return patient;
    }

    private OrderRecord parseOrder(String record) {
        String[] fields = splitFields(record);
        OrderRecord order = new OrderRecord();

        order.setSequenceNumber(parseIntSafe(getField(fields, 1)));
        order.setSampleId(getField(fields, 2));

        // Universal Test ID field (index 4): ^^^^WBC\^^^^RBC\^^^^HGB
        String testIdField = getField(fields, 4);
        if (testIdField != null && !testIdField.isEmpty()) {
            // Split by repeat delimiter
            String[] testIds = testIdField.split("\\\\", -1);
            order.setTestIds(Arrays.asList(testIds));
        }

        order.setPriority(getField(fields, 5));
        order.setOrderDateTime(getField(fields, 6));
        order.setSpecimenDescriptor(getField(fields, 15));
        order.setResultsReportedDateTime(getField(fields, 22));
        order.setReportType(getField(fields, 25));

        log.debug("Parsed Order: sampleId={}, tests={}",
                  order.getSampleId(), order.getTestIds().size());
        return order;
    }

    private ResultRecord parseResult(String record) {
        String[] fields = splitFields(record);
        ResultRecord result = new ResultRecord();

        result.setSequenceNumber(parseIntSafe(getField(fields, 1)));

        // Universal Test ID field (index 2): ^^^^WBC^1^1 or ^^^^WBC
        String testIdField = getField(fields, 2);
        result.setTestCode(extractTestCode(testIdField));

        result.setResultValue(getField(fields, 3));
        result.setUnit(getField(fields, 4));
        result.setReferenceRange(getField(fields, 5));
        result.setAbnormalFlag(getField(fields, 6));
        result.setResultStatus(getField(fields, 8));
        result.setOperatorId(getField(fields, 10));
        result.setTestCompletedDateTime(getField(fields, 12));
        result.setInstrumentId(getField(fields, 13));

        log.debug("Parsed Result: test={}, value={} {}, flag={}",
                  result.getTestCode(), result.getResultValue(),
                  result.getUnit(), result.getAbnormalFlag());
        return result;
    }

    private TerminatorRecord parseTerminator(String record) {
        String[] fields = splitFields(record);
        TerminatorRecord terminator = new TerminatorRecord();

        terminator.setSequenceNumber(parseIntSafe(getField(fields, 1)));
        terminator.setTerminationCode(getField(fields, 2));

        return terminator;
    }

    /**
     * Extract the test code from XN-series Universal Test ID format.
     * Input: "^^^^WBC^1^1" or "^^^^WBC" → Output: "WBC"
     */
    String extractTestCode(String universalTestId) {
        if (universalTestId == null || universalTestId.isEmpty()) {
            return null;
        }

        String[] components = universalTestId.split("\\^", -1);
        // For XN series, format is typically: ^^^^TestCode^DilutionRatio^ResultType
        // The test code is at index 4 (after 4 empty components)
        if (components.length > 4 && !components[4].isEmpty()) {
            return components[4];
        }

        // Fallback: find the first non-empty component
        for (String component : components) {
            if (!component.isEmpty()) {
                return component;
            }
        }

        return universalTestId;
    }

    private String[] splitFields(String record) {
        // Split by field delimiter, preserving empty trailing fields
        return record.split("\\|", -1);
    }

    private String getField(String[] fields, int index) {
        if (index < fields.length) {
            String value = fields[index].trim();
            return value.isEmpty() ? null : value;
        }
        return null;
    }

    private String getComponent(String[] components, int index) {
        if (index < components.length) {
            String value = components[index].trim();
            return value.isEmpty() ? null : value;
        }
        return null;
    }

    private int parseIntSafe(String value) {
        if (value == null || value.isEmpty()) {
            return 0;
        }
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
