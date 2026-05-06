package com.zhuofeng.ai_consult_backend.repository;

import com.zhuofeng.ai_consult_backend.model.ChatSession;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface ChatSessionRepository extends JpaRepository<ChatSession, Long> {

       Optional<ChatSession> findBySessionKey(String sessionKey);

       Optional<ChatSession> findByUserIdAndDifyConversationId(Long userId, String difyConversationId);

       List<ChatSession> findByUserIdOrderByLastMessageTimeDesc(Long userId);

       Page<ChatSession> findByUserIdOrderByLastMessageTimeDesc(Long userId, Pageable pageable);

       List<ChatSession> findByUserIdAndStatusOrderByLastMessageTimeDesc(Long userId, Integer status);

       @Query("SELECT s FROM ChatSession s WHERE s.userId = :userId AND s.expiredAt > :now ORDER BY s.lastMessageTime DESC")
       List<ChatSession> findActiveSessionsByUserId(@Param("userId") Long userId, @Param("now") LocalDateTime now);

       @Query("SELECT COUNT(s) FROM ChatSession s WHERE s.userId = :userId AND s.expiredAt > :now")
       Long countActiveSessionsByUserId(@Param("userId") Long userId, @Param("now") LocalDateTime now);

       @Modifying
       @Query("DELETE FROM ChatSession s WHERE s.userId = :userId AND s.status = :status AND s.updatedAt < :before")
       void deleteOldSessionsByUserId(@Param("userId") Long userId, @Param("status") Integer status,
                     @Param("before") LocalDateTime before);

       List<ChatSession> findByUserIdIsNullAndExpiredAtBefore(LocalDateTime now);

       @Query("SELECT COUNT(DISTINCT s.userId) FROM ChatSession s WHERE s.userId IS NOT NULL")
       Long countDistinctUserId();

       @Query("SELECT s FROM ChatSession s WHERE s.userId = :userId " +
                     "AND s.createdAt >= :startDate " +
                     "AND s.createdAt <= :endDate " +
                     "AND (:keyword IS NULL OR :keyword = '' OR LOWER(s.title) LIKE LOWER(CONCAT('%', :keyword, '%')) OR LOWER(s.lastMessagePreview) LIKE LOWER(CONCAT('%', :keyword, '%')))")
       Page<ChatSession> findByUserIdWithFilters(
                     @Param("userId") Long userId,
                     @Param("startDate") LocalDateTime startDate,
                     @Param("endDate") LocalDateTime endDate,
                     @Param("keyword") String keyword,
                     Pageable pageable);

       @Query("SELECT COUNT(s) FROM ChatSession s WHERE s.userId = :userId " +
                     "AND s.createdAt >= :startDate " +
                     "AND s.createdAt <= :endDate " +
                     "AND (:keyword IS NULL OR :keyword = '' OR LOWER(s.title) LIKE LOWER(CONCAT('%', :keyword, '%')) OR LOWER(s.lastMessagePreview) LIKE LOWER(CONCAT('%', :keyword, '%')))")
       Long countByUserIdWithFilters(
                     @Param("userId") Long userId,
                     @Param("startDate") LocalDateTime startDate,
                     @Param("endDate") LocalDateTime endDate,
                     @Param("keyword") String keyword);

       long countByUserId(Long userId);
}
