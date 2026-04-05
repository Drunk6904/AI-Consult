package com.zhuofeng.ai_consult_backend.repository;

import com.zhuofeng.ai_consult_backend.model.TransferRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TransferRecordRepository extends JpaRepository<TransferRecord, Long> {
    List<TransferRecord> findByUserId(Long userId);
    List<TransferRecord> findByToAgentId(Long toAgentId);
    List<TransferRecord> findByStatus(Integer status);
    List<TransferRecord> findByToAgentIdAndStatusOrderByUpdatedAtDesc(Long toAgentId, Integer status);
}
