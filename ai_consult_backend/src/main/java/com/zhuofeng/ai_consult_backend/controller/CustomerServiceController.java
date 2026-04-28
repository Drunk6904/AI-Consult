package com.zhuofeng.ai_consult_backend.controller;

import com.zhuofeng.ai_consult_backend.model.ChatMessage;
import com.zhuofeng.ai_consult_backend.model.ChatSession;
import com.zhuofeng.ai_consult_backend.model.CustomerServiceMessage;
import com.zhuofeng.ai_consult_backend.model.TransferRecord;
import com.zhuofeng.ai_consult_backend.model.User;
import com.zhuofeng.ai_consult_backend.model.AgentStatus;
import com.zhuofeng.ai_consult_backend.service.AgentStatusService;
import com.zhuofeng.ai_consult_backend.service.ChatSessionService;
import com.zhuofeng.ai_consult_backend.service.CustomerServiceMessageService;
import com.zhuofeng.ai_consult_backend.service.CustomerServiceService;
import com.zhuofeng.ai_consult_backend.service.UserService;
import com.zhuofeng.ai_consult_backend.vo.ApiResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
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
    
    @Autowired
    private AgentStatusService agentStatusService;
    
    @Autowired
    private com.zhuofeng.ai_consult_backend.repository.TransferRecordRepository transferRecordRepository;
    
    @Autowired(required = false)
    private SimpMessagingTemplate messagingTemplate;
    
    @Autowired(required = false)
    private org.springframework.messaging.simp.SimpMessageSendingOperations messagingTemplate2;
    
    @Autowired
    private com.zhuofeng.ai_consult_backend.service.UserStatusService userStatusService;
    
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
            
            java.util.Optional<com.zhuofeng.ai_consult_backend.model.AgentStatus> leastBusyOpt = agentStatusService.getLeastBusyAgent();
            
            if (leastBusyOpt.isPresent()) {
                com.zhuofeng.ai_consult_backend.model.AgentStatus leastBusy = leastBusyOpt.get();
                Long assignedAgentId = leastBusy.getAgentId();
                
                record.setToAgentId(assignedAgentId);
                record.setStatus(1);
                customerServiceService.updateTransferRecord(record);
                
                agentStatusService.incrementCurrentConcurrent(assignedAgentId);
                
                if (messagingTemplate != null) {
                    String destination = "/topic/user/" + assignedAgentId + "/service";
                    
                    messagingTemplate.convertAndSend(
                        destination,
                        Map.of(
                            "type", "new_transfer_assigned",
                            "recordId", record.getId(),
                            "userId", userId,
                            "hasAiHistory", record.getAiHistory() != null && !record.getAiHistory().isEmpty(),
                            "timestamp", System.currentTimeMillis()
                        )
                    );
                }
            }
            
            ChatSession session = createOrUpdateChatSession(userId, record.getId(), leastBusyOpt.isPresent() ? "human" : "pending");
            
            ChatMessage systemMessage = chatMessageService.saveMessage(
                session.getId(),
                null,
                "system",
                leastBusyOpt.isPresent() ? "--- 用户已转接至人工客服 ---" : "--- 已请求人工客服，等待客服上线 ---",
                null,
                null
            );
            systemMessage.setMessageType("system_notice");
            chatMessageService.updateMessage(systemMessage);
            
            Map<String, Object> result = new HashMap<>();
            result.put("exists", false);
            result.put("recordId", record.getId());
            result.put("sessionId", session.getId());
            result.put("autoAssigned", leastBusyOpt.isPresent());
            if (leastBusyOpt.isPresent()) {
                result.put("assignedAgentId", leastBusyOpt.get().getAgentId());
            }
            String successMessage = leastBusyOpt.isPresent() ? "已自动分配客服" : "请求已发送，等待客服接单";
            return ResponseEntity.ok(ApiResponse.success(successMessage, result));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }
    
    /**
     * 客服抢单
     */
    @PostMapping("/grab/{recordId}")
    @PreAuthorize("hasRole('AGENT') or hasRole('ADMIN') or hasRole('SUPER_ADMIN')")
    public ResponseEntity<ApiResponse<?>> grabRequest(
            Authentication authentication,
            @PathVariable Long recordId) {
        try {
            Long agentId = getUserId(authentication);
            
            TransferRecord record = customerServiceService.grabRequest(recordId, agentId);
            
            // 保存系统消息：客服已接入
            messageService.saveMessage(recordId, null, null, "客服已接入，请开始沟通", "system", "system");
            
            // 发送 WebSocket 通知给用户
            if (messagingTemplate != null) {
                String destination = "/topic/user/" + record.getUserId() + "/service";
                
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
            }
            
            return ResponseEntity.ok(ApiResponse.success("抢单成功", record));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }
    
    /**
     * 获取待处理请求列表（客服专用）
     */
    @GetMapping("/requests/pending")
    @PreAuthorize("hasRole('AGENT') or hasRole('ADMIN') or hasRole('SUPER_ADMIN')")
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
    @PreAuthorize("hasRole('AGENT') or hasRole('ADMIN') or hasRole('SUPER_ADMIN')")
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
    @PreAuthorize("hasRole('AGENT') or hasRole('ADMIN') or hasRole('SUPER_ADMIN')")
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
    @GetMapping("/session/current")
    public ResponseEntity<ApiResponse<?>> getCurrentSession(Authentication authentication) {
        try {
            Long userId = getUserId(authentication);
            TransferRecord record = customerServiceService.getActiveSession(userId);
            if (record == null) {
                return ResponseEntity.ok(ApiResponse.success("无进行中的会话", null));
            }
            Map<String, Object> result = new HashMap<>();
            result.put("recordId", record.getId());
            result.put("toAgentId", record.getToAgentId());
            result.put("status", record.getStatus());
            if (record.getAiHistory() != null && !record.getAiHistory().isEmpty()) {
                result.put("aiHistory", record.getAiHistory());
            }
            return ResponseEntity.ok(ApiResponse.success("有进行中的会话", result));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }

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
            
            System.out.println("========== [sendMessage] 排查日志 ==========");
            System.out.println("senderId: " + senderId);
            System.out.println("recordId: " + recordId);
            System.out.println("content: " + content);
            System.out.println("senderType: " + senderType);
            System.out.println("===========================================");
            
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
            
            if ("user".equals(senderType)) {
                userStatusService.userSentMessage(senderId, recordId);
            } else {
                userStatusService.updateLastActive(record.getUserId());
            }
            
            if ("waiting".equals(record.getSessionStatus())) {
                record.setSessionStatus("active");
            }
            record.setLastMessageAt(LocalDateTime.now());
            transferRecordRepository.save(record);
            
            System.out.println("========== [sendMessage] 保存后的消息 ==========");
            System.out.println("message.id: " + message.getId());
            System.out.println("message.senderType: " + message.getSenderType());
            System.out.println("==============================================");
            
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

                    System.out.println("========== [sendMessage] WebSocket 推送 ==========");
                    System.out.println("wsMessage.senderType: " + wsMessage.get("senderType"));
                    System.out.println("=================================================");
                    
                    messagingTemplate2.convertAndSend("/topic/chat/" + recordId + "/messages", wsMessage);
                } catch (Exception e) {
                    // Handle error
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
     * 获取用户的所有历史记录（多轮转人工合并显示）
     */
    @GetMapping("/history/user/{userId}")
    public ResponseEntity<ApiResponse<?>> getUserChatHistory(
            Authentication authentication,
            @PathVariable Long userId) {
        try {
            List<CustomerServiceMessage> messages = messageService.getMessagesByUserId(userId);
            List<TransferRecord> records = messageService.getTransferRecordsByUserId(userId);
            
            Map<Long, TransferRecord> recordMap = new HashMap<>();
            for (TransferRecord record : records) {
                recordMap.put(record.getId(), record);
            }

            List<ChatSession> sessions = chatSessionService.getSessionsByUserId(userId);
            List<Map<String, Object>> aiHistory = new java.util.ArrayList<>();
            for (ChatSession session : sessions) {
                List<ChatMessage> chatMessages = chatMessageService.getMessagesBySessionId(session.getId());
                for (ChatMessage msg : chatMessages) {
                    if (!"system".equals(msg.getRole()) && msg.getContent() != null) {
                        Map<String, Object> aiMsg = new HashMap<>();
                        aiMsg.put("id", msg.getId());
                        aiMsg.put("role", msg.getRole());
                        aiMsg.put("content", msg.getContent());
                        aiMsg.put("createdAt", msg.getCreatedAt());
                        aiMsg.put("sessionId", session.getId());
                        aiHistory.add(aiMsg);
                    }
                }
            }
            aiHistory.sort((a, b) -> {
                LocalDateTime timeA = (LocalDateTime) a.get("createdAt");
                LocalDateTime timeB = (LocalDateTime) b.get("createdAt");
                if (timeA == null && timeB == null) return 0;
                if (timeA == null) return 1;
                if (timeB == null) return -1;
                return timeA.compareTo(timeB);
            });

            Map<String, Object> result = new HashMap<>();
            result.put("messages", messages);
            result.put("transferRecords", records);
            result.put("recordMap", recordMap);
            result.put("aiHistory", aiHistory);

            return ResponseEntity.ok(ApiResponse.success(result));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }
    
    /**
     * 结束会话
     */
    @PostMapping("/complete/{recordId}")
    @PreAuthorize("hasRole('AGENT') or hasRole('ADMIN') or hasRole('SUPER_ADMIN')")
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
                        "会话已结束",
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
            
            // 调用Service层处理
            TransferRecord record = customerServiceService.userLeaveSession(recordId, userId);
            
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
            
            return ResponseEntity.ok(ApiResponse.success("已离开人工客服会话", record));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }
    
    /**
     * 标记消息为已读
     */
    @PostMapping("/rejoin/{recordId}")
    public ResponseEntity<ApiResponse<?>> rejoinSession(
            Authentication authentication,
            @PathVariable Long recordId) {
        try {
            Long userId = getUserId(authentication);
            TransferRecord record = messageService.getTransferRecord(recordId)
                    .orElseThrow(() -> new RuntimeException("会话记录不存在"));

            if (!record.getUserId().equals(userId)) {
                return ResponseEntity.badRequest().body(ApiResponse.error("无权操作此会话"));
            }

            if (record.getStatus() != 1) {
                return ResponseEntity.badRequest().body(ApiResponse.error("会话不在进行中"));
            }

            messageService.saveMessage(recordId, null, record.getToAgentId(), "用户已重新进入会话", "system", "system");

            if (messagingTemplate2 != null) {
                try {
                    Map<String, Object> wsMessage = new HashMap<>();
                    wsMessage.put("recordId", recordId);
                    wsMessage.put("content", "用户已重新进入会话");
                    wsMessage.put("senderType", "system");
                    wsMessage.put("messageType", "system");
                    wsMessage.put("createdAt", LocalDateTime.now().toString());
                    messagingTemplate2.convertAndSend("/topic/chat/" + recordId + "/messages", wsMessage);
                } catch (Exception e) {
                    // ignore
                }
            }

            return ResponseEntity.ok(ApiResponse.success("通知已发送", null));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }

    /**
     * 用户连接WebSocket时注册在线状态
     */
    @PostMapping("/connect/{recordId}")
    public ResponseEntity<ApiResponse<?>> registerConnection(
            Authentication authentication,
            @PathVariable Long recordId) {
        try {
            Long userId = getUserId(authentication);
            String sessionId = "ws_" + userId + "_" + System.currentTimeMillis();
            userStatusService.userConnected(sessionId, userId, recordId);
            return ResponseEntity.ok(ApiResponse.success("连接已注册", null));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }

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
        List<ChatSession> sessions = chatSessionService.getSessionsByUserId(userId);
        for (ChatSession session : sessions) {
            if (session.getTransferRecordId() != null && session.getTransferRecordId().equals(transferRecordId)) {
                return chatSessionService.updateSessionTransferRecord(
                    session.getId(),
                    transferRecordId,
                    sessionMode
                );
            }
        }
        
        String sessionKey = "sess_" + System.currentTimeMillis() + "_" + transferRecordId;
        ChatSession createdSession = chatSessionService.createSession(userId, sessionKey, "人工客服会话", null);
        createdSession.setTransferRecordId(transferRecordId);
        createdSession.setSessionMode(sessionMode);
        return createdSession;
    }
    
    /**
     * 客服更新自己的状态
     */
    @PutMapping("/agents/status")
    @PreAuthorize("hasRole('AGENT') or hasRole('ADMIN') or hasRole('SUPER_ADMIN')")
    public ResponseEntity<ApiResponse<?>> updateAgentStatus(
            Authentication authentication,
            @RequestBody Map<String, String> request) {
        try {
            Long agentId = getUserId(authentication);
            String status = request.get("status");
            
            if (status == null || status.isEmpty()) {
                return ResponseEntity.badRequest().body(ApiResponse.error("状态不能为空"));
            }
            
            AgentStatus agentStatus = agentStatusService.updateStatus(agentId, status);
            return ResponseEntity.ok(ApiResponse.success("状态更新成功", agentStatus));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }
    
    /**
     * 获取在线客服列表
     */
    @GetMapping("/agents/online")
    @PreAuthorize("hasRole('AGENT') or hasRole('ADMIN') or hasRole('SUPER_ADMIN')")
    public ResponseEntity<ApiResponse<?>> getOnlineAgents() {
        try {
            List<AgentStatus> onlineAgents = agentStatusService.getOnlineAgents();
            return ResponseEntity.ok(ApiResponse.success(onlineAgents));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }
    
    /**
     * 获取客服负载信息
     */
    @GetMapping("/agents/workload")
    @PreAuthorize("hasRole('AGENT') or hasRole('ADMIN') or hasRole('SUPER_ADMIN')")
    public ResponseEntity<ApiResponse<?>> getAgentWorkload(Authentication authentication) {
        try {
            Long agentId = getUserId(authentication);
            AgentStatus agentStatus = agentStatusService.getAgentStatus(agentId)
                    .orElseThrow(() -> new RuntimeException("未找到客服状态信息"));
            
            Map<String, Object> result = new HashMap<>();
            result.put("agentId", agentId);
            result.put("status", agentStatus.getStatus());
            result.put("maxConcurrent", agentStatus.getMaxConcurrent());
            result.put("currentConcurrent", agentStatus.getCurrentConcurrent());
            result.put("lastActiveAt", agentStatus.getLastActiveAt());
            
            return ResponseEntity.ok(ApiResponse.success(result));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }
    
    /**
     * 会话转接
     */
    @PostMapping("/transfer/{recordId}")
    @PreAuthorize("hasRole('AGENT') or hasRole('ADMIN') or hasRole('SUPER_ADMIN')")
    public ResponseEntity<ApiResponse<?>> transferSession(
            Authentication authentication,
            @PathVariable Long recordId,
            @RequestBody Map<String, Object> request) {
        try {
            Long agentId = getUserId(authentication);
            Long targetAgentId = Long.valueOf(request.get("targetAgentId").toString());
            
            TransferRecord record = customerServiceService.transferSession(recordId, agentId, targetAgentId);
            return ResponseEntity.ok(ApiResponse.success("转接成功", record));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }
}
