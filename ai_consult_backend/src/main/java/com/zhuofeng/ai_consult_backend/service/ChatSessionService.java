package com.zhuofeng.ai_consult_backend.service;

import com.zhuofeng.ai_consult_backend.model.ChatSession;
import com.zhuofeng.ai_consult_backend.repository.ChatSessionRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class ChatSessionService {

    @Autowired
    private ChatSessionRepository sessionRepository;

    @Autowired
    private ChatMessageService chatMessageService;

    private static final int DEFAULT_SESSION_LIMIT = 30;
    private static final int SESSION_EXPIRE_DAYS = 365;

    @Transactional
    public ChatSession createSession(Long userId, String sessionKey, String title, String difyConversationId) {
        ChatSession session = new ChatSession();
        session.setUserId(userId);
        session.setSessionKey(sessionKey);
        session.setTitle(title != null ? title : "新会话");
        session.setDifyConversationId(difyConversationId);
        session.setStatus(1);
        session.setMessageCount(0);
        session.setExpiredAt(LocalDateTime.now().plusDays(SESSION_EXPIRE_DAYS));

        ChatSession saved = sessionRepository.save(session);

        if (userId != null) {
            cleanupOldSessions(userId, DEFAULT_SESSION_LIMIT);
        }

        return saved;
    }

    public Optional<ChatSession> getSessionById(Long id) {
        return sessionRepository.findById(id);
    }

    public Optional<ChatSession> getSessionByKey(String sessionKey) {
        return sessionRepository.findBySessionKey(sessionKey);
    }

    public Optional<ChatSession> getSessionByUserIdAndDifyConversationId(Long userId, String difyConversationId) {
        return sessionRepository.findByUserIdAndDifyConversationId(userId, difyConversationId);
    }

    public List<ChatSession> getSessionsByUserId(Long userId) {
        return sessionRepository.findByUserIdOrderByLastMessageTimeDesc(userId);
    }

    public Page<ChatSession> getSessionsByUserId(Long userId, int page, int size) {
        PageRequest pageRequest = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "lastMessageTime"));
        return sessionRepository.findByUserIdOrderByLastMessageTimeDesc(userId, pageRequest);
    }

    public List<ChatSession> getActiveSessionsByUserId(Long userId) {
        return sessionRepository.findActiveSessionsByUserId(userId, LocalDateTime.now());
    }

    @Transactional
    public ChatSession updateSession(Long id, String title, String difyConversationId, Integer messageCount,
                                     LocalDateTime lastMessageTime, String lastMessagePreview) {
        Optional<ChatSession> optional = sessionRepository.findById(id);
        if (optional.isPresent()) {
            ChatSession session = optional.get();
            if (title != null) {
                session.setTitle(title);
            }
            if (difyConversationId != null) {
                session.setDifyConversationId(difyConversationId);
            }
            if (messageCount != null) {
                session.setMessageCount(messageCount);
            }
            if (lastMessageTime != null) {
                session.setLastMessageTime(lastMessageTime);
            }
            if (lastMessagePreview != null) {
                session.setLastMessagePreview(lastMessagePreview);
            }
            return sessionRepository.save(session);
        }
        return null;
    }

    @Transactional
    public ChatSession updateLastMessage(Long sessionId, String preview, int messageCount) {
        Optional<ChatSession> optional = sessionRepository.findById(sessionId);
        if (optional.isPresent()) {
            ChatSession session = optional.get();
            session.setLastMessagePreview(preview);
            session.setMessageCount(messageCount);
            session.setLastMessageTime(LocalDateTime.now());
            return sessionRepository.save(session);
        }
        return null;
    }

    @Transactional
    public void deleteSession(Long id) {
        Optional<ChatSession> optional = sessionRepository.findById(id);
        if (optional.isPresent()) {
            chatMessageService.deleteBySessionId(id);
            sessionRepository.deleteById(id);
        }
    }

    @Transactional
    public void deleteSessionByKey(String sessionKey) {
        Optional<ChatSession> optional = sessionRepository.findBySessionKey(sessionKey);
        if (optional.isPresent()) {
            chatMessageService.deleteBySessionId(optional.get().getId());
            sessionRepository.delete(optional.get());
        }
    }

    @Transactional
    public void cleanupOldSessions(Long userId, int limit) {
        List<ChatSession> sessions = sessionRepository.findActiveSessionsByUserId(userId, LocalDateTime.now());
        if (sessions.size() > limit) {
            List<ChatSession> toDelete = sessions.subList(limit, sessions.size());
            for (ChatSession session : toDelete) {
                chatMessageService.deleteBySessionId(session.getId());
                sessionRepository.delete(session);
            }
        }
    }

    public Long countActiveSessions(Long userId) {
        return sessionRepository.countActiveSessionsByUserId(userId, LocalDateTime.now());
    }

    @Transactional
    public void cleanupExpiredSessions() {
        List<ChatSession> expiredSessions = sessionRepository.findByUserIdIsNullAndExpiredAtBefore(LocalDateTime.now());
        for (ChatSession session : expiredSessions) {
            chatMessageService.deleteBySessionId(session.getId());
            sessionRepository.delete(session);
        }
    }

    @Transactional
    public ChatSession switchSessionMode(Long sessionId, String sessionMode) {
        Optional<ChatSession> optional = sessionRepository.findById(sessionId);
        if (optional.isPresent()) {
            ChatSession session = optional.get();
            if (!"ai".equals(sessionMode) && !"human".equals(sessionMode)) {
                throw new IllegalArgumentException("Invalid session mode: " + sessionMode + ". Valid modes are: ai, human");
            }
            session.setSessionMode(sessionMode);
            return sessionRepository.save(session);
        }
        return null;
    }
    
    @Transactional
    public ChatSession updateSessionTransferRecord(Long sessionId, Long transferRecordId, String sessionMode) {
        Optional<ChatSession> optional = sessionRepository.findById(sessionId);
        if (optional.isPresent()) {
            ChatSession session = optional.get();
            if (transferRecordId != null) {
                session.setTransferRecordId(transferRecordId);
            }
            if (sessionMode != null) {
                session.setSessionMode(sessionMode);
            }
            return sessionRepository.save(session);
        }
        return null;
    }

    public Page<ChatSession> getSessionsWithFilters(Long userId, LocalDateTime startDate, LocalDateTime endDate, 
                                                      String keyword, int page, int size) {
        Sort sort = Sort.by(Sort.Direction.DESC, "lastMessageTime").and(Sort.by(Sort.Direction.DESC, "createdAt"));
        PageRequest pageRequest = PageRequest.of(page, size, sort);
        
        LocalDateTime effectiveStartDate = startDate != null ? startDate : LocalDateTime.of(1970, 1, 1, 0, 0, 0);
        LocalDateTime effectiveEndDate = endDate != null ? endDate : LocalDateTime.of(2099, 12, 31, 23, 59, 59);
        
        return sessionRepository.findByUserIdWithFilters(userId, effectiveStartDate, effectiveEndDate, keyword, pageRequest);
    }

    public Long countSessionsWithFilters(Long userId, LocalDateTime startDate, LocalDateTime endDate, String keyword) {
        LocalDateTime effectiveStartDate = startDate != null ? startDate : LocalDateTime.of(1970, 1, 1, 0, 0, 0);
        LocalDateTime effectiveEndDate = endDate != null ? endDate : LocalDateTime.of(2099, 12, 31, 23, 59, 59);
        return sessionRepository.countByUserIdWithFilters(userId, effectiveStartDate, effectiveEndDate, keyword);
    }
}
