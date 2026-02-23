package com.gpha.middleware.tcp;

import com.gpha.middleware.config.TcpServerProperties;
import com.gpha.middleware.service.ResultPersistenceService;
import io.netty.bootstrap.ServerBootstrap;
import io.netty.channel.Channel;
import io.netty.channel.ChannelOption;
import io.netty.channel.EventLoopGroup;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.channel.socket.nio.NioServerSocketChannel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.net.InetSocketAddress;

/**
 * Netty TCP server that listens for ASTM connections from the Sysmex analyzer.
 */
@Component
public class AstmTcpServer {

    private static final Logger log = LoggerFactory.getLogger(AstmTcpServer.class);

    private final TcpServerProperties properties;
    private final ResultPersistenceService persistenceService;

    private EventLoopGroup bossGroup;
    private EventLoopGroup workerGroup;
    private Channel serverChannel;

    public AstmTcpServer(TcpServerProperties properties,
                          ResultPersistenceService persistenceService) {
        this.properties = properties;
        this.persistenceService = persistenceService;
    }

    public void start() throws InterruptedException {
        bossGroup = new NioEventLoopGroup(1);
        workerGroup = new NioEventLoopGroup();

        ServerBootstrap bootstrap = new ServerBootstrap();
        bootstrap.group(bossGroup, workerGroup)
                .channel(NioServerSocketChannel.class)
                .option(ChannelOption.SO_REUSEADDR, true)
                .option(ChannelOption.SO_BACKLOG, 128)
                .childOption(ChannelOption.TCP_NODELAY, true)
                .childOption(ChannelOption.SO_KEEPALIVE, true)
                .childHandler(new AstmChannelInitializer(persistenceService, properties));

        InetSocketAddress bindAddress = new InetSocketAddress(
                properties.getBindAddress(), properties.getPort());

        serverChannel = bootstrap.bind(bindAddress).sync().channel();

        log.info("ASTM TCP server listening on {}:{}", properties.getBindAddress(), properties.getPort());
    }

    public void stop() {
        log.info("Stopping ASTM TCP server...");
        try {
            if (serverChannel != null) {
                serverChannel.close().sync();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } finally {
            if (workerGroup != null) {
                workerGroup.shutdownGracefully();
            }
            if (bossGroup != null) {
                bossGroup.shutdownGracefully();
            }
        }
        log.info("ASTM TCP server stopped");
    }

    /**
     * Returns the actual port the server is listening on.
     * Useful for tests that bind to port 0.
     */
    public int getPort() {
        if (serverChannel != null && serverChannel.localAddress() instanceof InetSocketAddress addr) {
            return addr.getPort();
        }
        return properties.getPort();
    }
}
