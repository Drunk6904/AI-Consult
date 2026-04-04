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

    /**
     * 处理客服消息发送
     */
    @MessageMapping("/chat/send/{recordId}")
    public void sendMessage(@DestinationVariable Long recordId,
                           @Payload Map<String, Object> messagePayload,
                           Principal principal) {
        try {
            System.out.println("========== WebSocket 收到消息 ==========");
            System.out.println("recordId: " + recordId);
            System.out.println("messagePayload: " + messagePayload);
            System.out.println("principal: " + (principal != null ? principal.getName() : "null"));

            String content = (String) messagePayload.get("content");
            String senderType = (String) messagePayload.get("senderType");
            Long senderId;
            Object senderIdObj = messagePayload.get("senderId");
            if (senderIdObj != null) {
                senderId = Long.valueOf(senderIdObj.toString());
            } else if (principal != null) {
                senderId = Long.valueOf(principal.getName());
            } else {
                System.out.println("无法获取senderId");
                return;
            }

            System.out.println("senderId: " + senderId + ", senderType: " + senderType);

            Optional<TransferRecord> recordOpt = messageService.getTransferRecord(recordId);
            if (recordOpt.isEmpty()) {
                System.out.println("TransferRecord不存在: " + recordId);
                return;
            }

            TransferRecord record = recordOpt.get();
            Long receiverId;
            String receiverChannel;

            if ("user".equals(senderType)) {
                receiverId = record.getToAgentId();
                receiverChannel = "/topic/agent/" + receiverId + "/messages";
            } else {
                receiverId = record.getUserId();
                receiverChannel = "/user/" + receiverId + "/queue/messages";
            }

            System.out.println("receiverId: " + receiverId + ", receiverChannel: " + receiverChannel);

            if (receiverId == null) {
                System.out.println("receiverId为null，无法发送");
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

            System.out.println("发送消息到频道: " + receiverChannel);
            messagingTemplate.convertAndSend(receiverChannel, (Object) response);
            messagingTemplate.convertAndSend("/topic/chat/" + recordId + "/messages", (Object) response);
            System.out.println("消息发送完成");

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /**
     * 用户订阅自己的消息队列
     */
    @SubscribeMapping("/user/queue/messages")
    public void subscribeUserMessages(Principal principal) {
        System.out.println("用户订阅消息队列: " + principal.getName());
    }

    /**
     * 客服订阅消息频道
     */
    @SubscribeMapping("/topic/agent/{agentId}/messages")
    public void subscribeAgentMessages(@DestinationVariable Long agentId) {
        System.out.println("客服订阅消息频道: " + agentId);
    }

    /**
     * 订阅会话消息频道
     */
    @SubscribeMapping("/topic/chat/{recordId}/messages")
    public void subscribeChatMessages(@DestinationVariable Long recordId) {
        System.out.println("订阅会话消息频道: " + recordId);
    }
}
