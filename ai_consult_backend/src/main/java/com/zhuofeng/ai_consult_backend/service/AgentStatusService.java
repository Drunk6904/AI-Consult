package com.zhuofeng.ai_consult_backend.service;

import com.zhuofeng.ai_consult_backend.model.AgentStatus;
import com.zhuofeng.ai_consult_backend.repository.AgentStatusRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class AgentStatusService {
    
    @Autowired
    private AgentStatusRepository agentStatusRepository;
    
    @Transactional
    public AgentStatus updateStatus(Long agentId, String status) {
        Optional<AgentStatus> existingOpt = agentStatusRepository.findByAgentId(agentId);
        AgentStatus agentStatus;
        if (existingOpt.isPresent()) {
            agentStatus = existingOpt.get();
            agentStatus.setStatus(status);
            agentStatus.setLastActiveAt(LocalDateTime.now());
        } else {
            agentStatus = new AgentStatus();
            agentStatus.setAgentId(agentId);
            agentStatus.setStatus(status);
            agentStatus.setMaxConcurrent(5);
            agentStatus.setCurrentConcurrent(0);
            agentStatus.setLastActiveAt(LocalDateTime.now());
        }
        return agentStatusRepository.save(agentStatus);
    }
    
    public List<AgentStatus> getOnlineAgents() {
        return agentStatusRepository.findByStatus("ONLINE");
    }
    
    public Optional<AgentStatus> getLeastBusyAgent() {
        List<AgentStatus> onlineAgents = agentStatusRepository.findByStatusAndCurrentConcurrentLessThan("ONLINE", Integer.MAX_VALUE);
        if (onlineAgents.isEmpty()) {
            return Optional.empty();
        }
        return onlineAgents.stream()
                .min((a1, a2) -> a1.getCurrentConcurrent().compareTo(a2.getCurrentConcurrent()));
    }
    
    @Transactional
    public void incrementCurrentConcurrent(Long agentId) {
        Optional<AgentStatus> existingOpt = agentStatusRepository.findByAgentId(agentId);
        if (existingOpt.isPresent()) {
            AgentStatus agentStatus = existingOpt.get();
            agentStatus.setCurrentConcurrent(agentStatus.getCurrentConcurrent() + 1);
            agentStatus.setLastActiveAt(LocalDateTime.now());
            agentStatusRepository.save(agentStatus);
        }
    }
    
    @Transactional
    public void decrementCurrentConcurrent(Long agentId) {
        Optional<AgentStatus> existingOpt = agentStatusRepository.findByAgentId(agentId);
        if (existingOpt.isPresent()) {
            AgentStatus agentStatus = existingOpt.get();
            if (agentStatus.getCurrentConcurrent() > 0) {
                agentStatus.setCurrentConcurrent(agentStatus.getCurrentConcurrent() - 1);
            }
            agentStatus.setLastActiveAt(LocalDateTime.now());
            agentStatusRepository.save(agentStatus);
        }
    }
    
    public Optional<AgentStatus> getAgentStatus(Long agentId) {
        return agentStatusRepository.findByAgentId(agentId);
    }
}