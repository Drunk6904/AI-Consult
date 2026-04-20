package com.zhuofeng.ai_consult_backend.repository;

import com.zhuofeng.ai_consult_backend.model.ServiceRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface ServiceRecordRepository extends JpaRepository<ServiceRecord, Long> {
    List<ServiceRecord> findByUserIdOrderByCreatedAtDesc(Long userId);
    List<ServiceRecord> findByServiceType(String serviceType);
    List<ServiceRecord> findByUserIdAndServiceType(Long userId, String serviceType);
    long countByUserId(Long userId);
}
