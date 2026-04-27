package com.zhuofeng.ai_consult_backend.repository;

import com.zhuofeng.ai_consult_backend.model.MessageClassification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface MessageClassificationRepository extends JpaRepository<MessageClassification, Long> {
    
    Optional<MessageClassification> findByMessageId(Long messageId);
    
    boolean existsByMessageId(Long messageId);
    
    @Query("SELECT mc FROM MessageClassification mc WHERE mc.messageId IN :messageIds")
    List<MessageClassification> findByMessageIdIn(@Param("messageIds") List<Long> messageIds);
    
    @Query("SELECT mc.fullCategory, COUNT(mc) as cnt FROM MessageClassification mc " +
           "GROUP BY mc.fullCategory ORDER BY cnt DESC")
    List<Object[]> countByFullCategory();
    
    @Query(value = "SELECT c.full_category, COUNT(c.id) as cnt, " +
           "ARRAY_AGG(m.content ORDER BY c.id) as samples " +
           "FROM message_classifications c " +
           "JOIN chat_messages m ON c.message_id = m.id " +
           "GROUP BY c.full_category " +
           "ORDER BY cnt DESC " +
           "LIMIT :limit", nativeQuery = true)
    List<Object[]> getCategoryStatsWithSamples(@Param("limit") int limit);
    
    @Query("SELECT COUNT(mc) FROM MessageClassification mc")
    long countAll();
    
    void deleteAll();
}
