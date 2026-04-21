package com.zhuofeng.ai_consult_backend.repository;

import com.zhuofeng.ai_consult_backend.model.AgentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AgentStatusRepository extends JpaRepository<AgentStatus, Long> {
    Optional<AgentStatus> findByAgentId(Long agentId);
    List<AgentStatus> findByStatus(String status);
    List<AgentStatus> findByStatusAndCurrentConcurrentLessThan(String status, Integer maxConcurrent);
}
