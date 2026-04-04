package com.zhuofeng.ai_consult_backend.service;

import com.zhuofeng.ai_consult_backend.model.TransferRecord;
import com.zhuofeng.ai_consult_backend.repository.TransferRecordRepository;
import org.springframework.messaging.simp.SimpMessageSendingOperations;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class CustomerServiceService {

    private final TransferRecordRepository transferRecordRepository;
    private final SimpMessageSendingOperations messagingTemplate;

    public CustomerServiceService(TransferRecordRepository transferRecordRepository,
            SimpMessageSendingOperations messagingTemplate) {
        this.transferRecordRepository = transferRecordRepository;
        this.messagingTemplate = messagingTemplate;
    }

    /**
     * 检查用户是否有未结束的会话
     */
    public TransferRecord getActiveSession(Long userId) {
        List<TransferRecord> records = transferRecordRepository.findByUserId(userId);
        for (TransferRecord record : records) {
            if (record.getStatus() == 0 || record.getStatus() == 1) {
                return record;
            }
        }
        return null;
    }

    /**
     * 请求人工客服
     */
    public TransferRecord requestAgent(Long userId, String reason, String aiHistory) {
        // 检查是否有未结束的会话
        TransferRecord activeSession = getActiveSession(userId);
        if (activeSession != null) {
            return activeSession; // 返回现有会话
        }

        TransferRecord record = new TransferRecord();
        record.setUserId(userId);
        record.setReason(reason);
        record.setAiHistory(aiHistory);
        record.setStatus(0); // 待处理

        TransferRecord saved = transferRecordRepository.save(record);

        // 通知所有在线客服
        messagingTemplate.convertAndSend("/topic/agent/requests", (Object) Map.of(
                "type", "new_request",
                "recordId", saved.getId(),
                "userId", userId,
                "reason", reason,
                "hasAiHistory", aiHistory != null && !aiHistory.isEmpty()));

        return saved;
    }

    /**
     * 客服抢单
     */
    public TransferRecord grabRequest(Long recordId, Long agentId) {
        Optional<TransferRecord> optional = transferRecordRepository.findById(recordId);
        if (optional.isEmpty()) {
            throw new RuntimeException("转接记录不存在");
        }

        TransferRecord record = optional.get();
        if (record.getStatus() != 0) {
            throw new RuntimeException("该请求已被处理");
        }

        record.setToAgentId(agentId);
        record.setStatus(1); // 已处理
        TransferRecord saved = transferRecordRepository.save(record);

        // 通知用户和其他客服
        messagingTemplate.convertAndSend("/user/" + record.getUserId() + "/queue/service", (Object) Map.of(
                "type", "agent_assigned",
                "agentId", agentId,
                "recordId", recordId,
                "hasAiHistory", record.getAiHistory() != null && !record.getAiHistory().isEmpty()));

        messagingTemplate.convertAndSend("/topic/agent/requests", (Object) Map.of(
                "type", "request_grabbed",
                "recordId", recordId,
                "agentId", agentId));

        return saved;
    }

    /**
     * 获取待处理的请求列表
     */
    public List<TransferRecord> getPendingRequests() {
        return transferRecordRepository.findByStatus(0);
    }

    /**
     * 获取用户的转接记录
     */
    public List<TransferRecord> getUserRecords(Long userId) {
        return transferRecordRepository.findByUserId(userId);
    }

    /**
     * 结束会话
     */
    public TransferRecord completeRequest(Long recordId, Long agentId) {
        Optional<TransferRecord> optional = transferRecordRepository.findById(recordId);
        if (optional.isEmpty()) {
            throw new RuntimeException("转接记录不存在");
        }

        TransferRecord record = optional.get();
        if (!record.getToAgentId().equals(agentId)) {
            throw new RuntimeException("只有接单的客服可以结束会话");
        }

        record.setStatus(2); // 已结束
        TransferRecord saved = transferRecordRepository.save(record);

        // 通知用户会话已结束
        messagingTemplate.convertAndSend("/user/" + record.getUserId() + "/queue/service", (Object) Map.of(
                "type", "session_completed",
                "recordId", recordId));

        return saved;
    }
}
