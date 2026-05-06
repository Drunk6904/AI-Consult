package com.zhuofeng.ai_consult_backend.repository;

import com.zhuofeng.ai_consult_backend.model.ChatMessage;
import com.zhuofeng.ai_consult_backend.model.ChatSession;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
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

    Long countByRole(String role);

    @Query("SELECT AVG(m.confidence) FROM ChatMessage m WHERE m.confidence IS NOT NULL")
    Double getAverageConfidence();

    @Query("SELECT AVG(m.confidence) FROM ChatMessage m WHERE m.role = :role AND m.confidence IS NOT NULL")
    Double avgConfidenceByRole(@Param("role") String role);

    @Query(value = "SELECT m.content as query, COUNT(*) as count FROM chat_messages m WHERE m.role = 'user' GROUP BY m.content ORDER BY count DESC LIMIT :limit", nativeQuery = true)
    List<Object[]> findTopQuestions(@Param("limit") int limit);

    @Query(value = "SELECT content, COUNT(*) as count FROM chat_messages WHERE role = 'user' GROUP BY content ORDER BY count DESC", nativeQuery = true)
    List<Map<String, Object>> findTopQuestions(Pageable pageable);

    @Query(value = "SELECT m.content as query, AVG(m.confidence) as avg_confidence, COUNT(*) as count FROM chat_messages m WHERE m.role = 'assistant' AND m.confidence IS NOT NULL AND m.confidence < :threshold GROUP BY m.content ORDER BY avg_confidence ASC", nativeQuery = true)
    List<Object[]> findLowConfidenceQuestions(@Param("threshold") double threshold);

    @Query("SELECT m FROM ChatMessage m WHERE m.role = 'user' AND m.confidence IS NOT NULL AND m.confidence < :threshold ORDER BY m.confidence ASC")
    List<ChatMessage> findLowConfidenceQuestions(@Param("threshold") Double threshold, Pageable pageable);

    @Query(value = "SELECT EXTRACT(HOUR FROM m.created_at) as hour, COUNT(*) as count FROM chat_messages m GROUP BY EXTRACT(HOUR FROM m.created_at) ORDER BY hour", nativeQuery = true)
    List<Object[]> findHourlyDistribution();

    @Query(value = "SELECT EXTRACT(HOUR FROM created_at) as hour, COUNT(*) as count FROM chat_messages GROUP BY EXTRACT(HOUR FROM created_at) ORDER BY hour", nativeQuery = true)
    List<Map<String, Object>> countByHour();

    @Query("SELECT m FROM ChatMessage m WHERE m.session.userId = :userId ORDER BY m.createdAt DESC")
    List<ChatMessage> findRecentMessagesByUserId(@Param("userId") Long userId, Pageable pageable);
}
