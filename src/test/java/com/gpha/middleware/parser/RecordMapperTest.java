package com.gpha.middleware.parser;

import com.gpha.middleware.entity.AnalysisOrder;
import com.gpha.middleware.entity.PatientInfo;
import com.gpha.middleware.entity.TestResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RecordMapperTest {

    private RecordMapper mapper;

    @BeforeEach
    void setUp() {
        mapper = new RecordMapper();
    }

    @Test
    void mapsPatientRecord() {
        PatientRecord record = new PatientRecord();
        record.setPatientId("PAT001");
        record.setLastName("Doe");
        record.setFirstName("John");
        record.setMiddleName("A");
        record.setDateOfBirth("19850315");
        record.setSex("M");

        PatientInfo entity = mapper.toPatientEntity(record);

        assertEquals("PAT001", entity.getPatientId());
        assertEquals("Doe", entity.getLastName());
        assertEquals("John", entity.getFirstName());
        assertEquals(LocalDate.of(1985, 3, 15), entity.getDateOfBirth());
        assertEquals("M", entity.getSex());
    }

    @Test
    void mapsOrderEntity() {
        AstmMessage message = new AstmMessage();

        HeaderRecord header = new HeaderRecord();
        header.setSenderName("XN-1000^00-12^V5.0");
        header.setMessageDateTime("20241124153200");
        message.setHeader(header);

        OrderRecord order = new OrderRecord();
        order.setSampleId("SMPL001");
        order.setOrderDateTime("20241124153000");
        message.setOrder(order);

        PatientInfo patient = new PatientInfo();
        patient.setPatientId("PAT001");

        AnalysisOrder entity = mapper.toOrderEntity(message, patient);

        assertEquals("SMPL001", entity.getSampleId());
        assertEquals("XN-1000", entity.getAnalyzerName());
        assertEquals(LocalDateTime.of(2024, 11, 24, 15, 32, 0), entity.getMessageDatetime());
        assertSame(patient, entity.getPatient());
    }

    @Test
    void mapsResultEntities() {
        ResultRecord r1 = new ResultRecord();
        r1.setSequenceNumber(1);
        r1.setTestCode("WBC");
        r1.setResultValue("7.52");
        r1.setUnit("10*3/uL");
        r1.setReferenceRange("4.00~10.00");
        r1.setAbnormalFlag("N");
        r1.setResultStatus("F");
        r1.setTestCompletedDateTime("20241124153200");
        r1.setInstrumentId("XN-1000");

        AnalysisOrder order = new AnalysisOrder();
        order.setSampleId("SMPL001");

        List<TestResult> entities = mapper.toResultEntities(List.of(r1), order);

        assertEquals(1, entities.size());
        TestResult entity = entities.get(0);
        assertEquals("WBC", entity.getTestCode());
        assertEquals("White Blood Cells", entity.getTestName());
        assertEquals("7.52", entity.getResultValue());
        assertEquals(new BigDecimal("7.52"), entity.getResultNumeric());
        assertEquals("10*3/uL", entity.getUnit());
        assertEquals("4.00~10.00", entity.getReferenceRange());
        assertEquals("N", entity.getAbnormalFlag());
        assertEquals("Normal", entity.getAbnormalFlagText());
        assertEquals("F", entity.getResultStatus());
    }

    @Test
    void resolveTestName_knownCodes() {
        assertEquals("White Blood Cells", mapper.resolveTestName("WBC"));
        assertEquals("Red Blood Cells", mapper.resolveTestName("RBC"));
        assertEquals("Hemoglobin", mapper.resolveTestName("HGB"));
        assertEquals("Platelets", mapper.resolveTestName("PLT"));
        assertEquals("Neutrophils (Percentage)", mapper.resolveTestName("NEUT%"));
    }

    @Test
    void resolveTestName_unknownCode_returnsCodeAsIs() {
        assertEquals("UNKNOWN_TEST", mapper.resolveTestName("UNKNOWN_TEST"));
    }

    @Test
    void resolveAbnormalFlagText() {
        assertEquals("Normal", mapper.resolveAbnormalFlagText("N"));
        assertEquals("Low", mapper.resolveAbnormalFlagText("L"));
        assertEquals("High", mapper.resolveAbnormalFlagText("H"));
        assertEquals("Critical Low", mapper.resolveAbnormalFlagText("LL"));
        assertEquals("Critical High", mapper.resolveAbnormalFlagText("HH"));
    }

    @Test
    void parseDateTime_valid() {
        LocalDateTime result = mapper.parseDateTime("20241124153200");
        assertEquals(LocalDateTime.of(2024, 11, 24, 15, 32, 0), result);
    }

    @Test
    void parseDateTime_null() {
        assertNull(mapper.parseDateTime(null));
        assertNull(mapper.parseDateTime(""));
    }

    @Test
    void parseDateTime_invalid() {
        assertNull(mapper.parseDateTime("not-a-date"));
    }

    @Test
    void parseDate_valid() {
        LocalDate result = mapper.parseDate("19850315");
        assertEquals(LocalDate.of(1985, 3, 15), result);
    }

    @Test
    void mapsNullPatientRecord() {
        assertNull(mapper.toPatientEntity(null));
    }

    @Test
    void handlesNonNumericResultValue() {
        ResultRecord r1 = new ResultRecord();
        r1.setSequenceNumber(1);
        r1.setTestCode("WBC");
        r1.setResultValue(">100");
        r1.setUnit("10*3/uL");

        AnalysisOrder order = new AnalysisOrder();
        order.setSampleId("SMPL001");

        List<TestResult> entities = mapper.toResultEntities(List.of(r1), order);
        assertEquals(">100", entities.get(0).getResultValue());
        assertNull(entities.get(0).getResultNumeric());
    }
}
