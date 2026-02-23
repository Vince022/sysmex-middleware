package com.gpha.middleware.tcp;

import com.gpha.middleware.protocol.AstmChecksumUtil;
import com.gpha.middleware.protocol.AstmConstants;
import com.gpha.middleware.protocol.AstmFrame;
import com.gpha.middleware.protocol.ControlSignal;
import io.netty.buffer.ByteBuf;
import io.netty.channel.ChannelHandlerContext;
import io.netty.handler.codec.ByteToMessageDecoder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * Decodes raw TCP bytes into ASTM control signals and data frames.
 *
 * Input bytes: ENQ | STX FN DATA CR ETX CS1 CS2 CR LF | EOT
 * Output:      ControlSignal(ENQ) | AstmFrame(...) | ControlSignal(EOT)
 */
public class AstmFrameDecoder extends ByteToMessageDecoder {

    private static final Logger log = LoggerFactory.getLogger(AstmFrameDecoder.class);

    @Override
    protected void decode(ChannelHandlerContext ctx, ByteBuf in, List<Object> out) {
        while (in.isReadable()) {
            in.markReaderIndex();
            byte firstByte = in.readByte();

            // Check for single-byte control signals
            ControlSignal signal = ControlSignal.fromByte(firstByte);
            if (signal != null) {
                log.debug("Decoded control signal: {}", signal);
                out.add(signal);
                continue;
            }

            // Check for STX (start of data frame)
            if (firstByte == AstmConstants.STX) {
                // Need to find CR LF that terminates the frame
                // Frame format: STX FN DATA CR ETX/ETB CS1 CS2 CR LF
                int frameStart = in.readerIndex(); // points to FN (byte after STX)
                int searchStart = in.readerIndex();
                int searchEnd = in.writerIndex();

                int crlfIndex = findCrLf(in, searchStart, searchEnd);
                if (crlfIndex < 0) {
                    // Not enough data yet — reset and wait
                    in.resetReaderIndex();
                    return;
                }

                // We have a complete frame: FN DATA CR ETX/ETB CS1 CS2 [CR LF]
                // Extract bytes from FN up to (not including) CR LF
                int frameLength = crlfIndex - frameStart;
                byte[] frameBytes = new byte[frameLength];
                in.readBytes(frameBytes);

                // Skip past CR LF
                in.skipBytes(2);

                // Parse the frame
                AstmFrame frame = parseFrame(frameBytes);
                if (frame != null) {
                    log.debug("Decoded frame #{}: valid={}, complete={}",
                              frame.frameNumber(), frame.checksumValid(), frame.complete());
                    out.add(frame);
                } else {
                    log.warn("Failed to parse ASTM frame");
                }
            } else {
                // Unknown byte — skip
                log.warn("Unexpected byte: 0x{}", String.format("%02X", firstByte));
            }
        }
    }

    /**
     * Find the position of CR LF in the buffer.
     * Returns the index of CR, or -1 if not found.
     */
    private int findCrLf(ByteBuf buf, int start, int end) {
        for (int i = start; i < end - 1; i++) {
            if (buf.getByte(i) == AstmConstants.CR && buf.getByte(i + 1) == AstmConstants.LF) {
                return i;
            }
        }
        return -1;
    }

    /**
     * Parse frame bytes (everything between STX and CR LF).
     *
     * Expected structure: FN DATA CR ETX/ETB CS1 CS2
     * where FN = frame number (single ASCII digit 0-7)
     */
    private AstmFrame parseFrame(byte[] frameBytes) {
        if (frameBytes.length < 5) {
            // Minimum: FN + CR + ETX + CS1 + CS2
            log.warn("Frame too short: {} bytes", frameBytes.length);
            return null;
        }

        // Frame number is the first byte
        int frameNumber = frameBytes[0] - '0';

        // Find ETX or ETB — it's after the last CR before the checksum
        int etxIndex = -1;
        boolean complete = true;
        for (int i = frameBytes.length - 3; i >= 1; i--) {
            if (frameBytes[i] == AstmConstants.ETX) {
                etxIndex = i;
                complete = true;
                break;
            } else if (frameBytes[i] == AstmConstants.ETB) {
                etxIndex = i;
                complete = false;
                break;
            }
        }

        if (etxIndex < 0) {
            log.warn("No ETX/ETB found in frame");
            return null;
        }

        // Record data is between frame number and CR before ETX/ETB
        // The CR before ETX is part of the record data per ASTM spec
        int dataEnd = etxIndex; // data goes up to but not including ETX/ETB
        // Actually per spec: FN <record data> CR ETX — the CR is a record terminator
        // We'll include everything between FN and ETX (exclusive) as record data
        String recordData = new String(frameBytes, 1, dataEnd - 1, StandardCharsets.US_ASCII).trim();

        // Checksum is the 2 characters after ETX/ETB
        String expectedChecksum = new String(frameBytes, etxIndex + 1, 2, StandardCharsets.US_ASCII);

        // Validate checksum: sum from FN through ETX/ETB
        boolean checksumValid = AstmChecksumUtil.validate(frameBytes, 0, etxIndex, expectedChecksum);

        return new AstmFrame(frameNumber, recordData, expectedChecksum, checksumValid, complete);
    }
}
