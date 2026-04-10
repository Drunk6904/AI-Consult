package com.zhuofeng.ai_consult_backend.config;

import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class StreamingConfig {

    @Value("${dify.streaming.enabled:enabled}")
    private String streamingEnabled;

    @Value("${dify.streaming.timeout:30}")
    private int streamingTimeout;

    @Value("${dify.streaming.retry.max:3}")
    private int streamingRetryMax;

    private static final String ENABLED = "enabled";
    private static final String DISABLED = "disabled";

    @PostConstruct
    public void validateConfig() {
        if (streamingEnabled == null || streamingEnabled.trim().isEmpty()) {
            streamingEnabled = ENABLED;
        } else {
            streamingEnabled = streamingEnabled.trim().toLowerCase();
            if (!ENABLED.equals(streamingEnabled) && !DISABLED.equals(streamingEnabled)) {
                streamingEnabled = ENABLED;
            }
        }

        if (streamingTimeout <= 0) {
            streamingTimeout = 30;
        }

        if (streamingRetryMax < 0) {
            streamingRetryMax = 3;
        }
    }

    public boolean isStreamingEnabled() {
        return ENABLED.equals(streamingEnabled);
    }

    public int getStreamingTimeout() {
        return streamingTimeout;
    }

    public int getStreamingRetryMax() {
        return streamingRetryMax;
    }

    public String getStreamingEnabledRaw() {
        return streamingEnabled;
    }
}