package com.gpha.middleware.tcp;

import com.gpha.middleware.config.TcpServerProperties;
import com.gpha.middleware.service.ResultPersistenceService;
import io.netty.channel.ChannelInitializer;
import io.netty.channel.ChannelPipeline;
import io.netty.channel.socket.SocketChannel;
import io.netty.handler.timeout.ReadTimeoutHandler;

import java.util.concurrent.TimeUnit;

/**
 * Initializes the Netty channel pipeline for each new ASTM connection.
 */
public class AstmChannelInitializer extends ChannelInitializer<SocketChannel> {

    private final ResultPersistenceService persistenceService;
    private final TcpServerProperties properties;

    public AstmChannelInitializer(ResultPersistenceService persistenceService,
                                   TcpServerProperties properties) {
        this.persistenceService = persistenceService;
        this.properties = properties;
    }

    @Override
    protected void initChannel(SocketChannel ch) {
        ChannelPipeline pipeline = ch.pipeline();

        // Timeout handler — close connection if no data for configured period
        pipeline.addLast("readTimeout",
                new ReadTimeoutHandler(properties.getReceiveTimeoutMs(), TimeUnit.MILLISECONDS));

        // ASTM frame decoder — raw bytes to ControlSignal/AstmFrame objects
        pipeline.addLast("frameDecoder", new AstmFrameDecoder());

        // ASTM frame encoder — ControlSignal objects to raw bytes
        pipeline.addLast("frameEncoder", new AstmFrameEncoder());

        // ASTM protocol handler — state machine (one per connection)
        pipeline.addLast("protocolHandler",
                new AstmProtocolHandler(persistenceService, properties.getMaxFrameRetries()));
    }
}
