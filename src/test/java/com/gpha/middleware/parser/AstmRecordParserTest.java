package com.gpha.middleware.parser;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class AstmRecordParserTest {

    private AstmRecordParser parser;

    @BeforeEach
    void setUp() {
        parser = new AstmRecordParser();
    }

    @Test
    void parsesHeaderRecord() {
        List<String> records = List.of("H|\\^&|||XN-1000^00-12^V5.0|||||||P|1|20241124153200");
        AstmMessage message = parser.parse(records);

        assertNotNull(message.getHeader());
        assertEquals("XN-1000^00-12^V5.0", message.getHeader().getSenderName());
        assertEquals("P", message.getHeader().getProcessingId());
        assertEquals("20241124153200", message.getHeader().getMessageDateTime());
    }

    @Test
    void parsesPatientRecord() {
        List<String> records = List.of("P|1||PAT001||Doe^John^A||19850315|M");
        AstmMessage message = parser.parse(records);

        assertNotNull(message.getPatient());
        assertEquals("PAT001", message.getPatient().getPatientId());
        assertEquals("Doe", message.getPatient().getLastName());
        assertEquals("John", message.getPatient().getFirstName());
        assertEquals("A", message.getPatient().getMiddleName());
        assertEquals("19850315", message.getPatient().getDateOfBirth());
        assertEquals("M", message.getPatient().getSex());
    }

    @Test
    void parsesOrderRecord() {
        List<String> records = List.of(
                "O|1|SMPL001||^^^^WBC\\^^^^RBC\\^^^^HGB|R||20241124153000");
        AstmMessage message = parser.parse(records);

        assertNotNull(message.getOrder());
        assertEquals("SMPL001", message.getOrder().getSampleId());
        assertEquals(3, message.getOrder().getTestIds().size());
        assertEquals("R", message.getOrder().getPriority());
    }

    @Test
    void parsesResultRecord() {
        List<String> records = List.of(
                "R|1|^^^^WBC|7.52|10*3/uL|4.00~10.00|N||F||||20241124153200|XN-1000");
        AstmMessage message = parser.parse(records);

        assertEquals(1, message.getResults().size());
        ResultRecord result = message.getResults().get(0);
        assertEquals("WBC", result.getTestCode());
        assertEquals("7.52", result.getResultValue());
        assertEquals("10*3/uL", result.getUnit());
        assertEquals("4.00~10.00", result.getReferenceRange());
        assertEquals("N", result.getAbnormalFlag());
        assertEquals("F", result.getResultStatus());
        assertEquals("XN-1000", result.getInstrumentId());
    }

    @Test
    void parsesTerminatorRecord() {
        List<String> records = List.of("L|1|N");
        AstmMessage message = parser.parse(records);

        assertNotNull(message.getTerminator());
        assertEquals(1, message.getTerminator().getSequenceNumber());
        assertEquals("N", message.getTerminator().getTerminationCode());
    }

    @Test
    void parsesCompleteMessage() throws IOException {
        // Load from test fixture
        List<String> records = Files.readAllLines(
                Path.of("src/test/resources/sample-astm-message.txt"));
        AstmMessage message = parser.parse(records);

        assertNotNull(message.getHeader());
        assertNotNull(message.getPatient());
        assertNotNull(message.getOrder());
        assertEquals(13, message.getResults().size());
        assertNotNull(message.getTerminator());

        // Verify specific results
        assertEquals("WBC", message.getResults().get(0).getTestCode());
        assertEquals("PLT", message.getResults().get(7).getTestCode());
        assertEquals("BASO%", message.getResults().get(12).getTestCode());
    }

    @Test
    void extractTestCode_xnFormat() {
        assertEquals("WBC", parser.extractTestCode("^^^^WBC"));
        assertEquals("WBC", parser.extractTestCode("^^^^WBC^1^1"));
        assertEquals("NEUT%", parser.extractTestCode("^^^^NEUT%"));
        assertEquals("RET-He", parser.extractTestCode("^^^^RET-He"));
    }

    @Test
    void extractTestCode_nullAndEmpty() {
        assertNull(parser.extractTestCode(null));
        assertNull(parser.extractTestCode(""));
    }

    @Test
    void handlesEmptyRecords() {
        List<String> records = List.of("", "  ");
        AstmMessage message = parser.parse(records);
        assertNull(message.getHeader());
        assertNull(message.getPatient());
    }

    @Test
    void handlesMalformedRecord() {
        // Should not throw — logs warning and skips
        List<String> records = List.of("R|invalid_data_without_enough_fields");
        AstmMessage message = parser.parse(records);
        assertEquals(1, message.getResults().size());
    }

    @Test
    void parsesMultipleResultRecords() {
        List<String> records = Arrays.asList(
                "R|1|^^^^WBC|7.52|10*3/uL|4.00~10.00|N||F||||20241124153200|XN-1000",
                "R|2|^^^^RBC|4.85|10*6/uL|4.50~5.50|N||F||||20241124153200|XN-1000",
                "R|3|^^^^HGB|14.2|g/dL|13.0~17.0|N||F||||20241124153200|XN-1000"
        );
        AstmMessage message = parser.parse(records);
        assertEquals(3, message.getResults().size());
        assertEquals("WBC", message.getResults().get(0).getTestCode());
        assertEquals("RBC", message.getResults().get(1).getTestCode());
        assertEquals("HGB", message.getResults().get(2).getTestCode());
    }
}
