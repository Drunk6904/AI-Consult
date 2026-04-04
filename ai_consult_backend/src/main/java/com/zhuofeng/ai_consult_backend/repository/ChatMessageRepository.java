package com.zhuofeng.ai_consult_backend.repository;

import com.zhuofeng.ai_consult_backend.model.ChatMessage;
import com.zhuofeng.ai_consult_backend.model.ChatSession;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface ChatMessageRepository extends JpaRepository<ChatMessage, Long> {

    List<ChatMessage> findBySessionOrderByCreatedAtAsc(ChatSession session);

    Optional<ChatMessage> findByMessageId(String messageId);

    Optional<ChatMessage> findByDifyMessageId(String difyMessageId);

    List<ChatMessage> findBySessionIdOrderByCreatedAtAsc(Long sessionId);

    Long countBySession(ChatSession session);

    @Modifying
    @Query("UPDATE ChatMessage m SET m.isRead = true WHERE m.session.userId = :userId AND m.isRead = false")
    void markAllAsReadByUserId(@Param("userId") Long userId);

    List<ChatMessage> findBySessionAndCreatedAtAfterOrderByCreatedAtAsc(ChatSession session, LocalDateTime after);

    @Modifying
    @Query("DELETE FROM ChatMessage m WHERE m.session.id = :sessionId")
    void deleteBySessionId(@Param("sessionId") Long sessionId);

    List<ChatMessage> findBySessionUserIdOrderByCreatedAtDesc(Long userId);
}
