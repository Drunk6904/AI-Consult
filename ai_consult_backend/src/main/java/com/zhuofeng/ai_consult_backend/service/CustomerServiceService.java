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
     * 检查用户是否有未结束的会话 (客服已接单)
     */
    public TransferRecord getActiveSession(Long userId) {
        List<TransferRecord> records = transferRecordRepository.findByUserId(userId);
        for (TransferRecord record : records) {
            if (record.getStatus() == 1) {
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
        return transferRecordRepository.save(record);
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
     * 获取客服的历史会话（已结束的）
     */
    public List<TransferRecord> getHistoryRequests(Long agentId) {
        return transferRecordRepository.findByToAgentIdAndStatusOrderByUpdatedAtDesc(agentId, 2);
    }
    
    /**
     * 获取客服的进行中会话
     */
    public List<TransferRecord> getMyRequests(Long agentId) {
        return transferRecordRepository.findByToAgentIdAndStatusOrderByUpdatedAtDesc(agentId, 1);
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
        messagingTemplate.convertAndSend("/topic/user/" + record.getUserId() + "/service", (Object) Map.of(
                "type", "session_completed",
                "recordId", recordId));
        
        // 通知客服会话已结束
        messagingTemplate.convertAndSend("/topic/agent/" + agentId + "/service", (Object) Map.of(
                "type", "session_completed",
                "recordId", recordId));

        return saved;
    }
    
    /**
     * 用户主动离开会话
     */
    public TransferRecord userLeaveSession(Long recordId, Long userId) {
        Optional<TransferRecord> optional = transferRecordRepository.findById(recordId);
        if (optional.isEmpty()) {
            throw new RuntimeException("转接记录不存在");
        }

        TransferRecord record = optional.get();
        if (!record.getUserId().equals(userId)) {
            throw new RuntimeException("无权操作此会话");
        }

        record.setStatus(2); // 已结束
        TransferRecord saved = transferRecordRepository.save(record);

        // 通知客服用户已离开
        if (record.getToAgentId() != null) {
            messagingTemplate.convertAndSend("/topic/agent/" + record.getToAgentId() + "/service", (Object) Map.of(
                    "type", "user_left",
                    "recordId", recordId,
                    "userId", userId));
        }
        
        // 通知用户会话已结束
        messagingTemplate.convertAndSend("/topic/user/" + userId + "/service", (Object) Map.of(
                "type", "session_completed",
                "recordId", recordId));

        return saved;
    }
}
