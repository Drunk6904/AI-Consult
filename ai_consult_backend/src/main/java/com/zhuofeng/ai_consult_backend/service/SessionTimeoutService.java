package com.zhuofeng.ai_consult_backend.service;

import com.zhuofeng.ai_consult_backend.model.CustomerServiceMessage;
import com.zhuofeng.ai_consult_backend.model.TransferRecord;
import com.zhuofeng.ai_consult_backend.repository.TransferRecordRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class SessionTimeoutService {

    private static final Logger logger = LoggerFactory.getLogger(SessionTimeoutService.class);

    @Autowired
    private TransferRecordRepository transferRecordRepository;

    @Autowired
    private CustomerServiceMessageService messageService;

    @Autowired(required = false)
    private SimpMessagingTemplate messagingTemplate;

    @Scheduled(cron = "0 */5 * * * ?")
    @Transactional
    public void checkTimeoutSessions() {
        logger.info("开始检查超时会话...");

        LocalDateTime now = LocalDateTime.now();
        List<TransferRecord> activeSessions = transferRecordRepository.findAll().stream()
                .filter(r -> "active".equals(r.getSessionStatus()))
                .filter(r -> r.getLastMessageAt() != null)
                .filter(r -> {
                    int timeoutMinutes = r.getTimeoutMinutes() != null ? r.getTimeoutMinutes() : 30;
                    LocalDateTime timeoutThreshold = r.getLastMessageAt().plusMinutes(timeoutMinutes);
                    return now.isAfter(timeoutThreshold);
                })
                .toList();

        if (activeSessions.isEmpty()) {
            logger.info("没有超时会话");
            return;
        }

        logger.info("发现 {} 个超时会话", activeSessions.size());

        for (TransferRecord record : activeSessions) {
            closeSession(record);
        }
    }

    private void closeSession(TransferRecord record) {
        logger.info("关闭超时会话: recordId={}, userId={}, toAgentId={}",
                record.getId(), record.getUserId(), record.getToAgentId());

        record.setSessionStatus("ended");
        transferRecordRepository.save(record);

        String timeoutMessage = "会话已因超时自动关闭";

        messageService.saveMessage(
                record.getId(),
                null,
                record.getUserId(),
                timeoutMessage,
                "system",
                "system_notice"
        );

        if (record.getToAgentId() != null) {
            messageService.saveMessage(
                    record.getId(),
                    null,
                    record.getToAgentId(),
                    timeoutMessage,
                    "system",
                    "system_notice"
            );
        }

        if (messagingTemplate != null) {
            try {
                Map<String, Object> wsMessage = new HashMap<>();
                wsMessage.put("type", "session_timeout");
                wsMessage.put("recordId", record.getId());
                wsMessage.put("content", timeoutMessage);
                wsMessage.put("senderType", "system");
                wsMessage.put("messageType", "system_notice");
                wsMessage.put("createdAt", LocalDateTime.now().toString());

                messagingTemplate.convertAndSend("/topic/chat/" + record.getId() + "/messages", wsMessage);

                if (record.getUserId() != null) {
                    Map<String, Object> userNotification = new HashMap<>();
                    userNotification.put("type", "session_ended");
                    userNotification.put("reason", "timeout");
                    userNotification.put("recordId", record.getId());
                    messagingTemplate.convertAndSend("/topic/user/" + record.getUserId() + "/service", userNotification);
                }

                if (record.getToAgentId() != null) {
                    Map<String, Object> agentNotification = new HashMap<>();
                    agentNotification.put("type", "session_ended");
                    agentNotification.put("reason", "timeout");
                    agentNotification.put("recordId", record.getId());
                    messagingTemplate.convertAndSend("/topic/user/" + record.getToAgentId() + "/service", agentNotification);
                }
            } catch (Exception e) {
                logger.error("WebSocket推送失败: recordId={}", record.getId(), e);
            }
        }
    }

    @Transactional
    public void activateSession(Long recordId) {
        TransferRecord record = transferRecordRepository.findById(recordId)
                .orElseThrow(() -> new RuntimeException("会话记录不存在"));

        if ("waiting".equals(record.getSessionStatus())) {
            record.setSessionStatus("active");
            record.setLastMessageAt(LocalDateTime.now());
            transferRecordRepository.save(record);
            logger.info("会话已激活: recordId={}", recordId);
        }
    }
}
