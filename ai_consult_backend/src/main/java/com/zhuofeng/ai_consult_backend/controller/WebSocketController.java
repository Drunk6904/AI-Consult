package com.zhuofeng.ai_consult_backend.controller;

import com.zhuofeng.ai_consult_backend.model.CustomerServiceMessage;
import com.zhuofeng.ai_consult_backend.model.TransferRecord;
import com.zhuofeng.ai_consult_backend.service.CustomerServiceMessageService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.simp.SimpMessageSendingOperations;
import org.springframework.messaging.simp.annotation.SubscribeMapping;
import org.springframework.stereotype.Controller;

import java.security.Principal;
import java.util.Map;
import java.util.Optional;

@Controller
public class WebSocketController {

    @Autowired
    private SimpMessageSendingOperations messagingTemplate;

    @Autowired
    private CustomerServiceMessageService messageService;

    @MessageMapping("/chat/send/{recordId}")
    public void sendMessage(@DestinationVariable Long recordId,
                           @Payload Map<String, Object> messagePayload,
                           Principal principal) {
        try {
            String content = (String) messagePayload.get("content");
            String senderType = (String) messagePayload.get("senderType");
            Long senderId;
            Object senderIdObj = messagePayload.get("senderId");
            if (senderIdObj != null) {
                senderId = Long.valueOf(senderIdObj.toString());
            } else if (principal != null) {
                senderId = Long.valueOf(principal.getName());
            } else {
                return;
            }

            Optional<TransferRecord> recordOpt = messageService.getTransferRecord(recordId);
            if (recordOpt.isEmpty()) {
                return;
            }

            TransferRecord record = recordOpt.get();
            Long receiverId;

            if ("user".equals(senderType)) {
                receiverId = record.getToAgentId();
            } else {
                receiverId = record.getUserId();
            }

            if (receiverId == null) {
                return;
            }

            CustomerServiceMessage savedMessage = messageService.saveMessage(
                    recordId, senderId, receiverId, content, senderType, "text");

            Map<String, Object> response = new java.util.HashMap<>();
            response.put("id", savedMessage.getId());
            response.put("recordId", recordId);
            response.put("senderId", senderId);
            response.put("content", content);
            response.put("senderType", senderType);
            response.put("messageType", "text");
            response.put("createdAt", savedMessage.getCreatedAt().toString());

            messagingTemplate.convertAndSend("/topic/chat/" + recordId + "/messages", (Object) response);
        } catch (Exception e) {
            // Handle error
        }
    }

    @SubscribeMapping("/user/queue/messages")
    public void subscribeUserMessages(Principal principal) {
    }

    @SubscribeMapping("/topic/agent/{agentId}/messages")
    public void subscribeAgentMessages(@DestinationVariable Long agentId) {
    }

    @SubscribeMapping("/topic/chat/{recordId}/messages")
    public void subscribeChatMessages(@DestinationVariable Long recordId) {
    }
}