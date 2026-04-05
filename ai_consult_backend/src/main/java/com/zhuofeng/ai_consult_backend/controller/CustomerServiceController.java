package com.zhuofeng.ai_consult_backend.controller;

import com.zhuofeng.ai_consult_backend.model.ChatMessage;
import com.zhuofeng.ai_consult_backend.model.ChatSession;
import com.zhuofeng.ai_consult_backend.model.CustomerServiceMessage;
import com.zhuofeng.ai_consult_backend.model.TransferRecord;
import com.zhuofeng.ai_consult_backend.model.User;
import com.zhuofeng.ai_consult_backend.service.ChatSessionService;
import com.zhuofeng.ai_consult_backend.service.CustomerServiceMessageService;
import com.zhuofeng.ai_consult_backend.service.CustomerServiceService;
import com.zhuofeng.ai_consult_backend.service.UserService;
import com.zhuofeng.ai_consult_backend.vo.ApiResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/customer-service")
public class CustomerServiceController {
    
    private final CustomerServiceService customerServiceService;
    private final UserService userService;
    
    @Autowired
    private CustomerServiceMessageService messageService;
    
    @Autowired
    private ChatSessionService chatSessionService;
    
    @Autowired
    private com.zhuofeng.ai_consult_backend.service.ChatMessageService chatMessageService;
    
    @Autowired(required = false)
    private SimpMessagingTemplate messagingTemplate;
    
    @Autowired(required = false)
    private org.springframework.messaging.simp.SimpMessageSendingOperations messagingTemplate2;
    
    public CustomerServiceController(CustomerServiceService customerServiceService, UserService userService) {
        this.customerServiceService = customerServiceService;
        this.userService = userService;
    }
    
    /**
     * 请求人工客服
     */
    @PostMapping("/request")
    public ResponseEntity<ApiResponse<?>> requestAgent(
            Authentication authentication,
            @RequestBody Map<String, Object> request) {
        try {
            Long userId = getUserId(authentication);
            String reason = (String) request.get("reason");
            String aiHistory = request.get("aiHistory") != null ? request.get("aiHistory").toString() : null;

            // 检查是否有未结束的会话
            TransferRecord activeSession = customerServiceService.getActiveSession(userId);
            if (activeSession != null) {
                Map<String, Object> result = new HashMap<>();
                result.put("exists", true);
                result.put("recordId", activeSession.getId());
                result.put("status", activeSession.getStatus());
                result.put("toAgentId", activeSession.getToAgentId());
                return ResponseEntity.ok(ApiResponse.success("您有一个进行中的会话", result));
            }

            TransferRecord record = customerServiceService.requestAgent(userId, reason, aiHistory);
            
            // 创建或更新 ChatSession，设置 session_mode="human"
            ChatSession session = createOrUpdateChatSession(userId, record.getId(), "human");
            
            // 插入系统消息
            ChatMessage systemMessage = chatMessageService.saveMessage(
                session.getId(),
                null,
                "system",
                "--- 用户已转接至人工客服 ---",
                null,
                null
            );
            systemMessage.setMessageType("system_notice");
            chatMessageService.updateMessage(systemMessage);
            
            Map<String, Object> result = new HashMap<>();
            result.put("exists", false);
            result.put("recordId", record.getId());
            result.put("sessionId", session.getId());
            return ResponseEntity.ok(ApiResponse.success("请求已发送，等待客服接单", result));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }
    
    /**
     * 客服抢单
     */
    @PostMapping("/grab/{recordId}")
    public ResponseEntity<ApiResponse<?>> grabRequest(
            Authentication authentication,
            @PathVariable Long recordId) {
        try {
            Long agentId = getUserId(authentication);
            System.out.println("【抢单】开始，recordId=" + recordId + ", 客服 ID=" + agentId);
            
            TransferRecord record = customerServiceService.grabRequest(recordId, agentId);
            System.out.println("【抢单】成功，用户 ID=" + record.getUserId());
            
            // 保存系统消息：客服已接入
            messageService.saveMessage(recordId, null, null, "客服已接入，请开始沟通", "system", "system");
            System.out.println("【抢单】系统消息已保存");
            
            // 发送 WebSocket 通知给用户
            if (messagingTemplate != null) {
                System.out.println("【抢单】准备发送 WebSocket 通知到用户 " + record.getUserId());
                
                // 使用普通 topic 频道，绕过用户认证问题
                String destination = "/topic/user/" + record.getUserId() + "/service";
                System.out.println("【抢单】发送目标频道：" + destination);
                
                messagingTemplate.convertAndSend(
                    destination,
                    Map.of(
                        "type", "agent_assigned",
                        "recordId", recordId,
                        "agentId", agentId,
                        "hasAiHistory", record.getAiHistory() != null && !record.getAiHistory().isEmpty(),
                        "timestamp", System.currentTimeMillis()
                    )
                );
                
                System.out.println("【抢单】✓ WebSocket 通知已发送到 " + destination);
            } else {
                System.out.println("【抢单】✗ 警告：messagingTemplate 为 null，无法发送 WebSocket 通知");
            }
            
            return ResponseEntity.ok(ApiResponse.success("抢单成功", record));
        } catch (Exception e) {
            System.err.println("【抢单】失败：" + e.getMessage());
            e.printStackTrace();
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }
    
    /**
     * 获取待处理请求列表（客服专用）
     */
    @GetMapping("/requests/pending")
    public ResponseEntity<ApiResponse<?>> getPendingRequests() {
        try {
            List<TransferRecord> requests = customerServiceService.getPendingRequests();
            return ResponseEntity.ok(ApiResponse.success(requests));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }
    
    /**
     * 获取客服的进行中会话列表（客服专用）
     */
    @GetMapping("/requests/my")
    public ResponseEntity<ApiResponse<?>> getMyRequests(Authentication authentication) {
        try {
            Long agentId = getUserId(authentication);
            List<TransferRecord> requests = customerServiceService.getMyRequests(agentId);
            return ResponseEntity.ok(ApiResponse.success(requests));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }
    
    /**
     * 获取客服的历史会话列表（客服专用）
     */
    @GetMapping("/requests/history")
    public ResponseEntity<ApiResponse<?>> getHistoryRequests(Authentication authentication) {
        try {
            Long agentId = getUserId(authentication);
            List<TransferRecord> requests = customerServiceService.getHistoryRequests(agentId);
            return ResponseEntity.ok(ApiResponse.success(requests));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }
    
    /**
     * 获取用户的转接记录
     */
    @GetMapping("/records")
    public ResponseEntity<ApiResponse<?>> getUserRecords(Authentication authentication) {
        try {
            Long userId = getUserId(authentication);
            List<TransferRecord> records = customerServiceService.getUserRecords(userId);
            return ResponseEntity.ok(ApiResponse.success(records));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }
    
    /**
     * 发送消息（用户或客服）
     */
    @PostMapping("/message")
    public ResponseEntity<ApiResponse<?>> sendMessage(
            Authentication authentication,
            @RequestBody Map<String, Object> request) {
        try {
            Long senderId = getUserId(authentication);
            Long recordId = Long.valueOf(request.get("recordId").toString());
            String content = (String) request.get("content");
            String senderType = (String) request.get("senderType");
            
            TransferRecord record = messageService.getTransferRecord(recordId)
                    .orElseThrow(() -> new RuntimeException("会话记录不存在"));
            
            Long receiverId;
            if ("user".equals(senderType)) {
                receiverId = record.getToAgentId();
            } else {
                receiverId = record.getUserId();
            }
            
            if (receiverId == null) {
                return ResponseEntity.badRequest().body(ApiResponse.error("对方尚未接单，无法发送消息"));
            }
            
            CustomerServiceMessage message = messageService.saveMessage(
                    recordId, senderId, receiverId, content, senderType, "text");
            
            // 通过 WebSocket 发送实时通知
            if (messagingTemplate2 != null) {
                try {
                    Map<String, Object> wsMessage = new HashMap<>();
                    wsMessage.put("id", message.getId());
                    wsMessage.put("recordId", recordId);
                    wsMessage.put("senderId", senderId);
                    wsMessage.put("content", content);
                    wsMessage.put("senderType", senderType);
                    wsMessage.put("messageType", "text");
                    wsMessage.put("createdAt", message.getCreatedAt().toString());
                    
                    messagingTemplate2.convertAndSend("/topic/chat/" + recordId + "/messages", wsMessage);
                    System.out.println("[CustomerServiceController] WebSocket 消息已发送到 /topic/chat/" + recordId + "/messages");
                } catch (Exception e) {
                    System.err.println("[CustomerServiceController] 发送 WebSocket 消息失败：" + e.getMessage());
                }
            }
            
            return ResponseEntity.ok(ApiResponse.success("消息发送成功", message));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }

    /**
     * 保存 AI 历史消息（用于同步）
     */
    @PostMapping("/ai-messages/batch")
    public ResponseEntity<ApiResponse<?>> saveAiMessages(
            @RequestBody Map<String, Object> request) {
        try {
            Long recordId = Long.valueOf(request.get("recordId").toString());
            List<Map<String, Object>> messages = (List<Map<String, Object>>) request.get("messages");
            
            if (messages == null || messages.isEmpty()) {
                return ResponseEntity.ok(ApiResponse.success("没有消息需要同步", null));
            }

            TransferRecord record = messageService.getTransferRecord(recordId)
                    .orElseThrow(() -> new RuntimeException("会话记录不存在"));
            
            int savedCount = 0;
            for (Map<String, Object> msg : messages) {
                try {
                    String role = (String) msg.get("role");
                    String content = (String) msg.get("content");
                    Long timestamp = msg.get("timestamp") != null ? 
                            Long.valueOf(msg.get("timestamp").toString()) : null;
                    
                    if (role != null && content != null) {
                        String senderType = "user".equals(role) ? "user" : "agent";
                        messageService.saveMessage(
                                recordId,
                                record.getUserId(),
                                record.getToAgentId() != null ? record.getToAgentId() : record.getUserId(),
                                content,
                                senderType,
                                "ai_history");
                        savedCount++;
                    }
                } catch (Exception e) {
                    // 忽略单条消息保存失败，继续处理其他消息
                }
            }
            
            return ResponseEntity.ok(ApiResponse.success("已同步 " + savedCount + " 条 AI 消息", null));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }
    
    /**
     * 获取聊天记录
     */
    @GetMapping("/history/{recordId}")
    public ResponseEntity<ApiResponse<?>> getChatHistory(
            Authentication authentication,
            @PathVariable Long recordId) {
        try {
            Long userId = getUserId(authentication);
            List<CustomerServiceMessage> messages = messageService.getMessagesByRecordId(recordId);
            TransferRecord record = messageService.getTransferRecord(recordId).orElse(null);

            Map<String, Object> result = new HashMap<>();
            result.put("messages", messages);
            result.put("unreadCount", messageService.getUnreadCount(recordId, userId));
            if (record != null && record.getAiHistory() != null && !record.getAiHistory().isEmpty()) {
                result.put("aiHistory", record.getAiHistory());
            }

            return ResponseEntity.ok(ApiResponse.success(result));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }
    
    /**
     * 结束会话
     */
    @PostMapping("/complete/{recordId}")
    public ResponseEntity<ApiResponse<?>> completeRequest(
            Authentication authentication,
            @PathVariable Long recordId) {
        try {
            Long agentId = getUserId(authentication);
            TransferRecord record = customerServiceService.completeRequest(recordId, agentId);

            // 获取关联的 ChatSession
            List<ChatSession> sessions = chatSessionService.getSessionsByUserId(record.getUserId());
            for (ChatSession session : sessions) {
                if (session.getTransferRecordId() != null && session.getTransferRecordId().equals(recordId)) {
                    // 插入系统消息：会话已结束
                    ChatMessage systemMessage = chatMessageService.saveMessage(
                        session.getId(),
                        null,
                        "system",
                        "用户已离开会话",
                        null,
                        null
                    );
                    systemMessage.setMessageType("system_notice");
                    chatMessageService.updateMessage(systemMessage);
                    break;
                }
            }

            return ResponseEntity.ok(ApiResponse.success("会话已结束", record));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }
    
    /**
     * 用户主动离开人工客服会话
     */
    @PostMapping("/leave/{recordId}")
    public ResponseEntity<ApiResponse<?>> leaveSession(
            Authentication authentication,
            @PathVariable Long recordId) {
        try {
            Long userId = getUserId(authentication);
            
            // 获取转接记录
            TransferRecord record = messageService.getTransferRecord(recordId)
                    .orElseThrow(() -> new RuntimeException("会话记录不存在"));
            
            if (!record.getUserId().equals(userId)) {
                return ResponseEntity.badRequest().body(ApiResponse.error("无权操作此会话"));
            }
            
            // 获取关联的 ChatSession
            List<ChatSession> sessions = chatSessionService.getSessionsByUserId(userId);
            ChatSession targetSession = null;
            for (ChatSession session : sessions) {
                if (session.getTransferRecordId() != null && session.getTransferRecordId().equals(recordId)) {
                    targetSession = session;
                    break;
                }
            }
            
            if (targetSession != null) {
                // 切换 session_mode 回 "ai"
                chatSessionService.updateSessionTransferRecord(targetSession.getId(), recordId, "ai");
                
                // 插入系统消息
                ChatMessage systemMessage = chatMessageService.saveMessage(
                    targetSession.getId(),
                    null,
                    "system",
                "--- 用户已离开人工客服，转回 AI 客服 ---",
                    null,
                    null
                );
                systemMessage.setMessageType("system_notice");
                chatMessageService.updateMessage(systemMessage);
            }
            
            return ResponseEntity.ok(ApiResponse.success("已离开人工客服会话", null));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }
    
    /**
     * 标记消息为已读
     */
    @PostMapping("/read/{messageId}")
    public ResponseEntity<ApiResponse<?>> markAsRead(@PathVariable Long messageId) {
        try {
            messageService.markAsRead(messageId);
            return ResponseEntity.ok(ApiResponse.success("已标记为已读", null));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }
    
    /**
     * 标记所有消息为已读
     */
    @PostMapping("/read-all/{recordId}")
    public ResponseEntity<ApiResponse<?>> markAllAsRead(
            Authentication authentication,
            @PathVariable Long recordId) {
        try {
            Long receiverId = getUserId(authentication);
            messageService.markAllAsRead(recordId, receiverId);
            return ResponseEntity.ok(ApiResponse.success("全部标记为已读", null));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }
    
    private Long getUserId(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new RuntimeException("用户未登录");
        }
        
        // 从 Principal 获取用户名
        String username;
        Object principal = authentication.getPrincipal();
        
        if (principal instanceof User) {
            // 如果是 User 实体，直接返回 ID
            return ((User) principal).getId();
        } else if (principal instanceof org.springframework.security.core.userdetails.User) {
            // 如果是 Spring Security 的 UserDetails
            username = ((org.springframework.security.core.userdetails.User) principal).getUsername();
        } else {
            username = principal.toString();
        }
        
        // 通过用户名查询用户 ID
        User user = userService.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("用户不存在：" + username));
        return user.getId();
    }
    
    /**
     * 创建或更新 ChatSession
     */
    private ChatSession createOrUpdateChatSession(Long userId, Long transferRecordId, String sessionMode) {
        // 检查是否已有会话关联到此转接记录
        List<ChatSession> sessions = chatSessionService.getSessionsByUserId(userId);
        for (ChatSession session : sessions) {
            if (session.getTransferRecordId() != null && session.getTransferRecordId().equals(transferRecordId)) {
                // 更新现有会话的模式
                return chatSessionService.updateSessionTransferRecord(
                    session.getId(),
                    transferRecordId,
                    sessionMode
                );
            }
        }
        
        // 创建新会话
        String sessionKey = "sess_" + System.currentTimeMillis() + "_" + transferRecordId;
        ChatSession createdSession = chatSessionService.createSession(userId, sessionKey, "人工客服会话", null);
        createdSession.setTransferRecordId(transferRecordId);
        createdSession.setSessionMode(sessionMode);
        return createdSession;
    }
}
