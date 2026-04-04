package com.zhuofeng.ai_consult_backend.controller;

import com.zhuofeng.ai_consult_backend.model.ChatSession;
import com.zhuofeng.ai_consult_backend.service.ChatSessionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/chat/sessions")
public class ChatSessionController {

    @Autowired
    private ChatSessionService sessionService;

    @PostMapping
    public ResponseEntity<Map<String, Object>> createSession(@RequestBody Map<String, Object> request) {
        Map<String, Object> response = new HashMap<>();
        try {
            Long userId = getCurrentUserId();
            String sessionKey = (String) request.get("sessionKey");
            String title = (String) request.get("title");
            String difyConversationId = (String) request.get("difyConversationId");

            if (sessionKey == null || sessionKey.isEmpty()) {
                response.put("success", false);
                response.put("message", "sessionKey is required");
                return ResponseEntity.badRequest().body(response);
            }

            ChatSession session = sessionService.createSession(userId, sessionKey, title, difyConversationId);

            response.put("success", true);
            response.put("data", session);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.status(500).body(response);
        }
    }

    @GetMapping("/{id}")
    public ResponseEntity<Map<String, Object>> getSession(@PathVariable Long id) {
        Map<String, Object> response = new HashMap<>();
        try {
            return sessionService.getSessionById(id)
                    .map(session -> {
                        response.put("success", true);
                        response.put("data", session);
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

    @GetMapping("/key/{sessionKey}")
    public ResponseEntity<Map<String, Object>> getSessionByKey(@PathVariable String sessionKey) {
        Map<String, Object> response = new HashMap<>();
        try {
            return sessionService.getSessionByKey(sessionKey)
                    .map(session -> {
                        response.put("success", true);
                        response.put("data", session);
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

    @GetMapping
    public ResponseEntity<Map<String, Object>> getSessions(
            @RequestParam(required = false) Long userId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "30") int size) {
        Map<String, Object> response = new HashMap<>();
        try {
            List<ChatSession> sessions;
            if (userId != null) {
                if (page >= 0 && size > 0) {
                    Page<ChatSession> sessionPage = sessionService.getSessionsByUserId(userId, page, size);
                    response.put("success", true);
                    response.put("data", sessionPage.getContent());
                    response.put("total", sessionPage.getTotalElements());
                    response.put("page", sessionPage.getNumber());
                    response.put("size", sessionPage.getSize());
                } else {
                    sessions = sessionService.getSessionsByUserId(userId);
                    response.put("success", true);
                    response.put("data", sessions);
                }
            } else {
                Long currentUserId = getCurrentUserId();
                if (currentUserId != null) {
                    sessions = sessionService.getSessionsByUserId(currentUserId);
                    response.put("success", true);
                    response.put("data", sessions);
                } else {
                    response.put("success", false);
                    response.put("message", "userId is required for anonymous users");
                    return ResponseEntity.badRequest().body(response);
                }
            }
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.status(500).body(response);
        }
    }

    @GetMapping("/active")
    public ResponseEntity<Map<String, Object>> getActiveSessions(@RequestParam(required = false) Long userId) {
        Map<String, Object> response = new HashMap<>();
        try {
            List<ChatSession> sessions;
            if (userId != null) {
                sessions = sessionService.getActiveSessionsByUserId(userId);
            } else {
                Long currentUserId = getCurrentUserId();
                if (currentUserId != null) {
                    sessions = sessionService.getActiveSessionsByUserId(currentUserId);
                } else {
                    response.put("success", false);
                    response.put("message", "userId is required for anonymous users");
                    return ResponseEntity.badRequest().body(response);
                }
            }
            response.put("success", true);
            response.put("data", sessions);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.status(500).body(response);
        }
    }

    @PutMapping("/{id}")
    public ResponseEntity<Map<String, Object>> updateSession(
            @PathVariable Long id,
            @RequestBody Map<String, Object> request) {
        Map<String, Object> response = new HashMap<>();
        try {
            String title = (String) request.get("title");
            String difyConversationId = (String) request.get("difyConversationId");

            ChatSession session = sessionService.updateSession(id, title, difyConversationId, null, null, null);
            if (session != null) {
                response.put("success", true);
                response.put("data", session);
                return ResponseEntity.ok(response);
            } else {
                response.put("success", false);
                response.put("message", "Session not found");
                return ResponseEntity.notFound().build();
            }
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.status(500).body(response);
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, Object>> deleteSession(@PathVariable Long id) {
        Map<String, Object> response = new HashMap<>();
        try {
            sessionService.deleteSession(id);
            response.put("success", true);
            response.put("message", "Session deleted");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.status(500).body(response);
        }
    }

    @DeleteMapping("/key/{sessionKey}")
    public ResponseEntity<Map<String, Object>> deleteSessionByKey(@PathVariable String sessionKey) {
        Map<String, Object> response = new HashMap<>();
        try {
            sessionService.deleteSessionByKey(sessionKey);
            response.put("success", true);
            response.put("message", "Session deleted");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.status(500).body(response);
        }
    }

    private Long getCurrentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.isAuthenticated() &&
                !(authentication.getPrincipal() instanceof String && "anonymousUser".equals(authentication.getPrincipal()))) {
            try {
                return Long.parseLong(authentication.getName());
            } catch (NumberFormatException e) {
                return null;
            }
        }
        return null;
    }
}
