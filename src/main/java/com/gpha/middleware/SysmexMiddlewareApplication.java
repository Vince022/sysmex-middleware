package com.gpha.middleware;

import com.gpha.middleware.tcp.AstmTcpServer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;

import jakarta.annotation.PreDestroy;

@SpringBootApplication
public class SysmexMiddlewareApplication {

    private static final Logger log = LoggerFactory.getLogger(SysmexMiddlewareApplication.class);

    private final AstmTcpServer tcpServer;

    public SysmexMiddlewareApplication(AstmTcpServer tcpServer) {
        this.tcpServer = tcpServer;
    }

    public static void main(String[] args) {
        SpringApplication.run(SysmexMiddlewareApplication.class, args);
    }

    @EventListener(ApplicationReadyEvent.class)
    public void onApplicationReady() {
        try {
            tcpServer.start();
            log.info("GPHA Sysmex Middleware started successfully");
        } catch (Exception e) {
            log.error("Failed to start ASTM TCP server", e);
            throw new RuntimeException("Failed to start ASTM TCP server", e);
        }
    }

    @PreDestroy
    public void onShutdown() {
        log.info("Shutting down GPHA Sysmex Middleware...");
        tcpServer.stop();
    }
}
