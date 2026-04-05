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

    /**
     * 测试发送 WebSocket 消息到指定用户队列
     */
    @PostMapping("/websocket/send-to-user/{userId}")
    public ResponseEntity<Map<String, Object>> sendToUser(
            Authentication authentication,
            @PathVariable Long userId,
            @RequestBody Map<String, Object> message) {
        
        Map<String, Object> response = new HashMap<>();
        
        try {
            System.out.println("【WebSocket 测试】开始发送消息到用户 " + userId);
            
            if (messagingTemplate == null) {
                System.out.println("【WebSocket 测试】错误：messagingTemplate 为 null");
                response.put("success", false);
                response.put("error", "messagingTemplate not available");
                return ResponseEntity.badRequest().body(response);
            }
            
            // 默认消息内容
            Map<String, Object> defaultMessage = new HashMap<>();
            if (message != null && !message.isEmpty()) {
                defaultMessage.putAll(message);
            } else {
                defaultMessage.put("type", "test_message");
                defaultMessage.put("content", "这是一条测试消息");
                defaultMessage.put("timestamp", System.currentTimeMillis());
            }
            
            System.out.println("【WebSocket 测试】发送消息内容：" + defaultMessage);
            
            // 使用普通 topic 频道，绕过用户认证问题
            String destination = "/topic/user/" + userId + "/service";
            System.out.println("【WebSocket 测试】发送目标频道：" + destination);
            
            messagingTemplate.convertAndSend(destination, defaultMessage);
            
            System.out.println("【WebSocket 测试】✓ 消息已成功发送到用户 " + userId + " 的频道 " + destination);
            
            response.put("success", true);
            response.put("message", "消息已发送");
            response.put("userId", userId);
            response.put("payload", defaultMessage);
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            System.err.println("【WebSocket 测试】✗ 发送失败：" + e.getMessage());
            e.printStackTrace();
            
            response.put("success", false);
            response.put("error", e.getMessage());
            
            return ResponseEntity.internalServerError().body(response);
        }
    }

    /**
     * 测试发送抢单通知
     */
    @PostMapping("/websocket/send-agent-notification/{userId}")
    public ResponseEntity<Map<String, Object>> sendAgentNotification(
            Authentication authentication,
            @PathVariable Long userId,
            @RequestParam Long recordId,
            @RequestParam Long agentId) {
        
        Map<String, Object> response = new HashMap<>();
        
        try {
            System.out.println("【WebSocket 测试】开始发送抢单通知到用户 " + userId);
            System.out.println("【WebSocket 测试】recordId=" + recordId + ", agentId=" + agentId);
            
            if (messagingTemplate == null) {
                System.out.println("【WebSocket 测试】错误：messagingTemplate 为 null");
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
            
            System.out.println("【WebSocket 测试】发送通知：" + notification);
            
            messagingTemplate.convertAndSendToUser(
                userId.toString(),
                "/queue/service",
                notification
            );
            
            System.out.println("【WebSocket 测试】✓ 抢单通知已发送到用户 " + userId + " 的队列");
            
            response.put("success", true);
            response.put("message", "抢单通知已发送");
            response.put("userId", userId);
            response.put("notification", notification);
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            System.err.println("【WebSocket 测试】✗ 发送失败：" + e.getMessage());
            e.printStackTrace();
            
            response.put("success", false);
            response.put("error", e.getMessage());
            
            return ResponseEntity.internalServerError().body(response);
        }
    }
}
