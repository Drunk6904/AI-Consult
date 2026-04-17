package com.zhuofeng.ai_consult_backend.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "chat_messages")
public class ChatMessage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "session_id", nullable = false)
    @com.fasterxml.jackson.annotation.JsonIgnore
    private ChatSession session;

    @Column(name = "message_id", length = 64)
    private String messageId;

    @Column(name = "role", length = 20)
    private String role;

    @Column(name = "message_type", length = 20)
    private String messageType;

    @Column(name = "content", columnDefinition = "TEXT")
    private String content;

    @Column(name = "sources", columnDefinition = "TEXT")
    private String sources;

    @Column(name = "dify_message_id", length = 64)
    private String difyMessageId;

    @Column(name = "is_read")
    private Boolean isRead;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "confidence")
    private Double confidence;

    @Column(name = "channel", length = 20)
    private String channel;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        if (isRead == null) {
            isRead = false;
        }
        if (messageType == null) {
            messageType = "normal";
        }
        if (channel == null) {
            channel = "web";
        }
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public ChatSession getSession() {
        return session;
    }

    public void setSession(ChatSession session) {
        this.session = session;
    }

    public String getMessageId() {
        return messageId;
    }

    public void setMessageId(String messageId) {
        this.messageId = messageId;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        if (!isValidRole(role)) {
            throw new IllegalArgumentException("Invalid role: " + role + ". Valid roles are: user, assistant, agent, system");
        }
        this.role = role;
    }

    public String getMessageType() {
        return messageType;
    }

    public void setMessageType(String messageType) {
        if (!isValidMessageType(messageType)) {
            throw new IllegalArgumentException("Invalid message_type: " + messageType + ". Valid types are: normal, system_notice, ai_history");
        }
        this.messageType = messageType;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public String getSources() {
        return sources;
    }

    public void setSources(String sources) {
        this.sources = sources;
    }

    public String getDifyMessageId() {
        return difyMessageId;
    }

    public void setDifyMessageId(String difyMessageId) {
        this.difyMessageId = difyMessageId;
    }

    public Boolean getIsRead() {
        return isRead;
    }

    public void setIsRead(Boolean isRead) {
        this.isRead = isRead;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public Double getConfidence() {
        return confidence;
    }

    public void setConfidence(Double confidence) {
        this.confidence = confidence;
    }

    public String getChannel() {
        return channel;
    }

    public void setChannel(String channel) {
        this.channel = channel;
    }

    private boolean isValidRole(String role) {
        return "user".equals(role) || "assistant".equals(role) || "agent".equals(role) || "system".equals(role);
    }

    private boolean isValidMessageType(String messageType) {
        return "normal".equals(messageType) || "system_notice".equals(messageType) || "ai_history".equals(messageType);
    }
}
