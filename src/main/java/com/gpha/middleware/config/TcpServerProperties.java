package com.gpha.middleware.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "astm.tcp")
public class TcpServerProperties {

    private String bindAddress = "0.0.0.0";
    private int port = 5000;
    private int maxFrameRetries = 6;
    private int receiveTimeoutMs = 30000;

    public String getBindAddress() { return bindAddress; }
    public void setBindAddress(String bindAddress) { this.bindAddress = bindAddress; }

    public int getPort() { return port; }
    public void setPort(int port) { this.port = port; }

    public int getMaxFrameRetries() { return maxFrameRetries; }
    public void setMaxFrameRetries(int maxFrameRetries) { this.maxFrameRetries = maxFrameRetries; }

    public int getReceiveTimeoutMs() { return receiveTimeoutMs; }
    public void setReceiveTimeoutMs(int receiveTimeoutMs) { this.receiveTimeoutMs = receiveTimeoutMs; }
}
