package com.zhuofeng.ai_consult_backend.service;

import com.zhuofeng.ai_consult_backend.config.StreamingConfig;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class StreamingErrorHandler {

    @Autowired
    private StreamingConfig streamingConfig;

    private static final long BASE_DELAY_MS = 1000L;

    private final Map<String, RetryContext> retryContexts = new ConcurrentHashMap<>();

    public static class RetryContext {
        private int attemptCount;
        private Throwable lastError;
        private Instant nextRetryTime;

        public RetryContext() {
            this.attemptCount = 0;
            this.lastError = null;
            this.nextRetryTime = Instant.now();
        }

        public int getAttemptCount() {
            return attemptCount;
        }

        public void setAttemptCount(int attemptCount) {
            this.attemptCount = attemptCount;
        }

        public Throwable getLastError() {
            return lastError;
        }

        public void setLastError(Throwable lastError) {
            this.lastError = lastError;
        }

        public Instant getNextRetryTime() {
            return nextRetryTime;
        }

        public void setNextRetryTime(Instant nextRetryTime) {
            this.nextRetryTime = nextRetryTime;
        }

        public void incrementAttempt() {
            this.attemptCount++;
        }
    }

    public RetryContext handleConnectionError(String sessionId, Throwable error) {
        RetryContext context = getRetryContext(sessionId);
        context.setLastError(error);
        context.incrementAttempt();

        long backoffDelay = calculateBackoffDelay(context.getAttemptCount());
        context.setNextRetryTime(Instant.now().plusMillis(backoffDelay));

        return context;
    }

    public boolean shouldRetry(String sessionId) {
        RetryContext context = retryContexts.get(sessionId);
        if (context == null) {
            return true;
        }
        return context.getAttemptCount() < streamingConfig.getStreamingRetryMax();
    }

    public long calculateBackoffDelay(int attemptCount) {
        if (attemptCount <= 0) {
            return 0;
        }
        return BASE_DELAY_MS * (1L << (attemptCount - 1));
    }

    public void resetRetryContext(String sessionId) {
        retryContexts.remove(sessionId);
    }

    public RetryContext getRetryContext(String sessionId) {
        return retryContexts.computeIfAbsent(sessionId, k -> new RetryContext());
    }

    public void removeRetryContext(String sessionId) {
        retryContexts.remove(sessionId);
    }

    public int getRetryContextCount() {
        return retryContexts.size();
    }

    public void clearAllRetryContexts() {
        retryContexts.clear();
    }

    public reactor.core.publisher.Flux<Map<String, Object>> handleError(Throwable error, String sessionId) {
        RetryContext context = handleConnectionError(sessionId, error);

        if (shouldRetry(sessionId)) {
            return reactor.core.publisher.Flux.empty();
        } else {
            Map<String, Object> errorEvent = new java.util.HashMap<>();
            errorEvent.put("event", "error");
            errorEvent.put("error_type", error.getClass().getSimpleName());
            errorEvent.put("error_message", error.getMessage());
            errorEvent.put("session_id", sessionId);
            errorEvent.put("is_end", true);
            return reactor.core.publisher.Flux.just(errorEvent);
        }
    }
}