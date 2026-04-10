package com.zhuofeng.ai_consult_backend.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.messaging.simp.SimpMessageSendingOperations;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/test")
public class WebSocketTestController {

    @Autowired(required = false)
    private SimpMessageSendingOperations messagingTemplate;

    @PostMapping("/websocket/send-to-user/{userId}")
    public ResponseEntity<Map<String, Object>> sendToUser(
            Authentication authentication,
            @PathVariable Long userId,
            @RequestBody Map<String, Object> message) {

        Map<String, Object> response = new HashMap<>();

        try {
            if (messagingTemplate == null) {
                response.put("success", false);
                response.put("error", "messagingTemplate not available");
                return ResponseEntity.badRequest().body(response);
            }

            Map<String, Object> defaultMessage = new HashMap<>();
            if (message != null && !message.isEmpty()) {
                defaultMessage.putAll(message);
            } else {
                defaultMessage.put("type", "test_message");
                defaultMessage.put("content", "这是一条测试消息");
                defaultMessage.put("timestamp", System.currentTimeMillis());
            }

            String destination = "/topic/user/" + userId + "/service";
            messagingTemplate.convertAndSend(destination, defaultMessage);

            response.put("success", true);
            response.put("message", "消息已发送");
            response.put("userId", userId);
            response.put("payload", defaultMessage);

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("error", e.getMessage());
            return ResponseEntity.internalServerError().body(response);
        }
    }

    @PostMapping("/websocket/send-agent-notification/{userId}")
    public ResponseEntity<Map<String, Object>> sendAgentNotification(
            Authentication authentication,
            @PathVariable Long userId,
            @RequestParam Long recordId,
            @RequestParam Long agentId) {

        Map<String, Object> response = new HashMap<>();

        try {
            if (messagingTemplate == null) {
                response.put("success", false);
                response.put("error", "messagingTemplate not available");
                return ResponseEntity.badRequest().body(response);
            }

            Map<String, Object> notification = new HashMap<>();
            notification.put("type", "agent_assigned");
            notification.put("recordId", recordId);
            notification.put("agentId", agentId);
            notification.put("hasAiHistory", false);
            notification.put("test", true);
            notification.put("timestamp", System.currentTimeMillis());

            messagingTemplate.convertAndSendToUser(
                userId.toString(),
                "/queue/service",
                notification
            );

            response.put("success", true);
            response.put("message", "抢单通知已发送");
            response.put("userId", userId);
            response.put("notification", notification);

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("error", e.getMessage());
            return ResponseEntity.internalServerError().body(response);
        }
    }
}