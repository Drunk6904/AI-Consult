package com.zhuofeng.ai_consult_backend.controller;

import com.zhuofeng.ai_consult_backend.model.ChatMessage;
import com.zhuofeng.ai_consult_backend.model.ChatSession;
import com.zhuofeng.ai_consult_backend.service.ChatMessageService;
import com.zhuofeng.ai_consult_backend.service.ChatSessionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/chat/messages")
public class ChatMessageController {

    @Autowired
    private ChatMessageService messageService;

    @Autowired
    private ChatSessionService sessionService;

    @PostMapping
    public ResponseEntity<Map<String, Object>> saveMessage(@RequestBody Map<String, Object> request) {
        Map<String, Object> response = new HashMap<>();
        try {
            Long sessionId = Long.valueOf(request.get("sessionId").toString());
            String messageId = (String) request.get("messageId");
            String role = (String) request.get("role");
            String content = (String) request.get("content");
            String sources = request.containsKey("sources") ? request.get("sources").toString() : null;
            String difyMessageId = (String) request.get("difyMessageId");
            String messageType = (String) request.get("messageType");

            ChatMessage message = messageService.saveMessage(sessionId, messageId, role, content, sources, difyMessageId);
            
            if (messageType != null) {
                message.setMessageType(messageType);
                message = messageService.updateMessage(message);
            }

            response.put("success", true);
            response.put("data", message);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.status(500).body(response);
        }
    }

    @GetMapping("/{id}")
    public ResponseEntity<Map<String, Object>> getMessage(@PathVariable Long id) {
        Map<String, Object> response = new HashMap<>();
        try {
            return messageService.getMessageById(id)
                    .map(message -> {
                        response.put("success", true);
                        response.put("data", message);
                        return ResponseEntity.ok(response);
                    })
                    .orElseGet(() -> {
                        response.put("success", false);
                        response.put("message", "Message not found");
                        return ResponseEntity.notFound().build();
                    });
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.status(500).body(response);
        }
    }

    @GetMapping("/session/{sessionId}")
    public ResponseEntity<Map<String, Object>> getMessagesBySession(@PathVariable Long sessionId) {
        Map<String, Object> response = new HashMap<>();
        try {
            List<ChatMessage> messages = messageService.getMessagesBySessionId(sessionId);
            response.put("success", true);
            response.put("data", messages);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.status(500).body(response);
        }
    }

    @GetMapping("/session/key/{sessionKey}")
    public ResponseEntity<Map<String, Object>> getMessagesBySessionKey(@PathVariable String sessionKey) {
        Map<String, Object> response = new HashMap<>();
        try {
            return sessionService.getSessionByKey(sessionKey)
                    .map(session -> {
                        List<ChatMessage> messages = messageService.getMessagesBySession(session);
                        response.put("success", true);
                        response.put("data", messages);
                        return ResponseEntity.ok(response);
                    })
                    .orElseGet(() -> {
                        response.put("success", false);
                        response.put("message", "Session not found");
                        return ResponseEntity.notFound().build();
                    });
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.status(500).body(response);
        }
    }

    @PutMapping("/{id}/read")
    public ResponseEntity<Map<String, Object>> markAsRead(@PathVariable Long id) {
        Map<String, Object> response = new HashMap<>();
        try {
            messageService.markAsRead(id);
            response.put("success", true);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.status(500).body(response);
        }
    }

    @PutMapping("/session/{sessionId}/read-all")
    public ResponseEntity<Map<String, Object>> markAllAsRead(@PathVariable Long sessionId) {
        Map<String, Object> response = new HashMap<>();
        try {
            ChatSession session = sessionService.getSessionById(sessionId).orElse(null);
            if (session != null && session.getUserId() != null) {
                messageService.markAllAsReadByUserId(session.getUserId());
                response.put("success", true);
                return ResponseEntity.ok(response);
            } else {
                response.put("success", false);
                response.put("message", "Session not found or user not logged in");
                return ResponseEntity.badRequest().body(response);
            }
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.status(500).body(response);
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, Object>> deleteMessage(@PathVariable Long id) {
        Map<String, Object> response = new HashMap<>();
        try {
            messageService.deleteMessage(id);
            response.put("success", true);
            response.put("message", "Message deleted");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.status(500).body(response);
        }
    }

    @DeleteMapping("/session/{sessionId}")
    public ResponseEntity<Map<String, Object>> deleteMessagesBySession(@PathVariable Long sessionId) {
        Map<String, Object> response = new HashMap<>();
        try {
            messageService.deleteBySessionId(sessionId);
            response.put("success", true);
            response.put("message", "Messages deleted");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.status(500).body(response);
        }
    }
}
