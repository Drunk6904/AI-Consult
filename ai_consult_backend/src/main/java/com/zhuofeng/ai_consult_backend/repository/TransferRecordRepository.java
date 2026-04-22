package com.zhuofeng.ai_consult_backend.repository;

import com.zhuofeng.ai_consult_backend.model.TransferRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface TransferRecordRepository extends JpaRepository<TransferRecord, Long> {
    List<TransferRecord> findByUserId(Long userId);

    List<TransferRecord> findByToAgentId(Long toAgentId);

    List<TransferRecord> findByStatus(Integer status);

    List<TransferRecord> findByToAgentIdAndStatusOrderByUpdatedAtDesc(Long toAgentId, Integer status);

    Optional<TransferRecord> findFirstByUserIdAndStatusOrderByUpdatedAtDesc(Long userId, Integer status);

    @Query("SELECT t FROM TransferRecord t WHERE t.sessionStatus = :sessionStatus AND t.lastMessageAt < :threshold")
    List<TransferRecord> findBySessionStatusAndLastMessageAtBefore(
            @Param("sessionStatus") String sessionStatus,
            @Param("threshold") LocalDateTime threshold);

    long countByUserId(Long userId);
}
