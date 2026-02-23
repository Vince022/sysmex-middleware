package com.gpha.middleware.integration;

import com.gpha.middleware.entity.AnalysisOrder;
import com.gpha.middleware.entity.RawMessage;
import com.gpha.middleware.protocol.AstmConstants;
import com.gpha.middleware.repository.AnalysisOrderRepository;
import com.gpha.middleware.repository.RawMessageRepository;
import com.gpha.middleware.repository.TestResultRepository;
import com.gpha.middleware.tcp.AstmTcpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class AstmProtocolIntegrationTest {

    @Autowired
    private AstmTcpServer tcpServer;

    @Autowired
    private AnalysisOrderRepository orderRepo;

    @Autowired
    private TestResultRepository resultRepo;

    @Autowired
    private RawMessageRepository rawRepo;

    @BeforeEach
    void setUp() throws Exception {
        tcpServer.start();
    }

    @AfterEach
    void tearDown() {
        tcpServer.stop();
        resultRepo.deleteAll();
        orderRepo.deleteAll();
        rawRepo.deleteAll();
    }

    @Test
    void fullProtocolFlow_parsesAndPersistsResults() throws Exception {
        int port = tcpServer.getPort();

        List<String> records = List.of(
                "H|\\^&|||XN-1000^00-12^V5.0|||||||P|1|20241124153200",
                "P|1||PAT001||Doe^John^A||19850315|M",
                "O|1|SMPL001||^^^^WBC\\^^^^RBC\\^^^^HGB|R||20241124153000",
                "R|1|^^^^WBC|7.52|10*3/uL|4.00~10.00|N||F||||20241124153200|XN-1000",
                "R|2|^^^^RBC|4.85|10*6/uL|4.50~5.50|N||F||||20241124153200|XN-1000",
                "R|3|^^^^HGB|14.2|g/dL|13.0~17.0|N||F||||20241124153200|XN-1000",
                "L|1|N"
        );

        try (AstmSimulator simulator = new AstmSimulator("localhost", port)) {
            simulator.sendMessage(records);
        }

        // Allow time for async processing
        Thread.sleep(2000);

        // Verify order was created
        List<AnalysisOrder> orders = orderRepo.findAll();
        assertEquals(1, orders.size());
        assertEquals("SMPL001", orders.get(0).getSampleId());

        // Verify results were created
        var results = resultRepo.findByOrderId(orders.get(0).getId());
        assertEquals(3, results.size());

        // Verify raw message was archived
        List<RawMessage> rawMessages = rawRepo.findAll();
        assertEquals(1, rawMessages.size());
        assertTrue(rawMessages.get(0).isParsedSuccessfully());
    }

    @Test
    void badChecksum_triggersNakThenRecover() throws Exception {
        int port = tcpServer.getPort();

        try (AstmSimulator simulator = new AstmSimulator("localhost", port)) {
            // ENQ
            simulator.sendByte(AstmConstants.ENQ);
            byte response = simulator.readByte();
            assertEquals(AstmConstants.ACK, response);

            // Send bad frame — expect NAK
            simulator.sendBadFrame(1, "H|\\^&|||XN-1000");
            response = simulator.readByte();
            assertEquals(AstmConstants.NAK, response);

            // Resend with good checksum — expect ACK
            simulator.sendFrame(1, "H|\\^&|||XN-1000|||||||P|1|20241124153200");
            response = simulator.readByte();
            assertEquals(AstmConstants.ACK, response);

            // Send EOT
            simulator.sendByte(AstmConstants.EOT);
        }

        Thread.sleep(1000);

        // Raw message should still be saved
        List<RawMessage> rawMessages = rawRepo.findAll();
        assertEquals(1, rawMessages.size());
    }
}
