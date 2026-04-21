package com.zhuofeng.ai_consult_backend.repository;

import com.zhuofeng.ai_consult_backend.model.CustomerServiceMessage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CustomerServiceMessageRepository extends JpaRepository<CustomerServiceMessage, Long> {
    
    List<CustomerServiceMessage> findByRecordIdOrderByCreatedAtAsc(Long recordId);
    
    List<CustomerServiceMessage> findByReceiverIdAndIsReadFalse(Long receiverId);
    
    Long countByRecordIdAndReceiverIdAndIsReadFalse(Long recordId, Long receiverId);
    
    List<CustomerServiceMessage> findByRecordIdInOrderByCreatedAtAsc(List<Long> recordIds);
}
