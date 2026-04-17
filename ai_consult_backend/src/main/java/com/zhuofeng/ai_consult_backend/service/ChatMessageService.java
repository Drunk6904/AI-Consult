package com.zhuofeng.ai_consult_backend.service;

import com.zhuofeng.ai_consult_backend.model.ChatMessage;
import com.zhuofeng.ai_consult_backend.model.ChatSession;
import com.zhuofeng.ai_consult_backend.repository.ChatMessageRepository;
import com.zhuofeng.ai_consult_backend.repository.ChatSessionRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class ChatMessageService {

    @Autowired
    private ChatMessageRepository messageRepository;

    @Autowired
    private ChatSessionRepository sessionRepository;

    @Transactional
    public ChatMessage saveMessage(Long sessionId, String messageId, String role, String content,
                                   String sources, String difyMessageId) {
        Optional<ChatSession> sessionOpt = sessionRepository.findById(sessionId);
        if (sessionOpt.isEmpty()) {
            throw new RuntimeException("Session not found: " + sessionId);
        }

        ChatMessage message = new ChatMessage();
        message.setSession(sessionOpt.get());
        message.setMessageId(messageId);
        message.setRole(role);
        message.setContent(content);
        message.setSources(sources);
        message.setDifyMessageId(difyMessageId);

        ChatMessage saved = messageRepository.save(message);

        updateSessionStats(sessionId, content, role);

        return saved;
    }

    @Transactional
    public ChatMessage saveMessage(ChatSession session, String messageId, String role, String content,
                                  String sources, String difyMessageId) {
        ChatMessage message = new ChatMessage();
        message.setSession(session);
        message.setMessageId(messageId);
        message.setRole(role);
        message.setContent(content);
        message.setSources(sources);
        message.setDifyMessageId(difyMessageId);

        ChatMessage saved = messageRepository.save(message);

        updateSessionStats(session.getId(), content, role);

        return saved;
    }

    private void updateSessionStats(Long sessionId, String content, String role) {
        Optional<ChatSession> sessionOpt = sessionRepository.findById(sessionId);
        if (sessionOpt.isPresent()) {
            ChatSession session = sessionOpt.get();
            session.setLastMessagePreview(content.length() > 100 ? content.substring(0, 100) : content);
            session.setLastMessageTime(LocalDateTime.now());

            Long count = messageRepository.countBySession(session);
            session.setMessageCount(count.intValue());

            sessionRepository.save(session);
        }
    }

    public Optional<ChatMessage> getMessageById(Long id) {
        return messageRepository.findById(id);
    }

    public Optional<ChatMessage> getMessageByMessageId(String messageId) {
        return messageRepository.findByMessageId(messageId);
    }

    public Optional<ChatMessage> getMessageByDifyMessageId(String difyMessageId) {
        return messageRepository.findByDifyMessageId(difyMessageId);
    }

    public List<ChatMessage> getMessagesBySessionId(Long sessionId) {
        return messageRepository.findBySessionIdOrderByCreatedAtAsc(sessionId);
    }

    public List<ChatMessage> getMessagesBySession(ChatSession session) {
        return messageRepository.findBySessionOrderByCreatedAtAsc(session);
    }

    @Transactional
    public void markAsRead(Long messageId) {
        Optional<ChatMessage> messageOpt = messageRepository.findById(messageId);
        if (messageOpt.isPresent()) {
            ChatMessage message = messageOpt.get();
            message.setIsRead(true);
            messageRepository.save(message);
        }
    }

    @Transactional
    public void markAllAsReadByUserId(Long userId) {
        messageRepository.markAllAsReadByUserId(userId);
    }

    @Transactional
    public void deleteMessage(Long id) {
        Optional<ChatMessage> messageOpt = messageRepository.findById(id);
        if (messageOpt.isPresent()) {
            ChatMessage message = messageOpt.get();
            Long sessionId = message.getSession().getId();
            messageRepository.delete(message);

            Optional<ChatSession> sessionOpt = sessionRepository.findById(sessionId);
            if (sessionOpt.isPresent()) {
                ChatSession session = sessionOpt.get();
                Long count = messageRepository.countBySession(session);
                session.setMessageCount(count.intValue());
                sessionRepository.save(session);
            }
        }
    }

    @Transactional
    public void deleteBySessionId(Long sessionId) {
        messageRepository.deleteBySessionId(sessionId);
    }

    @Transactional
    public ChatMessage updateMessage(ChatMessage message) {
        return messageRepository.save(message);
    }

    @Transactional
    public ChatMessage saveUserMessage(ChatSession session, String content) {
        ChatMessage message = new ChatMessage();
        message.setSession(session);
        message.setRole("user");
        message.setContent(content);
        message.setMessageType("normal");
        message.setChannel("web");

        ChatMessage saved = messageRepository.save(message);

        updateSessionStats(session.getId(), content, "user");

        return saved;
    }

    @Transactional
    public ChatMessage saveAssistantMessage(ChatSession session, String content, String sources, Double confidence) {
        ChatMessage message = new ChatMessage();
        message.setSession(session);
        message.setRole("assistant");
        message.setContent(content);
        message.setSources(sources);
        message.setConfidence(confidence);
        message.setMessageType("normal");
        message.setChannel("web");

        ChatMessage saved = messageRepository.save(message);

        updateSessionStats(session.getId(), content, "assistant");

        return saved;
    }
}
