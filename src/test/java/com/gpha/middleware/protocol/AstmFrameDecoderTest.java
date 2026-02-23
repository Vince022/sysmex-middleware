package com.gpha.middleware.protocol;

import com.gpha.middleware.tcp.AstmFrameDecoder;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.embedded.EmbeddedChannel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

class AstmFrameDecoderTest {

    private EmbeddedChannel channel;

    @BeforeEach
    void setUp() {
        channel = new EmbeddedChannel(new AstmFrameDecoder());
    }

    @Test
    void decodesEnqSignal() {
        channel.writeInbound(Unpooled.wrappedBuffer(new byte[] { AstmConstants.ENQ }));
        ControlSignal signal = channel.readInbound();
        assertEquals(ControlSignal.ENQ, signal);
    }

    @Test
    void decodesEotSignal() {
        channel.writeInbound(Unpooled.wrappedBuffer(new byte[] { AstmConstants.EOT }));
        ControlSignal signal = channel.readInbound();
        assertEquals(ControlSignal.EOT, signal);
    }

    @Test
    void decodesAckSignal() {
        channel.writeInbound(Unpooled.wrappedBuffer(new byte[] { AstmConstants.ACK }));
        ControlSignal signal = channel.readInbound();
        assertEquals(ControlSignal.ACK, signal);
    }

    @Test
    void decodesNakSignal() {
        channel.writeInbound(Unpooled.wrappedBuffer(new byte[] { AstmConstants.NAK }));
        ControlSignal signal = channel.readInbound();
        assertEquals(ControlSignal.NAK, signal);
    }

    @Test
    void decodesCompleteDataFrame() {
        // Build a valid ASTM frame: STX FN DATA CR ETX CS1 CS2 CR LF
        byte[] frame = buildFrame("1", "H|\\^&|||XN-1000", AstmConstants.ETX);
        channel.writeInbound(Unpooled.wrappedBuffer(frame));

        AstmFrame decoded = channel.readInbound();
        assertNotNull(decoded);
        assertEquals(1, decoded.frameNumber());
        assertTrue(decoded.recordData().startsWith("H|"));
        assertTrue(decoded.checksumValid());
        assertTrue(decoded.complete());
    }

    @Test
    void decodesIntermediateFrame_etb() {
        byte[] frame = buildFrame("1", "H|\\^&|||XN-1000", AstmConstants.ETB);
        channel.writeInbound(Unpooled.wrappedBuffer(frame));

        AstmFrame decoded = channel.readInbound();
        assertNotNull(decoded);
        assertFalse(decoded.complete());
    }

    @Test
    void detectsBadChecksum() {
        // Build frame but corrupt the checksum
        byte[] frame = buildFrame("1", "H|\\^&|||XN-1000", AstmConstants.ETX);
        // Corrupt checksum (last 4 bytes before CR LF are CS1 CS2 CR LF... actually CS is before CR LF)
        // Frame structure: STX FN DATA CR ETX CS1 CS2 CR LF
        // Let's find and corrupt CS1
        for (int i = 0; i < frame.length; i++) {
            if (frame[i] == AstmConstants.ETX && i + 2 < frame.length) {
                frame[i + 1] = '0';
                frame[i + 2] = '0';
                break;
            }
        }
        channel.writeInbound(Unpooled.wrappedBuffer(frame));

        AstmFrame decoded = channel.readInbound();
        assertNotNull(decoded);
        assertFalse(decoded.checksumValid());
    }

    @Test
    void handlesPartialFrame_waitsForMoreData() {
        // Send STX and partial data without CR LF
        ByteBuf partial = Unpooled.buffer();
        partial.writeByte(AstmConstants.STX);
        partial.writeBytes("1H|partial".getBytes(StandardCharsets.US_ASCII));

        channel.writeInbound(partial);
        // Should produce nothing yet
        assertNull(channel.readInbound());
    }

    @Test
    void decodesMultipleControlSignalsInSequence() {
        ByteBuf buf = Unpooled.buffer();
        buf.writeByte(AstmConstants.ENQ);
        buf.writeByte(AstmConstants.EOT);
        channel.writeInbound(buf);

        assertEquals(ControlSignal.ENQ, channel.readInbound());
        assertEquals(ControlSignal.EOT, channel.readInbound());
    }

    /**
     * Builds a complete ASTM frame with correct checksum.
     */
    private byte[] buildFrame(String frameNumber, String data, byte terminator) {
        // Frame content for checksum: FN + DATA + CR + terminator
        byte[] fnBytes = frameNumber.getBytes(StandardCharsets.US_ASCII);
        byte[] dataBytes = data.getBytes(StandardCharsets.US_ASCII);

        // Content for checksum calculation: FN DATA CR ETX/ETB
        int checksumContentLength = fnBytes.length + dataBytes.length + 1 + 1; // +1 CR, +1 ETX/ETB
        byte[] checksumContent = new byte[checksumContentLength];
        int pos = 0;
        System.arraycopy(fnBytes, 0, checksumContent, pos, fnBytes.length);
        pos += fnBytes.length;
        System.arraycopy(dataBytes, 0, checksumContent, pos, dataBytes.length);
        pos += dataBytes.length;
        checksumContent[pos++] = AstmConstants.CR;
        checksumContent[pos] = terminator;

        String checksum = AstmChecksumUtil.calculate(checksumContent);

        // Full frame: STX + checksumContent + CS1 CS2 + CR LF
        byte[] csBytes = checksum.getBytes(StandardCharsets.US_ASCII);
        byte[] frame = new byte[1 + checksumContentLength + 2 + 2]; // STX + content + CS + CRLF
        int fpos = 0;
        frame[fpos++] = AstmConstants.STX;
        System.arraycopy(checksumContent, 0, frame, fpos, checksumContentLength);
        fpos += checksumContentLength;
        frame[fpos++] = csBytes[0];
        frame[fpos++] = csBytes[1];
        frame[fpos++] = AstmConstants.CR;
        frame[fpos] = AstmConstants.LF;

        return frame;
    }
}
