package com.gpha.middleware.tcp;

import com.gpha.middleware.protocol.ControlSignal;
import io.netty.buffer.ByteBuf;
import io.netty.channel.ChannelHandlerContext;
import io.netty.handler.codec.MessageToByteEncoder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Encodes outbound ControlSignal values to their single-byte representations.
 */
public class AstmFrameEncoder extends MessageToByteEncoder<ControlSignal> {

    private static final Logger log = LoggerFactory.getLogger(AstmFrameEncoder.class);

    @Override
    protected void encode(ChannelHandlerContext ctx, ControlSignal msg, ByteBuf out) {
        log.debug("Sending control signal: {}", msg);
        out.writeByte(msg.getValue());
    }
}
