package com.gpha.middleware.integration;

import com.gpha.middleware.protocol.AstmChecksumUtil;
import com.gpha.middleware.protocol.AstmConstants;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * Test utility that simulates a Sysmex XN-Series analyzer sending ASTM messages.
 * Used in integration tests to verify the middleware end-to-end.
 */
public class AstmSimulator implements AutoCloseable {

    private final Socket socket;
    private final InputStream in;
    private final OutputStream out;

    public AstmSimulator(String host, int port) throws IOException {
        socket = new Socket(host, port);
        socket.setSoTimeout(5000);
        in = socket.getInputStream();
        out = socket.getOutputStream();
    }

    /**
     * Send a complete ASTM session: ENQ → wait ACK → send frames → send EOT.
     */
    public void sendMessage(List<String> records) throws IOException {
        // 1. Send ENQ
        sendByte(AstmConstants.ENQ);
        byte response = readByte();
        if (response != AstmConstants.ACK) {
            throw new IOException("Expected ACK after ENQ, got: 0x" + String.format("%02X", response));
        }

        // 2. Send each record as a frame
        int frameNumber = 1;
        for (String record : records) {
            sendFrame(frameNumber, record);
            response = readByte();
            if (response != AstmConstants.ACK) {
                throw new IOException("Expected ACK after frame, got: 0x" + String.format("%02X", response));
            }
            frameNumber = (frameNumber % 7) + 1; // cycle 1-7
        }

        // 3. Send EOT
        sendByte(AstmConstants.EOT);
    }

    /**
     * Send a single data frame with correct checksum.
     * Frame format: STX FN DATA CR ETX CS1 CS2 CR LF
     */
    public void sendFrame(int frameNumber, String recordData) throws IOException {
        byte fn = (byte) ('0' + (frameNumber % 8));
        byte[] dataBytes = recordData.getBytes(StandardCharsets.US_ASCII);

        // Build checksum content: FN + DATA + CR + ETX
        byte[] checksumContent = new byte[1 + dataBytes.length + 1 + 1];
        checksumContent[0] = fn;
        System.arraycopy(dataBytes, 0, checksumContent, 1, dataBytes.length);
        checksumContent[checksumContent.length - 2] = AstmConstants.CR;
        checksumContent[checksumContent.length - 1] = AstmConstants.ETX;

        String checksum = AstmChecksumUtil.calculate(checksumContent);
        byte[] csBytes = checksum.getBytes(StandardCharsets.US_ASCII);

        // Write full frame
        out.write(AstmConstants.STX);
        out.write(checksumContent);
        out.write(csBytes);
        out.write(AstmConstants.CR);
        out.write(AstmConstants.LF);
        out.flush();
    }

    /**
     * Send a frame with an intentionally bad checksum.
     */
    public void sendBadFrame(int frameNumber, String recordData) throws IOException {
        byte fn = (byte) ('0' + (frameNumber % 8));
        byte[] dataBytes = recordData.getBytes(StandardCharsets.US_ASCII);

        byte[] checksumContent = new byte[1 + dataBytes.length + 1 + 1];
        checksumContent[0] = fn;
        System.arraycopy(dataBytes, 0, checksumContent, 1, dataBytes.length);
        checksumContent[checksumContent.length - 2] = AstmConstants.CR;
        checksumContent[checksumContent.length - 1] = AstmConstants.ETX;

        // Write frame with bad checksum "00"
        out.write(AstmConstants.STX);
        out.write(checksumContent);
        out.write("00".getBytes(StandardCharsets.US_ASCII));
        out.write(AstmConstants.CR);
        out.write(AstmConstants.LF);
        out.flush();
    }

    public void sendByte(byte b) throws IOException {
        out.write(b);
        out.flush();
    }

    public byte readByte() throws IOException {
        int b = in.read();
        if (b == -1) {
            throw new IOException("Connection closed");
        }
        return (byte) b;
    }

    @Override
    public void close() throws IOException {
        socket.close();
    }
}
