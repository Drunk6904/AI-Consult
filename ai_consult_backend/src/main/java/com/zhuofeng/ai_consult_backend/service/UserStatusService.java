package com.zhuofeng.ai_consult_backend.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.messaging.simp.SimpMessageSendingOperations;
import org.springframework.stereotype.Service;

import jakarta.annotation.PreDestroy;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

@Service
public class UserStatusService {

    public enum Status {
        ONLINE, AWAY, OFFLINE
    }

    private static class UserSession {
        String sessionId;
        Long userId;
        Long recordId;
        Status status;
        LocalDateTime lastActiveAt;
        LocalDateTime lastMessageAt;

        UserSession(String sessionId, Long userId, Long recordId) {
            this.sessionId = sessionId;
            this.userId = userId;
            this.recordId = recordId;
            this.status = Status.ONLINE;
            this.lastActiveAt = LocalDateTime.now();
            this.lastMessageAt = LocalDateTime.now();
        }
    }

    private final Map<String, UserSession> sessions = new ConcurrentHashMap<>();
    private final Map<Long, String> userIdToSessionId = new ConcurrentHashMap<>();
    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();

    @Autowired(required = false)
    @Lazy
    private SimpMessageSendingOperations messagingTemplate;

    public UserStatusService() {
        scheduler.scheduleAtFixedRate(this::checkIdleUsers, 1, 1, TimeUnit.MINUTES);
    }

    public void userConnected(String sessionId, Long userId, Long recordId) {
        UserSession session = new UserSession(sessionId, userId, recordId);
        sessions.put(sessionId, session);
        userIdToSessionId.put(userId, sessionId);
        pushStatusToAgent(userId, Status.ONLINE, recordId);
    }

    public void userDisconnected(String sessionId) {
        UserSession session = sessions.remove(sessionId);
        if (session != null) {
            userIdToSessionId.remove(session.userId);
            pushStatusToAgent(session.userId, Status.OFFLINE, session.recordId);
        }
    }

    public void userSentMessage(Long userId, Long recordId) {
        String sessionId = userIdToSessionId.get(userId);
        if (sessionId != null) {
            UserSession session = sessions.get(sessionId);
            if (session != null) {
                session.lastMessageAt = LocalDateTime.now();
                session.lastActiveAt = LocalDateTime.now();
                if (session.status != Status.ONLINE) {
                    session.status = Status.ONLINE;
                    pushStatusToAgent(userId, Status.ONLINE, recordId);
                }
            }
        }
    }

    public void updateLastActive(Long userId) {
        String sessionId = userIdToSessionId.get(userId);
        if (sessionId != null) {
            UserSession session = sessions.get(sessionId);
            if (session != null) {
                session.lastActiveAt = LocalDateTime.now();
            }
        }
    }

    private void checkIdleUsers() {
        LocalDateTime now = LocalDateTime.now();
        for (Map.Entry<String, UserSession> entry : sessions.entrySet()) {
            UserSession session = entry.getValue();
            long idleMinutes = java.time.Duration.between(session.lastMessageAt, now).toMinutes();

            if (idleMinutes >= 3 && session.status != Status.AWAY && session.status != Status.OFFLINE) {
                session.status = Status.AWAY;
                pushStatusToAgent(session.userId, Status.AWAY, session.recordId);
            }

            if (idleMinutes >= 10 && session.status != Status.OFFLINE) {
                session.status = Status.OFFLINE;
                pushStatusToAgent(session.userId, Status.OFFLINE, session.recordId);
            }
        }
    }

    private void pushStatusToAgent(Long userId, Status status, Long recordId) {
        if (messagingTemplate == null || recordId == null) return;
        try {
            messagingTemplate.convertAndSend(
                "/topic/chat/" + recordId + "/messages",
                Map.of(
                    "type", "system",
                    "eventType", "user_status_change",
                    "userId", userId,
                    "status", status.name().toLowerCase(),
                    "timestamp", System.currentTimeMillis()
                )
            );
        } catch (Exception e) {
            // ignore
        }
    }

    @PreDestroy
    public void shutdown() {
        scheduler.shutdown();
    }
}
