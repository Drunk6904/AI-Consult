package com.zhuofeng.ai_consult_backend.repository;

import com.zhuofeng.ai_consult_backend.model.DocumentProcessTask;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.List;

@Repository
public interface DocumentProcessTaskRepository extends JpaRepository<DocumentProcessTask, Long> {
    
    Optional<DocumentProcessTask> findByTaskId(String taskId);
    
    List<DocumentProcessTask> findByStatus(String status);
    
    List<DocumentProcessTask> findByCreatedBy(Long createdBy);
    
    boolean existsByTaskId(String taskId);

    List<DocumentProcessTask> findTop5ByOrderByCreatedAtDesc();
}
