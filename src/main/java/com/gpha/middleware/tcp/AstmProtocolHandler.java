package com.gpha.middleware.tcp;

import com.gpha.middleware.protocol.AstmFrame;
import com.gpha.middleware.protocol.AstmState;
import com.gpha.middleware.protocol.ControlSignal;
import com.gpha.middleware.service.ResultPersistenceService;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.SimpleChannelInboundHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.InetSocketAddress;
import java.util.ArrayList;
import java.util.List;

/**
 * ASTM E1381-95 state machine handler.
 *
 * Manages the per-connection protocol flow:
 * IDLE → recv ENQ → send ACK → ESTABLISHED → recv frames → recv EOT → process → IDLE
 *
 * One instance per connection (not sharable).
 */
public class AstmProtocolHandler extends SimpleChannelInboundHandler<Object> {

    private static final Logger log = LoggerFactory.getLogger(AstmProtocolHandler.class);
    private static final int MAX_RETRIES = 6;

    private final ResultPersistenceService persistenceService;
    private final int maxRetries;

    private AstmState state = AstmState.IDLE;
    private final List<String> recordBuffer = new ArrayList<>();
    private final StringBuilder partialRecord = new StringBuilder();
    private int consecutiveNakCount = 0;

    public AstmProtocolHandler(ResultPersistenceService persistenceService, int maxRetries) {
        this.persistenceService = persistenceService;
        this.maxRetries = maxRetries;
    }

    public AstmProtocolHandler(ResultPersistenceService persistenceService) {
        this(persistenceService, MAX_RETRIES);
    }

    @Override
    public void channelActive(ChannelHandlerContext ctx) {
        log.info("New connection from {}", ctx.channel().remoteAddress());
    }

    @Override
    public void channelInactive(ChannelHandlerContext ctx) {
        log.info("Connection closed from {}", ctx.channel().remoteAddress());
        if (state == AstmState.ESTABLISHED && !recordBuffer.isEmpty()) {
            log.warn("Connection closed with {} buffered records (not processed)",
                     recordBuffer.size());
        }
        resetState();
    }

    @Override
    protected void channelRead0(ChannelHandlerContext ctx, Object msg) {
        if (msg instanceof ControlSignal signal) {
            handleControlSignal(ctx, signal);
        } else if (msg instanceof AstmFrame frame) {
            handleDataFrame(ctx, frame);
        } else {
            log.warn("Unexpected message type: {}", msg.getClass().getName());
        }
    }

    private void handleControlSignal(ChannelHandlerContext ctx, ControlSignal signal) {
        switch (signal) {
            case ENQ -> {
                if (state == AstmState.IDLE) {
                    state = AstmState.ESTABLISHED;
                    recordBuffer.clear();
                    partialRecord.setLength(0);
                    consecutiveNakCount = 0;
                    ctx.writeAndFlush(ControlSignal.ACK);
                    log.info("Session ESTABLISHED with {}", ctx.channel().remoteAddress());
                } else {
                    log.warn("Received ENQ in state {} — sending NAK", state);
                    ctx.writeAndFlush(ControlSignal.NAK);
                }
            }
            case EOT -> {
                if (state == AstmState.ESTABLISHED) {
                    log.info("EOT received. Processing {} records from {}",
                             recordBuffer.size(), ctx.channel().remoteAddress());
                    processBufferedRecords(ctx);
                } else {
                    log.debug("EOT received in state {} — ignoring", state);
                }
                resetState();
            }
            default -> log.warn("Unexpected control signal {} in state {}", signal, state);
        }
    }

    private void handleDataFrame(ChannelHandlerContext ctx, AstmFrame frame) {
        if (state != AstmState.ESTABLISHED) {
            log.warn("Data frame received in state {} — ignoring", state);
            return;
        }

        if (frame.checksumValid()) {
            consecutiveNakCount = 0;

            // Accumulate record data
            partialRecord.append(frame.recordData());

            if (frame.complete()) {
                // ETX — this frame completes the current record(s)
                // A frame may contain multiple records separated by CR
                String fullData = partialRecord.toString();
                String[] records = fullData.split("\r", -1);
                for (String rec : records) {
                    String trimmed = rec.trim();
                    if (!trimmed.isEmpty()) {
                        recordBuffer.add(trimmed);
                    }
                }
                partialRecord.setLength(0);
            }
            // If ETB (not complete), partialRecord keeps accumulating

            ctx.writeAndFlush(ControlSignal.ACK);
        } else {
            consecutiveNakCount++;
            if (consecutiveNakCount > maxRetries) {
                log.error("Max retries ({}) exceeded for frame from {}. Aborting session.",
                          maxRetries, ctx.channel().remoteAddress());
                ctx.writeAndFlush(ControlSignal.EOT);
                resetState();
            } else {
                log.warn("Checksum failed (attempt {}/{}), sending NAK to {}",
                         consecutiveNakCount, maxRetries, ctx.channel().remoteAddress());
                ctx.writeAndFlush(ControlSignal.NAK);
            }
        }
    }

    private void processBufferedRecords(ChannelHandlerContext ctx) {
        if (recordBuffer.isEmpty()) {
            log.debug("No records to process");
            return;
        }

        String sourceIp = "unknown";
        try {
            InetSocketAddress remoteAddress = (InetSocketAddress) ctx.channel().remoteAddress();
            sourceIp = remoteAddress.getAddress().getHostAddress();
        } catch (Exception e) {
            log.warn("Could not determine source IP", e);
        }

        // Process on a separate thread to avoid blocking Netty I/O
        List<String> records = new ArrayList<>(recordBuffer);
        String ip = sourceIp;
        ctx.channel().eventLoop().parent().next().execute(() -> {
            try {
                persistenceService.processMessage(records, ip);
            } catch (Exception e) {
                log.error("Failed to persist message from {}", ip, e);
            }
        });
    }

    private void resetState() {
        state = AstmState.IDLE;
        recordBuffer.clear();
        partialRecord.setLength(0);
        consecutiveNakCount = 0;
    }

    @Override
    public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) {
        log.error("Exception in ASTM handler for {}: {}",
                  ctx.channel().remoteAddress(), cause.getMessage(), cause);
        resetState();
        ctx.close();
    }

    // Visible for testing
    AstmState getState() {
        return state;
    }
}
