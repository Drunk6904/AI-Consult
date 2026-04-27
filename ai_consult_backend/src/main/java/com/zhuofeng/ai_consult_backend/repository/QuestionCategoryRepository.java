package com.zhuofeng.ai_consult_backend.repository;

import com.zhuofeng.ai_consult_backend.model.QuestionCategory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface QuestionCategoryRepository extends JpaRepository<QuestionCategory, Long> {
    
    Optional<QuestionCategory> findByMessageId(Long messageId);
    
    boolean existsByMessageId(Long messageId);
    
    @Query("SELECT qc FROM QuestionCategory qc WHERE qc.messageId IN :messageIds")
    List<QuestionCategory> findByMessageIdIn(@Param("messageIds") List<Long> messageIds);
    
    @Query("SELECT qc.fullCategory, COUNT(qc) as cnt FROM QuestionCategory qc " +
           "GROUP BY qc.fullCategory ORDER BY cnt DESC")
    List<Object[]> countByFullCategory();
    
    @Query(value = "SELECT c.full_category, COUNT(c.id) as cnt, " +
           "ARRAY_AGG(m.content ORDER BY c.id) as samples " +
           "FROM question_categories c " +
           "JOIN chat_messages m ON c.message_id = m.id " +
           "GROUP BY c.full_category " +
           "ORDER BY cnt DESC " +
           "LIMIT :limit", nativeQuery = true)
    List<Object[]> getCategoryStatsWithSamples(@Param("limit") int limit);
    
    @Query("SELECT COUNT(qc) FROM QuestionCategory qc")
    long countAll();
    
    void deleteAll();
}
