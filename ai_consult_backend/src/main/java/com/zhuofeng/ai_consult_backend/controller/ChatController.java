package com.zhuofeng.ai_consult_backend.controller;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.zhuofeng.ai_consult_backend.config.StreamingConfig;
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
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;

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
                // 从响应中提取信息
                // Chatflow 返回格式：{answer: "...", conversation_id: "...", message_id: "..."}
                // Workflow 返回格式：{message: "...", conversation_id: "...", ...}

                // 尝试获取 answer，如果不存在则尝试获取 message
                String answer = (String) chatResponse.get("answer");
                if (answer == null) {
                    answer = (String) chatResponse.get("message");
                }
                // 如果还是 null，尝试从 data 字段获取（某些 workflow 可能嵌套在 data 中）
                if (answer == null && chatResponse.containsKey("data")) {
                    Object dataObj = chatResponse.get("data");
                    if (dataObj instanceof Map) {
                        Map<String, Object> dataMap = (Map<String, Object>) dataObj;
                        answer = (String) dataMap.get("answer");
                        if (answer == null) {
                            answer = (String) dataMap.get("message");
                        }
                    }
                }

                // 提取 sources 和 confidence
                String sourcesJson = extractSourcesJson(chatResponse);
                Double confidence = extractConfidence(chatResponse);

                data.put("answer", answer);
                data.put("conversationId", chatResponse.get("conversation_id"));
                data.put("messageId", chatResponse.get("message_id"));
                data.put("session_id", sessionId);
                data.put("is_registered", isRegistered);
                data.put("workflow_type", difyService.getWorkflowType());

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
            Object sources = chatResponse.get("sources");
            if (sources != null) {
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
                        if (dataSources instanceof String) {
                            return (String) dataSources;
                        }
                        return objectMapper.writeValueAsString(dataSources);
                    }
                }
            }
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
            Object confidence = chatResponse.get("confidence");
            if (confidence != null) {
                if (confidence instanceof Number) {
                    return ((Number) confidence).doubleValue();
                }
                if (confidence instanceof String) {
                    return Double.parseDouble((String) confidence);
                }
            }
            
            if (chatResponse.containsKey("data")) {
                Object dataObj = chatResponse.get("data");
                if (dataObj instanceof Map) {
                    Map<String, Object> dataMap = (Map<String, Object>) dataObj;
                    Object dataConfidence = dataMap.get("confidence");
                    if (dataConfidence != null) {
                        if (dataConfidence instanceof Number) {
                            return ((Number) dataConfidence).doubleValue();
                        }
                        if (dataConfidence instanceof String) {
                            return Double.parseDouble((String) dataConfidence);
                        }
                    }
                }
            }
        } catch (Exception e) {
            log.warn("Failed to extract confidence from response: {}", e.getMessage());
        }
        return null;
    }
}
