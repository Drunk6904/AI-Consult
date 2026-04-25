package com.zhuofeng.ai_consult_backend.controller;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.zhuofeng.ai_consult_backend.config.StreamingConfig;
import com.zhuofeng.ai_consult_backend.model.ChatMessage;
import com.zhuofeng.ai_consult_backend.model.ChatSession;
import com.zhuofeng.ai_consult_backend.model.User;
import com.zhuofeng.ai_consult_backend.repository.UserRepository;
import com.zhuofeng.ai_consult_backend.service.ChatMessageService;
import com.zhuofeng.ai_consult_backend.service.ChatSessionService;
import com.zhuofeng.ai_consult_backend.service.DifyService;
import com.zhuofeng.ai_consult_backend.service.StreamingEventLogger;

import reactor.core.publisher.Flux;
import reactor.core.scheduler.Schedulers;

import java.io.IOException;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Collectors;

import org.springframework.data.domain.Page;

@RestController
@RequestMapping("/api/v1/chat")
public class ChatController {
    private static final Logger log = LoggerFactory.getLogger(ChatController.class);
    private final DifyService difyService;
    private final StreamingConfig streamingConfig;
    private final StreamingEventLogger streamingEventLogger;
    private final ChatSessionService chatSessionService;
    private final ChatMessageService chatMessageService;
    private final UserRepository userRepository;
    private final ObjectMapper objectMapper;

    public ChatController(DifyService difyService, StreamingConfig streamingConfig,
            StreamingEventLogger streamingEventLogger, ChatSessionService chatSessionService,
            ChatMessageService chatMessageService, UserRepository userRepository, ObjectMapper objectMapper) {
        this.difyService = difyService;
        this.streamingConfig = streamingConfig;
        this.streamingEventLogger = streamingEventLogger;
        this.chatSessionService = chatSessionService;
        this.chatMessageService = chatMessageService;
        this.userRepository = userRepository;
        this.objectMapper = objectMapper;
    }

    @PostMapping("/completions")
    public ResponseEntity<Map<String, Object>> chat(@RequestBody Map<String, Object> request) {
        Map<String, Object> response = new HashMap<>();

        try {
            String query = (String) request.get("query");
            String userId = (String) request.get("user");
            String sessionId = (String) request.get("session_id");
            String conversationId = (String) request.get("conversation_id");

            if (query == null || query.isEmpty()) {
                response.put("success", false);
                response.put("message", "Query cannot be empty");
                return ResponseEntity.badRequest().body(response);
            }

            if (userId == null) {
                userId = "anonymous";
            }

            // 检查用户是否已注册（认证）
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            boolean isRegistered = authentication != null && authentication.isAuthenticated() &&
                    !(authentication.getPrincipal() instanceof String
                            && "anonymousUser".equals(authentication.getPrincipal()));
            log.info("User registration status: {}, Workflow type: {}", isRegistered, difyService.getWorkflowType());

            // 只传递有效的 UUID 格式 conversation_id 给 Dify
            // 前端传递的 session_id 是自定义格式，不能直接传给 Dify
            String difyConversationId = null;
            if (conversationId != null && !conversationId.isEmpty() && isValidUUID(conversationId)) {
                difyConversationId = conversationId;
            }

            // 使用统一的 executeChat 方法，自动根据 FEATURE_FLAG_WORKFLOW_TYPE 路由
            Map<String, Object> chatResponse = difyService.executeChat(
                    query, userId, difyConversationId, isRegistered, sessionId).block();

            // 构建标准响应格式
            Map<String, Object> data = new HashMap<>();
            if (chatResponse != null) {
                // 记录关键信息，避免打印整个对象可能导致编码问题
                log.info("Chat response received - conversation_id: {}, message_id: {}",
                        chatResponse.get("conversation_id"),
                        chatResponse.get("message_id"));
                
                // 调试：打印响应结构
                log.info("[DEBUG] Response keys: {}", chatResponse.keySet());
                if (chatResponse.containsKey("data")) {
                    Object dataObj = chatResponse.get("data");
                    if (dataObj instanceof Map) {
                        Map<String, Object> dataMap = (Map<String, Object>) dataObj;
                        log.info("[DEBUG] data.status: {}", dataMap.get("status"));
                        log.info("[DEBUG] data.error: {}", dataMap.get("error"));
                        log.info("[DEBUG] data keys: {}", dataMap.keySet());
                        if (dataMap.containsKey("outputs")) {
                            Object outputsObj = dataMap.get("outputs");
                            log.info("[DEBUG] outputs: {}", outputsObj);
                        }
                    }
                }
                
                // 从响应中提取信息
                // Chatflow 返回格式：{answer: "...", conversation_id: "...", message_id: "..."}
                // Workflow 返回格式：{data: {outputs: {text: "..."}}}

                // 尝试获取 answer，如果不存在则尝试获取 message
                String answer = (String) chatResponse.get("answer");
                if (answer == null) {
                    answer = (String) chatResponse.get("message");
                }
                // 如果还是 null，尝试从 data.outputs 获取（Workflow 格式）
                if (answer == null && chatResponse.containsKey("data")) {
                    Object dataObj = chatResponse.get("data");
                    if (dataObj instanceof Map) {
                        Map<String, Object> dataMap = (Map<String, Object>) dataObj;
                        // 先尝试直接获取 answer/message
                        answer = (String) dataMap.get("answer");
                        if (answer == null) {
                            answer = (String) dataMap.get("message");
                        }
                        // 再尝试从 outputs 获取（Workflow 标准格式）
                        if (answer == null && dataMap.containsKey("outputs")) {
                            Object outputsObj = dataMap.get("outputs");
                            if (outputsObj instanceof Map) {
                                Map<String, Object> outputs = (Map<String, Object>) outputsObj;
                                // 尝试常见的输出变量名
                                answer = (String) outputs.get("text");
                                if (answer == null) {
                                    answer = (String) outputs.get("output");
                                }
                                if (answer == null) {
                                    answer = (String) outputs.get("result");
                                }
                                if (answer == null) {
                                    answer = (String) outputs.get("answer");
                                }
                                // 如果还是null，尝试获取第一个字符串值
                                if (answer == null) {
                                    for (Object value : outputs.values()) {
                                        if (value instanceof String && !((String) value).isEmpty()) {
                                            answer = (String) value;
                                            break;
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 打印完整的 Dify 响应
                log.info("========================================");
                log.info("[DIFY RESPONSE] Complete response:");
                try {
                    String jsonResponse = objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(chatResponse);
                    log.info("[DIFY RESPONSE] {}", jsonResponse);
                } catch (Exception e) {
                    log.error("[DIFY RESPONSE] Failed to serialize response", e);
                }
                log.info("========================================");

                // 提取 sources 和 confidence
                log.info("[chat] Extracting sources and confidence from response");
                String sourcesJson = extractSourcesJson(chatResponse);
                Double confidence = extractConfidence(chatResponse);
                log.info("[chat] Extracted - sourcesJson: {}, confidence: {}", 
                    sourcesJson != null ? sourcesJson.length() : "null", 
                    confidence);

                data.put("answer", answer);
                data.put("conversationId", chatResponse.get("conversation_id"));
                data.put("messageId", chatResponse.get("message_id"));
                data.put("session_id", sessionId);
                data.put("is_registered", isRegistered);
                data.put("workflow_type", difyService.getWorkflowType());
                
                // 添加 sources 和 confidence 到返回数据
                if (sourcesJson != null) {
                    data.put("sources", sourcesJson);
                    log.info("[chat] Added sources to response data");
                }
                if (confidence != null) {
                    data.put("confidence", confidence);
                    log.info("[chat] Added confidence to response data: {}", confidence);
                }

                // 保存消息到数据库
                saveMessagesToDatabase(userId, sessionId, query, answer, 
                        (String) chatResponse.get("conversation_id"), sourcesJson, confidence, isRegistered);
            }

            response.put("success", true);
            response.put("data", data);

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            String errorMessage = e.getMessage();
            String userFriendlyMessage = "AI服务暂时不可用，请稍后重试";

            // 检查是否是 Dify/模型服务错误
            if (errorMessage != null) {
                if (errorMessage.contains("Server Unavailable Error") ||
                        errorMessage.contains("Connection refused") ||
                        errorMessage.contains("host.docker.internal") ||
                        errorMessage.contains("11434")) {
                    log.error("========================================");
                    log.error("[ERROR] AI模型服务连接失败！");
                    log.error("[ERROR] 错误详情: {}", errorMessage);
                    log.error("[ERROR] 可能原因:");
                    log.error("   1. Ollama 服务未启动 (ollama serve)");
                    log.error("   2. Dify 配置的模型地址不正确");
                    log.error("   3. 模型服务端口 11434 未开放");
                    log.error("[ERROR] 解决方案:");
                    log.error("   - 启动 Ollama: ollama serve");
                    log.error("   - 或在 Dify 平台检查模型配置");
                    log.error("========================================");
                    userFriendlyMessage = "AI模型服务未启动，请联系管理员检查Ollama服务状态";
                } else if (errorMessage.contains("invalid_param") ||
                        errorMessage.contains("bad_request")) {
                    log.error("========================================");
                    log.error("[ERROR] Dify 请求参数错误！");
                    log.error("[ERROR] 错误详情: {}", errorMessage);
                    log.error("========================================");
                    userFriendlyMessage = "AI服务请求参数错误，请联系管理员";
                } else {
                    log.error("========================================");
                    log.error("[ERROR] AI聊天请求处理失败！");
                    log.error("[ERROR] 错误详情: {}", errorMessage);
                    log.error("========================================");
                }
            }

            response.put("success", false);
            response.put("message", userFriendlyMessage);
            response.put("error_detail", errorMessage);
            response.put("error_type", "AI_SERVICE_ERROR");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * 流式聊天接口 - SSE 输出
     * 用于实时返回 AI 生成的回答
     */
    @PostMapping(value = "/completions/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<Map<String, Object>> chatStreaming(@RequestBody Map<String, Object> request) {
        String query = (String) request.get("query");
        String userId = (String) request.get("user");
        String sessionId = (String) request.get("session_id");
        String conversationId = (String) request.get("conversation_id");

        if (query == null || query.isEmpty()) {
            Map<String, Object> errorEvent = new HashMap<>();
            errorEvent.put("event", "error");
            errorEvent.put("error_message", "Query cannot be empty");
            errorEvent.put("is_end", true);
            return Flux.just(errorEvent);
        }

        final String finalUserId = userId == null ? "anonymous" : userId;

        // 检查用户是否已注册（认证）
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        final boolean isRegistered = authentication != null && authentication.isAuthenticated() &&
                !(authentication.getPrincipal() instanceof String
                        && "anonymousUser".equals(authentication.getPrincipal()));

        log.info("Streaming chat request - User: {}, Registered: {}, Session: {}", finalUserId, isRegistered,
                sessionId);

        // 只传递有效的 UUID 格式 conversation_id 给 Dify
        String difyConversationId = null;
        if (conversationId != null && !conversationId.isEmpty() && isValidUUID(conversationId)) {
            difyConversationId = conversationId;
        }
        final String finalDifyConversationId = difyConversationId;

        // 使用流式执行方法
        return difyService.executeChatStreaming(query, finalUserId, finalDifyConversationId, isRegistered, sessionId)
                .map(event -> {
                    // 添加用户信息到每个事件
                    event.put("user_id", finalUserId);
                    event.put("is_registered", isRegistered);
                    return event;
                })
                .onErrorResume(error -> {
                    log.error("Streaming error occurred", error);
                    streamingEventLogger.logError(sessionId, finalUserId, "CONTROLLER_ERROR", error.getMessage());

                    Map<String, Object> errorEvent = new HashMap<>();
                    errorEvent.put("event", "error");
                    errorEvent.put("error_message", error.getMessage());
                    errorEvent.put("user_id", finalUserId);
                    errorEvent.put("is_registered", isRegistered);
                    errorEvent.put("is_end", true);
                    return Flux.just(errorEvent);
                });
    }

    /**
     * 流式聊天接口 - SseEmitter 版本（兼容性更好）
     * 用于实时返回 AI 生成的回答
     */
    @PostMapping(value = "/completions/stream-emitter")
    public SseEmitter chatStreamingEmitter(@RequestBody Map<String, Object> request) {
        String query = (String) request.get("query");
        String userId = (String) request.get("user");
        String sessionId = (String) request.get("session_id");
        String conversationId = (String) request.get("conversation_id");

        if (userId == null) {
            userId = "anonymous";
        }

        // 检查用户是否已注册（认证）
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        boolean isRegistered = authentication != null && authentication.isAuthenticated() &&
                !(authentication.getPrincipal() instanceof String
                        && "anonymousUser".equals(authentication.getPrincipal()));

        // 只传递有效的 UUID 格式 conversation_id 给 Dify
        String difyConversationId = null;
        if (conversationId != null && !conversationId.isEmpty() && isValidUUID(conversationId)) {
            difyConversationId = conversationId;
        }

        // 创建 SseEmitter，设置超时时间
        long timeout = streamingConfig.getStreamingTimeout() * 1000L + 10000L; // 额外10秒缓冲
        SseEmitter emitter = new SseEmitter(timeout);

        String finalUserId = userId;
        String finalSessionId = sessionId;
        String finalDifyConversationId = difyConversationId;

        // 异步处理流式响应
        Flux<Map<String, Object>> stream = difyService.executeChatStreaming(
                query, finalUserId, finalDifyConversationId, isRegistered, finalSessionId);

        AtomicBoolean isCompleted = new AtomicBoolean(false);

        stream.subscribeOn(Schedulers.boundedElastic())
                .subscribe(
                        event -> {
                            if (isCompleted.get())
                                return;
                            try {
                                // 添加用户信息
                                event.put("user_id", finalUserId);
                                event.put("is_registered", isRegistered);
                                emitter.send(event);

                                // 检查是否是结束事件
                                if (Boolean.TRUE.equals(event.get("is_end"))) {
                                    isCompleted.set(true);
                                    emitter.complete();
                                }
                            } catch (IOException e) {
                                log.error("Error sending SSE event", e);
                                isCompleted.set(true);
                                emitter.completeWithError(e);
                            }
                        },
                        error -> {
                            log.error("Streaming error", error);
                            if (!isCompleted.get()) {
                                try {
                                    Map<String, Object> errorEvent = new HashMap<>();
                                    errorEvent.put("event", "error");
                                    errorEvent.put("error_message", error.getMessage());
                                    errorEvent.put("user_id", finalUserId);
                                    errorEvent.put("is_registered", isRegistered);
                                    errorEvent.put("is_end", true);
                                    emitter.send(errorEvent);
                                } catch (IOException e) {
                                    log.error("Error sending error event", e);
                                }
                                isCompleted.set(true);
                                emitter.completeWithError(error);
                            }
                        },
                        () -> {
                            if (!isCompleted.get()) {
                                isCompleted.set(true);
                                emitter.complete();
                            }
                        });

        // 处理客户端断开连接
        emitter.onCompletion(() -> {
            log.info("SSE connection completed for session: {}", finalSessionId);
            streamingEventLogger.logDisconnection(finalSessionId, finalUserId, "completed");
        });

        emitter.onTimeout(() -> {
            log.warn("SSE connection timeout for session: {}", finalSessionId);
            streamingEventLogger.logTimeout(finalSessionId, finalUserId,
                    streamingConfig.getStreamingTimeout() * 1000L);
        });

        emitter.onError((error) -> {
            log.error("SSE connection error for session: {}", finalSessionId, error);
            streamingEventLogger.logError(finalSessionId, finalUserId, "SSE_ERROR", error.getMessage());
        });

        return emitter;
    }

    @GetMapping("/sessions/{id}/messages")
    public ResponseEntity<Map<String, Object>> getSessionMessages(@PathVariable Long id) {
        Map<String, Object> response = new HashMap<>();

        try {
            Optional<ChatSession> sessionOpt = chatSessionService.getSessionById(id);
            if (sessionOpt.isEmpty()) {
                response.put("success", false);
                response.put("message", "Session not found: " + id);
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
            }

            ChatSession session = sessionOpt.get();

            List<ChatMessage> messages = chatMessageService.getMessagesBySessionId(id);

            List<Map<String, Object>> messageList = messages.stream()
                    .map(msg -> {
                        Map<String, Object> msgMap = new HashMap<>();
                        msgMap.put("id", msg.getId());
                        msgMap.put("message_id", msg.getMessageId());
                        msgMap.put("role", msg.getRole());
                        msgMap.put("content", msg.getContent());
                        msgMap.put("sources", msg.getSources());
                        msgMap.put("confidence", msg.getConfidence());
                        msgMap.put("channel", msg.getChannel());
                        msgMap.put("message_type", msg.getMessageType());
                        msgMap.put("is_read", msg.getIsRead());
                        msgMap.put("created_at", msg.getCreatedAt());
                        return msgMap;
                    })
                    .collect(Collectors.toList());

            Map<String, Object> sessionData = new HashMap<>();
            sessionData.put("id", session.getId());
            sessionData.put("session_key", session.getSessionKey());
            sessionData.put("title", session.getTitle());
            sessionData.put("dify_conversation_id", session.getDifyConversationId());
            sessionData.put("session_mode", session.getSessionMode());
            sessionData.put("status", session.getStatus());
            sessionData.put("message_count", session.getMessageCount());
            sessionData.put("last_message_time", session.getLastMessageTime());
            sessionData.put("last_message_preview", session.getLastMessagePreview());
            sessionData.put("created_at", session.getCreatedAt());
            sessionData.put("updated_at", session.getUpdatedAt());

            Map<String, Object> data = new HashMap<>();
            data.put("messages", messageList);
            data.put("session", sessionData);

            response.put("success", true);
            response.put("data", data);

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("Failed to get session messages: {}", e.getMessage(), e);
            response.put("success", false);
            response.put("message", "Failed to get session messages: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    @GetMapping("/sessions/by-key/{sessionKey}")
    public ResponseEntity<Map<String, Object>> getSessionBySessionKey(@PathVariable String sessionKey) {
        Map<String, Object> response = new HashMap<>();

        try {
            Optional<ChatSession> sessionOpt = chatSessionService.getSessionByKey(sessionKey);
            if (sessionOpt.isEmpty()) {
                response.put("success", false);
                response.put("message", "Session not found: " + sessionKey);
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
            }

            ChatSession session = sessionOpt.get();

            List<ChatMessage> messages = chatMessageService.getMessagesBySessionId(session.getId());

            List<Map<String, Object>> messageList = messages.stream()
                    .map(msg -> {
                        Map<String, Object> msgMap = new HashMap<>();
                        msgMap.put("id", msg.getId());
                        msgMap.put("message_id", msg.getMessageId());
                        msgMap.put("role", msg.getRole());
                        msgMap.put("content", msg.getContent());
                        msgMap.put("sources", msg.getSources());
                        msgMap.put("confidence", msg.getConfidence());
                        msgMap.put("channel", msg.getChannel());
                        msgMap.put("message_type", msg.getMessageType());
                        msgMap.put("is_read", msg.getIsRead());
                        msgMap.put("created_at", msg.getCreatedAt());
                        return msgMap;
                    })
                    .collect(Collectors.toList());

            Map<String, Object> sessionData = new HashMap<>();
            sessionData.put("id", session.getId());
            sessionData.put("session_key", session.getSessionKey());
            sessionData.put("title", session.getTitle());
            sessionData.put("dify_conversation_id", session.getDifyConversationId());
            sessionData.put("session_mode", session.getSessionMode());
            sessionData.put("status", session.getStatus());
            sessionData.put("message_count", session.getMessageCount());
            sessionData.put("last_message_time", session.getLastMessageTime());
            sessionData.put("last_message_preview", session.getLastMessagePreview());
            sessionData.put("created_at", session.getCreatedAt());
            sessionData.put("updated_at", session.getUpdatedAt());

            Map<String, Object> data = new HashMap<>();
            data.put("messages", messageList);
            data.put("session", sessionData);

            response.put("success", true);
            response.put("data", data);

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("Failed to get session by sessionKey: {}", e.getMessage(), e);
            response.put("success", false);
            response.put("message", "Failed to get session: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    @GetMapping("/sessions")
    public ResponseEntity<Map<String, Object>> getSessions(
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate,
            @RequestParam(required = false) String keyword) {
        
        Map<String, Object> response = new HashMap<>();
        
        try {
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            if (authentication == null || !authentication.isAuthenticated() ||
                    (authentication.getPrincipal() instanceof String && "anonymousUser".equals(authentication.getPrincipal()))) {
                response.put("success", false);
                response.put("message", "用户未登录");
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
            }
            
            String username = authentication.getName();
            Optional<User> userOpt = userRepository.findByUsername(username);
            if (userOpt.isEmpty()) {
                response.put("success", false);
                response.put("message", "用户不存在");
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
            }
            
            Long userId = userOpt.get().getId();
            
            int pageNum = page != null ? page : 0;
            int pageSize = size != null ? size : 20;
            if (pageSize > 100) pageSize = 100;
            
            LocalDateTime startDateTime = null;
            LocalDateTime endDateTime = null;
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
            DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");
            
            if (startDate != null && !startDate.isEmpty()) {
                try {
                    if (startDate.length() == 10) {
                        startDateTime = LocalDateTime.parse(startDate + " 00:00:00", formatter);
                    } else {
                        startDateTime = LocalDateTime.parse(startDate, formatter);
                    }
                } catch (Exception e) {
                    log.warn("Invalid startDate format: {}", startDate);
                }
            }
            
            if (endDate != null && !endDate.isEmpty()) {
                try {
                    if (endDate.length() == 10) {
                        endDateTime = LocalDateTime.parse(endDate + " 23:59:59", formatter);
                    } else {
                        endDateTime = LocalDateTime.parse(endDate, formatter);
                    }
                } catch (Exception e) {
                    log.warn("Invalid endDate format: {}", endDate);
                }
            }
            
            String searchKeyword = (keyword != null && !keyword.trim().isEmpty()) ? keyword.trim() : null;
            
            Page<ChatSession> sessionPage = chatSessionService.getSessionsWithFilters(
                    userId, startDateTime, endDateTime, searchKeyword, pageNum, pageSize);
            
            List<Map<String, Object>> sessions = sessionPage.getContent().stream()
                    .map(session -> {
                        Map<String, Object> sessionMap = new HashMap<>();
                        sessionMap.put("id", session.getId());
                        sessionMap.put("sessionKey", session.getSessionKey());
                        sessionMap.put("title", session.getTitle());
                        sessionMap.put("messageCount", session.getMessageCount());
                        sessionMap.put("lastMessageTime", session.getLastMessageTime());
                        sessionMap.put("lastMessagePreview", session.getLastMessagePreview());
                        sessionMap.put("createdAt", session.getCreatedAt());
                        sessionMap.put("sessionMode", session.getSessionMode());
                        return sessionMap;
                    })
                    .collect(Collectors.toList());
            
            Map<String, Object> data = new HashMap<>();
            data.put("sessions", sessions);
            data.put("total", sessionPage.getTotalElements());
            data.put("page", pageNum);
            data.put("size", pageSize);
            data.put("totalPages", sessionPage.getTotalPages());
            
            response.put("success", true);
            response.put("data", data);
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            log.error("Failed to get sessions", e);
            response.put("success", false);
            response.put("message", "获取会话列表失败: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * 获取当前工作流类型配置
     */
    @PostMapping("/config")
    public ResponseEntity<Map<String, Object>> getConfig() {
        Map<String, Object> response = new HashMap<>();

        try {
            Map<String, Object> data = new HashMap<>();
            data.put("workflow_type", difyService.getWorkflowType());
            data.put("supported_types", new String[] { "workflow", "chatflow" });
            data.put("streaming_enabled", streamingConfig.isStreamingEnabled());
            data.put("streaming_timeout", streamingConfig.getStreamingTimeout());
            data.put("streaming_retry_max", streamingConfig.getStreamingRetryMax());

            response.put("success", true);
            response.put("data", data);

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("Failed to get config", e);
            response.put("success", false);
            response.put("message", "Failed to get config: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * 测试 Workflow 阻塞模式调用
     * 用于测试指定 Workflow 的返回结构
     */
    @PostMapping("/test-workflow")
    public ResponseEntity<Map<String, Object>> testWorkflow(@RequestBody Map<String, Object> request) {
        Map<String, Object> response = new HashMap<>();

        try {
            String query = (String) request.getOrDefault("query", "你好");
            String workflowId = (String) request.getOrDefault("workflow_id", "be19a7f2-f194-4915-a32d-a0da00f4fed8");
            String userId = (String) request.getOrDefault("user", "test_user");

            log.info("========================================");
            log.info("[TEST] 测试 Workflow 阻塞模式调用");
            log.info("[TEST] Workflow ID: {}", workflowId);
            log.info("[TEST] Query: {}", query);
            log.info("========================================");

            // 调用 DifyService 测试方法
            Map<String, Object> result = difyService.executeWorkflowBlocking(query, userId, workflowId).block();

            log.info("========================================");
            log.info("[TEST] Workflow 调用成功");
            log.info("========================================");

            response.put("success", true);
            response.put("data", result);

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("========================================");
            log.error("[TEST] Workflow 测试失败");
            log.error("[TEST] 错误: {}", e.getMessage());
            log.error("========================================");

            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * 验证字符串是否为有效的 UUID 格式
     */
    private boolean isValidUUID(String uuid) {
        if (uuid == null || uuid.isEmpty()) {
            return false;
        }
        try {
            java.util.UUID.fromString(uuid);
            return true;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    /**
     * 保存消息到数据库
     */
    private void saveMessagesToDatabase(String userId, String sessionId, String query, String answer,
            String difyConversationId, String sourcesJson, Double confidence, boolean isRegistered) {
        try {
            Long dbUserId = getUserIdFromAuth(userId, isRegistered);
            
            ChatSession session = getOrCreateSession(dbUserId, sessionId, difyConversationId, query);
            
            if (session != null) {
                chatMessageService.saveUserMessage(session, query);
                
                if (answer != null && !answer.isEmpty()) {
                    chatMessageService.saveAssistantMessage(session, answer, sourcesJson, confidence);
                }
                
                log.info("Messages saved to database - sessionId: {}, userId: {}", session.getId(), dbUserId);
            }
        } catch (Exception e) {
            log.error("Failed to save messages to database: {}", e.getMessage(), e);
        }
    }

    /**
     * 从认证信息中获取用户ID
     */
    private Long getUserIdFromAuth(String userId, boolean isRegistered) {
        if (!isRegistered) {
            return null;
        }
        
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.isAuthenticated()) {
            String username = authentication.getName();
            if (username != null && !"anonymousUser".equals(username)) {
                Optional<User> userOpt = userRepository.findByUsername(username);
                if (userOpt.isPresent()) {
                    return userOpt.get().getId();
                }
            }
        }
        return null;
    }

    /**
     * 获取或创建会话
     */
    private ChatSession getOrCreateSession(Long dbUserId, String sessionId, String difyConversationId, String query) {
        if (sessionId == null || sessionId.isEmpty()) {
            log.warn("Session ID is null or empty, cannot save messages");
            return null;
        }

        ChatSession session = chatSessionService.getSessionByKey(sessionId).orElse(null);
        
        if (session == null && difyConversationId != null && dbUserId != null) {
            session = chatSessionService.getSessionByUserIdAndDifyConversationId(dbUserId, difyConversationId)
                    .orElse(null);
        }
        
        if (session == null) {
            String title = query != null && query.length() > 50 
                    ? query.substring(0, 50) + "..." 
                    : query;
            session = chatSessionService.createSession(dbUserId, sessionId, title, difyConversationId);
            log.info("Created new session: {} for user: {}", session.getId(), dbUserId);
        } else {
            if (difyConversationId != null && !difyConversationId.equals(session.getDifyConversationId())) {
                chatSessionService.updateSession(session.getId(), null, difyConversationId, null, null, null);
            }
        }
        
        return session;
    }

    /**
     * 从响应中提取 sources JSON
     */
    private String extractSourcesJson(Map<String, Object> chatResponse) {
        try {
            log.info("[extractSourcesJson] Starting extraction, chatResponse keys: {}", chatResponse.keySet());
            
            // 临时调试：打印完整的 data 结构
            if (chatResponse.containsKey("data")) {
                Object dataObj = chatResponse.get("data");
                log.info("[extractSourcesJson] data field type: {}", dataObj != null ? dataObj.getClass() : "null");
                if (dataObj instanceof Map) {
                    Map<String, Object> dataMap = (Map<String, Object>) dataObj;
                    log.info("[extractSourcesJson] data keys: {}", dataMap.keySet());
                    
                    // 打印每个 key 的类型
                    dataMap.forEach((key, value) -> {
                        log.info("[extractSourcesJson] data[{}] type: {}", key, value != null ? value.getClass() : "null");
                    });
                    
                    // 检查 outputs 字段
                    if (dataMap.containsKey("outputs")) {
                        Object outputsObj = dataMap.get("outputs");
                        log.info("[extractSourcesJson] outputs type: {}", outputsObj != null ? outputsObj.getClass() : "null");
                        if (outputsObj instanceof Map) {
                            Map<String, Object> outputs = (Map<String, Object>) outputsObj;
                            log.info("[extractSourcesJson] outputs keys: {}", outputs.keySet());
                            
                            // 打印 outputs 中每个 key 的类型
                            outputs.forEach((key, value) -> {
                                log.info("[extractSourcesJson] outputs[{}] type: {}", key, value != null ? value.getClass() : "null");
                            });
                        }
                    }
                }
            }
            
            // 使用 DifyService 提取 retriever_resources
            List<Map<String, Object>> resources = difyService.extractRetrieverResources(chatResponse);
            log.info("[extractSourcesJson] Extracted {} resources", resources != null ? resources.size() : 0);
            
            if (resources != null && !resources.isEmpty()) {
                String json = objectMapper.writeValueAsString(resources);
                log.info("[extractSourcesJson] Returning JSON with length: {}", json.length());
                return json;
            }
            
            // 兼容旧逻辑：直接从响应中获取 sources 字段
            Object sources = chatResponse.get("sources");
            if (sources != null) {
                log.info("[extractSourcesJson] Found sources field in response");
                if (sources instanceof String) {
                    return (String) sources;
                }
                return objectMapper.writeValueAsString(sources);
            }
            
            if (chatResponse.containsKey("data")) {
                Object dataObj = chatResponse.get("data");
                if (dataObj instanceof Map) {
                    Map<String, Object> dataMap = (Map<String, Object>) dataObj;
                    Object dataSources = dataMap.get("sources");
                    if (dataSources != null) {
                        log.info("[extractSourcesJson] Found sources in data field");
                        if (dataSources instanceof String) {
                            return (String) dataSources;
                        }
                        return objectMapper.writeValueAsString(dataSources);
                    }
                }
            }
            
            log.info("[extractSourcesJson] No sources found");
        } catch (Exception e) {
            log.warn("Failed to extract sources from response: {}", e.getMessage());
        }
        return null;
    }

    /**
     * 从响应中提取 confidence
     */
    private Double extractConfidence(Map<String, Object> chatResponse) {
        try {
            // 优先从响应中直接获取 confidence
            Object confidence = chatResponse.get("confidence");
            if (confidence != null) {
                if (confidence instanceof Number) {
                    Double confValue = ((Number) confidence).doubleValue();
                    log.info("[extractConfidence] Extracted confidence from response: {}", confValue);
                    return confValue;
                }
                if (confidence instanceof String) {
                    Double confValue = Double.parseDouble((String) confidence);
                    log.info("[extractConfidence] Parsed confidence from string: {}", confValue);
                    return confValue;
                }
            }
            
            // 从 data 中获取 confidence
            if (chatResponse.containsKey("data")) {
                Object dataObj = chatResponse.get("data");
                if (dataObj instanceof Map) {
                    Map<String, Object> dataMap = (Map<String, Object>) dataObj;
                    Object dataConfidence = dataMap.get("confidence");
                    if (dataConfidence != null) {
                        if (dataConfidence instanceof Number) {
                            Double confValue = ((Number) dataConfidence).doubleValue();
                            log.info("[extractConfidence] Extracted confidence from data: {}", confValue);
                            return confValue;
                        }
                        if (dataConfidence instanceof String) {
                            Double confValue = Double.parseDouble((String) dataConfidence);
                            log.info("[extractConfidence] Parsed confidence from data string: {}", confValue);
                            return confValue;
                        }
                    }
                }
            }
            
            // 从 retriever_resources 的 score 计算置信度
            List<Map<String, Object>> resources = difyService.extractRetrieverResources(chatResponse);
            if (resources != null && !resources.isEmpty()) {
                double totalScore = 0.0;
                int count = 0;
                for (Map<String, Object> res : resources) {
                    Object scoreObj = res.get("score");
                    if (scoreObj instanceof Number) {
                        totalScore += ((Number) scoreObj).doubleValue();
                        count++;
                    }
                }
                if (count > 0) {
                    Double avgScore = totalScore / count;
                    log.info("[extractConfidence] Calculated confidence from {} resources, avg score: {}", count, avgScore);
                    return avgScore;
                }
            }
            
            log.debug("[extractConfidence] No confidence found in response");
        } catch (Exception e) {
            log.warn("Failed to extract confidence from response: {}", e.getMessage());
        }
        return null;
    }
}
