package com.zhuofeng.ai_consult_backend.service;

import com.zhuofeng.ai_consult_backend.config.StreamingConfig;
import com.zhuofeng.ai_consult_backend.model.ChatMessage;
import com.zhuofeng.ai_consult_backend.model.Order;
import com.zhuofeng.ai_consult_backend.model.ServiceRecord;
import com.zhuofeng.ai_consult_backend.model.User;
import com.zhuofeng.ai_consult_backend.repository.ChatMessageRepository;
import com.zhuofeng.ai_consult_backend.repository.OrderRepository;
import com.zhuofeng.ai_consult_backend.repository.ServiceRecordRepository;
import com.zhuofeng.ai_consult_backend.repository.UserRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.core.io.FileSystemResource;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.reactive.function.BodyInserters;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import com.fasterxml.jackson.databind.ObjectMapper;

import jakarta.annotation.PostConstruct;
import java.io.File;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

@Slf4j
@Service
public class DifyService {
    private final SystemConfigService systemConfigService;
    private WebClient webClient;
    private WebClient datasetWebClient;
    private final WebClient webhookWebClient;
    private WebClient workflowWebClient;
    private String publicKnowledgeBaseId;
    private String privateKnowledgeBaseId;
    private String baseUrl;
    private String chatflowApiKey;
    private String workflowApiKey;
    private String datasetApiKey;
    private String webhookUrl;
    private String webhookDebugUrl;
    private String guestWorkflowId;
    private String guestWorkflowApiKey;
    private String loggedInWorkflowId;
    private String loggedInWorkflowApiKey;
    private String publicKnowledgeBaseUrl;
    private String privateKnowledgeBaseUrl;

    @Value("${dify.feature.workflow.type:workflow}")
    private String workflowType;

    private static final String WORKFLOW_TYPE = "workflow";
    private static final String CHATFLOW_TYPE = "chatflow";

    @Autowired
    private StreamingConfig streamingConfig;
    @Autowired
    private StreamingEventLogger streamingEventLogger;
    @Autowired
    private StreamingErrorHandler streamingErrorHandler;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private ChatMessageRepository chatMessageRepository;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private ServiceRecordRepository serviceRecordRepository;

    public DifyService(
            SystemConfigService systemConfigService,
            @Value("${dify.api.url}") String apiUrl,
            @Value("${dify.chatflow.api.key}") String chatflowApiKey,
            @Value("${dify.workflow.api.key}") String workflowApiKey,
            @Value("${dify.dataset.api.key}") String datasetApiKey,
            @Value("${dify.knowledge.base.id}") String knowledgeBaseId,
            @Value("${dify.knowledge.private.base.id}") String privateKnowledgeBaseId,
            @Value("${dify.workflow.logged-in.id}") String loggedInWorkflowId,
            @Value("${dify.workflow.logged-in.api.key}") String loggedInWorkflowApiKey,
            @Value("${dify.workflow.guest.id}") String guestWorkflowId,
            @Value("${dify.workflow.guest.api.key}") String guestWorkflowApiKey,
            @Value("${dify.webhook.url}") String webhookUrl,
            @Value("${dify.webhook.debug.url}") String webhookDebugUrl) {
        this.systemConfigService = systemConfigService;
        this.webhookWebClient = WebClient.builder().build();
        this.webhookDebugUrl = webhookDebugUrl;

        this.baseUrl = (apiUrl == null || apiUrl.trim().isEmpty()) ? "http://localhost/v1" : apiUrl;
        this.chatflowApiKey = chatflowApiKey;
        this.workflowApiKey = workflowApiKey;
        this.datasetApiKey = datasetApiKey;
        this.publicKnowledgeBaseId = knowledgeBaseId;
        this.privateKnowledgeBaseId = privateKnowledgeBaseId;
        this.loggedInWorkflowId = loggedInWorkflowId;
        this.loggedInWorkflowApiKey = loggedInWorkflowApiKey;
        this.guestWorkflowId = guestWorkflowId;
        this.guestWorkflowApiKey = guestWorkflowApiKey;
        this.webhookUrl = webhookUrl;

        log.info("DifyService initialized with baseUrl: {}", this.baseUrl);

        this.webClient = WebClient.builder()
                .baseUrl(this.baseUrl)
                .defaultHeader("Authorization", "Bearer " + this.chatflowApiKey)
                .codecs(configurer -> configurer.defaultCodecs().maxInMemorySize(10 * 1024 * 1024))
                .build();
        this.workflowWebClient = WebClient.builder()
                .baseUrl(this.baseUrl)
                .defaultHeader("Authorization", "Bearer " + this.workflowApiKey)
                .codecs(configurer -> configurer.defaultCodecs().maxInMemorySize(10 * 1024 * 1024))
                .build();
        this.datasetWebClient = WebClient.builder()
                .baseUrl(this.baseUrl)
                .defaultHeader("Authorization", "Bearer " + this.datasetApiKey)
                .codecs(configurer -> configurer.defaultCodecs().maxInMemorySize(10 * 1024 * 1024))
                .build();

        // DifyService initialized
    }

    public void refreshConfig() {
        String newBaseUrl = systemConfigService.getDifyApiUrl();
        this.baseUrl = (newBaseUrl == null || newBaseUrl.trim().isEmpty()) ? "http://localhost/v1" : newBaseUrl;
        this.chatflowApiKey = systemConfigService.getDifyChatflowApiKey();
        this.datasetApiKey = systemConfigService.getDifyDatasetApiKey();
        this.publicKnowledgeBaseId = systemConfigService.getDifyKnowledgeBaseId();
        this.privateKnowledgeBaseId = systemConfigService.getDifyKnowledgePrivateBaseId();
        this.loggedInWorkflowId = systemConfigService.getDifyLoggedInWorkflowId();
        this.guestWorkflowId = systemConfigService.getDifyGuestWorkflowId();
        this.webhookUrl = systemConfigService.getDifyWebhookUrl();

        log.info("DifyService config refreshed, baseUrl: {}", this.baseUrl);

        this.webClient = WebClient.builder()
                .baseUrl(this.baseUrl)
                .defaultHeader("Authorization", "Bearer " + this.chatflowApiKey)
                .codecs(configurer -> configurer.defaultCodecs().maxInMemorySize(10 * 1024 * 1024))
                .build();
        this.datasetWebClient = WebClient.builder()
                .baseUrl(this.baseUrl)
                .defaultHeader("Authorization", "Bearer " + this.datasetApiKey)
                .codecs(configurer -> configurer.defaultCodecs().maxInMemorySize(10 * 1024 * 1024))
                .build();

        // DifyService config refreshed
    }

    @PostConstruct
    public void validateWorkflowType() {
        // 验证并规范化 workflowType
        if (workflowType == null || workflowType.trim().isEmpty()) {
            workflowType = WORKFLOW_TYPE;
        } else {
            workflowType = workflowType.trim().toLowerCase();
            if (!WORKFLOW_TYPE.equals(workflowType) && !CHATFLOW_TYPE.equals(workflowType)) {
                throw new IllegalStateException(
                        String.format(
                                "FEATURE_FLAG_WORKFLOW_TYPE 配置无效: '%s'。有效值为: '%s' 或 '%s'",
                                workflowType, WORKFLOW_TYPE, CHATFLOW_TYPE));
            }
        }
    }

    /**
     * 统一的聊天执行入口
     * 根据 FEATURE_FLAG_WORKFLOW_TYPE 配置自动路由到 workflow 或 chatflow
     * 
     * @param query          用户输入的问题
     * @param userId         用户 ID
     * @param conversationId 会话 ID（用于维持对话上下文）
     * @param isRegistered   用户是否已注册
     * @param sessionId      会话 ID（用于工作流回调）
     * @return 问答结果
     */
    public Mono<Map<String, Object>> executeChat(String query, String userId, String conversationId,
            boolean isRegistered, String sessionId) {

        // 根据配置选择调用方式
        if (CHATFLOW_TYPE.equals(workflowType)) {
            log.info("使用 Chatflow 模式处理请求");
            return executeChatflow(query, userId, conversationId, isRegistered, sessionId);
        } else {
            log.info("使用 Workflow 模式处理请求");
            return executeWorkflow(query, userId, conversationId, isRegistered, sessionId);
        }
    }

    /**
     * 通过ID或用户名查找用户
     * 
     * @param userId 用户ID或用户名
     * @return User对象，如果未找到则返回null
     */
    private User findUserByIdOrUsername(String userId) {
        if (userId == null || userId.isEmpty()) {
            return null;
        }

        // 尝试通过ID查找（如果userId是数字）
        try {
            Long id = Long.parseLong(userId);
            return userRepository.findById(id).orElse(null);
        } catch (NumberFormatException e) {
            // userId不是数字，尝试通过用户名查找
            log.debug("[findUserByIdOrUsername] userId '{}' is not numeric, searching by username", userId);
        }

        // 通过用户名查找
        return userRepository.findByUsername(userId).orElse(null);
    }

    /**
     * 构建用户背景知识
     * 
     * @param userId       用户 ID（用户名）
     * @param isRegistered 用户是否已注册
     * @return 背景知识字符串
     */
    private String buildUserBackground(String userId, boolean isRegistered) {
        try {
            if (!isRegistered) {
                return "游客用户，无历史记录";
            }

            StringBuilder background = new StringBuilder();

            User user = findUserByIdOrUsername(userId);
            if (user == null) {
                log.warn("[buildUserBackground] User not found for userId: {}", userId);
                return "注册用户（用户信息加载失败）";
            }

            background.append("用户画像：");
            if (user.getProfile() != null && !user.getProfile().isEmpty()) {
                background.append(user.getProfile());
            } else {
                background.append("暂无画像信息");
            }

            background.append("\n\n历史订单：");
            try {
                List<Order> orders = orderRepository.findByUserIdOrderByOrderDateDesc(user.getId());
                if (orders == null || orders.isEmpty()) {
                    background.append("暂无订单记录");
                } else {
                    background.append("\n");
                    int count = 1;
                    for (Order order : orders) {
                        if (count > 5) break;
                        background.append(String.format("%d. %s | %s | 金额: %s | 状态: %s | 日期: %s\n",
                            count++,
                            order.getProductName(),
                            order.getProductType() != null ? order.getProductType() : "",
                            order.getAmount() != null ? order.getAmount().toString() : "未知",
                            order.getStatus() != null ? order.getStatus() : "未知",
                            order.getOrderDate() != null ? order.getOrderDate().toString() : "未知"
                        ));
                    }
                }
            } catch (Exception e) {
                log.warn("[buildUserBackground] Failed to load orders for user: {}, error: {}", userId, e.getMessage());
                background.append("订单记录加载失败");
            }

            background.append("\n服务记录：");
            try {
                List<ServiceRecord> records = serviceRecordRepository.findByUserIdOrderByCreatedAtDesc(user.getId());
                if (records == null || records.isEmpty()) {
                    background.append("暂无服务记录");
                } else {
                    background.append("\n");
                    int count = 1;
                    for (ServiceRecord record : records) {
                        if (count > 5) break;
                        String desc = record.getDescription() != null ? record.getDescription() : "";
                        if (desc.length() > 80) desc = desc.substring(0, 80) + "...";
                        background.append(String.format("%d. [%s] %s | 状态: %s\n",
                            count++,
                            record.getServiceType() != null ? record.getServiceType() : "咨询",
                            desc,
                            record.getStatus() != null ? record.getStatus() : "未知"
                        ));
                    }
                }
            } catch (Exception e) {
                log.warn("[buildUserBackground] Failed to load service records for user: {}, error: {}", userId, e.getMessage());
                background.append("服务记录加载失败");
            }

            background.append("\n\n历史咨询记录：");
            try {
                List<ChatMessage> recentMessages = chatMessageRepository
                        .findRecentMessagesByUserId(user.getId(), PageRequest.of(0, 10));

                if (recentMessages == null || recentMessages.isEmpty()) {
                    background.append("暂无历史记录");
                } else {
                    background.append("\n");
                    int count = 1;
                    for (ChatMessage msg : recentMessages) {
                        if (msg.getContent() != null && !msg.getContent().trim().isEmpty()) {
                            String role = "user".equals(msg.getRole()) ? "用户" : "AI";
                            String content = msg.getContent();
                            if (content.length() > 100) {
                                content = content.substring(0, 100) + "...";
                            }
                            background.append(String.format("%d. [%s] %s\n", count++, role, content));
                        }
                    }
                }
            } catch (Exception e) {
                log.warn("[buildUserBackground] Failed to load chat history for user: {}, error: {}", userId,
                        e.getMessage());
                background.append("历史记录加载失败");
            }

            return background.toString();

        } catch (Exception e) {
            log.error("[buildUserBackground] Failed to build user background for user: {}, error: {}", userId,
                    e.getMessage(), e);
            return "注册用户（背景知识构建失败）";
        }
    }

    /**
     * 执行 Workflow 阻塞模式（新方式）
     * 调用 POST /workflows/{workflow_id}/run
     */
    private Mono<Map<String, Object>> executeWorkflow(String query, String userId, String conversationId,
            boolean isRegistered, String sessionId) {

        String targetWorkflowId = isRegistered ? loggedInWorkflowId : guestWorkflowId;
        String targetApiKey = isRegistered ? loggedInWorkflowApiKey : guestWorkflowApiKey;

        Map<String, Object> inputs = new HashMap<>();
        inputs.put("query", query);
        inputs.put("is_registered", String.valueOf(isRegistered));
        inputs.put("session_id", sessionId != null ? sessionId : "");

        String bg = buildUserBackground(userId, isRegistered);
        inputs.put("bg", bg);
        log.info("[Workflow] Background knowledge: {}", bg);

        if (isRegistered) {
            try {
                User user = findUserByIdOrUsername(userId);
                if (user != null && user.getProfile() != null && !user.getProfile().isEmpty()) {
                    inputs.put("user_profile", user.getProfile());
                    ObjectMapper mapper = new ObjectMapper();
                    Map<String, Object> profileMap = mapper.readValue(user.getProfile(), Map.class);
                    inputs.put("user_level", profileMap.getOrDefault("level", "standard"));
                    inputs.put("recent_products", profileMap.getOrDefault("recent_products", List.of()));
                } else {
                    inputs.put("user_profile", "注册用户（暂无画像）");
                    inputs.put("user_level", "standard");
                }
            } catch (Exception e) {
                log.warn("[Workflow] Failed to load user profile for user: {}, error: {}", userId, e.getMessage());
                inputs.put("user_profile", "注册用户（画像加载失败）");
                inputs.put("user_level", "standard");
            }
        } else {
            inputs.put("user_profile", "游客用户");
            inputs.put("user_level", "guest");
        }

        Map<String, Object> request = new HashMap<>();
        request.put("inputs", inputs);
        request.put("user", userId);
        request.put("response_mode", "blocking");

        log.info("========================================");
        log.info("[Workflow] 调用 Workflow 阻塞模式");
        log.info("[Workflow] 用户状态: {}", isRegistered ? "已登录" : "未登录");
        log.info("[Workflow] Workflow ID: {}", targetWorkflowId);
        log.info("[Workflow] URL: {}/workflows/run", baseUrl);
        log.info("[Workflow] API Key: {}",
                targetApiKey != null ? targetApiKey.substring(0, Math.min(10, targetApiKey.length())) + "***"
                        : "null");
        log.debug("[Workflow] Request: {}", request);
        log.info("========================================");

        WebClient targetWebClient = WebClient.builder()
                .baseUrl(this.baseUrl)
                .defaultHeader("Authorization", "Bearer " + targetApiKey)
                .build();

        return targetWebClient.post()
                .uri("/workflows/run")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(request)
                .retrieve()
                .onStatus(status -> !status.is2xxSuccessful(), response -> {
                    return response.bodyToMono(String.class)
                            .flatMap(body -> {
                                log.error("========================================");
                                log.error("[Workflow] 调用失败");
                                log.error("[Workflow] HTTP状态码: {}", response.statusCode());
                                log.error("[Workflow] 错误响应: {}", body);
                                log.error("========================================");
                                return Mono.error(new RuntimeException("Dify workflow failed: " + body));
                            });
                })
                .bodyToMono(new ParameterizedTypeReference<Map<String, Object>>() {
                })
                .doOnSuccess(response -> {
                    log.info("========================================");
                    log.info("[Workflow] 调用成功");
                    printWorkflowResponse(response);
                    log.info("========================================");
                });
    }

    /**
     * 执行 Chatflow 模式聊天
     */
    private Mono<Map<String, Object>> executeChatflow(String query, String userId, String conversationId,
            boolean isRegistered, String sessionId) {
        Map<String, Object> request = new HashMap<>();
        request.put("query", query);
        request.put("inputs", new HashMap<>());
        request.put("user", userId);
        request.put("response_mode", "blocking");

        if (conversationId != null && !conversationId.isEmpty()) {
            request.put("conversation_id", conversationId);
        }

        Map<String, Object> inputs = (Map<String, Object>) request.get("inputs");
        inputs.put("is_registered", isRegistered);
        inputs.put("public_knowledge_base_id", publicKnowledgeBaseId);
        inputs.put("private_knowledge_base_id", privateKnowledgeBaseId);
        if (sessionId != null && !sessionId.isEmpty()) {
            inputs.put("session_id", sessionId);
        }

        String bg = buildUserBackground(userId, isRegistered);
        inputs.put("bg", bg);
        log.info("[Chatflow] Background knowledge: {}", bg);

        if (isRegistered) {
            try {
                User user = findUserByIdOrUsername(userId);
                if (user != null && user.getProfile() != null && !user.getProfile().isEmpty()) {
                    inputs.put("user_profile", user.getProfile());
                    ObjectMapper mapper = new ObjectMapper();
                    Map<String, Object> profileMap = mapper.readValue(user.getProfile(), Map.class);
                    inputs.put("user_level", profileMap.getOrDefault("level", "standard"));
                    inputs.put("recent_products", profileMap.getOrDefault("recent_products", List.of()));
                } else {
                    inputs.put("user_profile", "注册用户（暂无画像）");
                    inputs.put("user_level", "standard");
                }
            } catch (Exception e) {
                log.warn("[Chatflow] Failed to load user profile for user: {}, error: {}", userId, e.getMessage());
                inputs.put("user_profile", "注册用户（画像加载失败）");
                inputs.put("user_level", "standard");
            }
        } else {
            inputs.put("user_profile", "游客用户");
            inputs.put("user_level", "guest");
        }

        log.info("=======================================");
        log.info("Sending chatflow request to: {}/chat-messages", baseUrl);
        log.debug("Request data: {}", request);

        return webClient.post()
                .uri("/chat-messages")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(request)
                .retrieve()
                .onStatus(status -> !status.is2xxSuccessful(), response -> {
                    return response.bodyToMono(String.class)
                            .flatMap(body -> {
                                log.error("========================================");
                                log.error("[Chatflow] Dify Chatflow 调用失败！");
                                log.error("[Chatflow] HTTP状态码: {}", response.statusCode());
                                log.error("[Chatflow] 错误响应: {}", body);

                                // 解析错误信息，提供更详细的日志
                                if (body.contains("Server Unavailable Error") ||
                                        body.contains("Connection refused") ||
                                        body.contains("host.docker.internal")) {
                                    log.error("[Chatflow] 诊断: AI模型服务(Ollama)未启动或无法连接");
                                    log.error("[Chatflow] 请检查:");
                                    log.error("   1. Ollama 是否已启动: ollama serve");
                                    log.error("   2. Dify 模型配置是否正确");
                                    log.error("   3. 端口 11434 是否可访问");
                                } else if (body.contains("invalid_param")) {
                                    log.error("[Chatflow] 诊断: 请求参数错误");
                                }
                                log.error("========================================");
                                return Mono.error(new RuntimeException("Dify chatflow failed: " + body));
                            });
                })
                .bodyToMono(new ParameterizedTypeReference<Map<String, Object>>() {
                })
                .doOnSuccess(response -> {
                    log.info("Chatflow success response: {}", response);
                    log.info("=======================================");
                });
    }

    /**
     * 上传文档到Dify知识库
     * 
     * @param file     文件
     * @param fileName 文件名
     * @param isPublic 是否上传到公开知识库
     * @return 文档ID
     */
    public Mono<String> uploadDocument(File file, String fileName, boolean isPublic) {
        String targetKnowledgeBaseId = isPublic ? publicKnowledgeBaseId : privateKnowledgeBaseId;

        // 构建与界面配置一致的 data 参数
        String data = buildDataConfig();

        // 创建多部分表单数据
        LinkedMultiValueMap<String, Object> multipartData = new LinkedMultiValueMap<>();
        multipartData.add("data", data);
        multipartData.add("file", new FileSystemResource(file));

        return datasetWebClient.post()
                .uri("/datasets/" + targetKnowledgeBaseId + "/document/create-by-file")
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(BodyInserters.fromMultipartData(multipartData))
                .retrieve()
                .onStatus(status -> !status.is2xxSuccessful(), response -> response.bodyToMono(String.class)
                        .flatMap(body -> Mono.error(new RuntimeException("Dify upload failed: " + body))))
                .bodyToMono(Map.class)
                .map(response -> {
                    if (response == null || response.get("document") == null) {
                        return null;
                    }
                    Map<String, Object> document = (Map<String, Object>) response.get("document");
                    return (String) document.get("id");
                });
    }

    /**
     * 上传文档到Dify公开知识库（默认）
     * 
     * @param file     文件
     * @param fileName 文件名
     * @return 文档ID
     */
    public Mono<String> uploadDocument(File file, String fileName) {
        return uploadDocument(file, fileName, true);
    }

    public Mono<String> uploadDocumentToKnowledgeBase(File file, String fileName, String knowledgeBaseId) {
        log.info("上传文档到指定知识库: {}, 文件名: {}", knowledgeBaseId, fileName);

        String data = buildDataConfigWithName(fileName);

        LinkedMultiValueMap<String, Object> multipartData = new LinkedMultiValueMap<>();
        multipartData.add("data", data);
        multipartData.add("file", new FileSystemResource(file));

        return datasetWebClient.post()
                .uri("/datasets/" + knowledgeBaseId + "/document/create-by-file")
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(BodyInserters.fromMultipartData(multipartData))
                .retrieve()
                .onStatus(status -> !status.is2xxSuccessful(), response -> response.bodyToMono(String.class)
                        .flatMap(body -> Mono.error(new RuntimeException("Dify upload failed: " + body))))
                .bodyToMono(Map.class)
                .map(response -> {
                    if (response == null || response.get("document") == null) {
                        return null;
                    }
                    Map<String, Object> document = (Map<String, Object>) response.get("document");
                    return (String) document.get("id");
                });
    }

    private String buildDataConfigWithName(String documentName) {
        try {
            ObjectMapper mapper = new ObjectMapper();
            Map<String, Object> config = new HashMap<>();

            config.put("name", documentName);
            config.put("indexing_technique", "high_quality");
            config.put("doc_form", "hierarchical_model");

            Map<String, Object> processRule = new HashMap<>();
            processRule.put("mode", "hierarchical");

            Map<String, Object> rules = new HashMap<>();

            Map<String, Object> segmentation = new HashMap<>();
            segmentation.put("separator", "&&&&");
            segmentation.put("max_tokens", 1000);
            rules.put("segmentation", segmentation);

            rules.put("parent_mode", "paragraph");

            Map<String, Object> subchunkSegmentation = new HashMap<>();
            subchunkSegmentation.put("separator", "###");
            subchunkSegmentation.put("max_tokens", 512);
            subchunkSegmentation.put("overlap", 50);
            rules.put("subchunk_segmentation", subchunkSegmentation);

            java.util.List<Map<String, Object>> preProcessingRules = new java.util.ArrayList<>();

            Map<String, Object> removeExtraSpaces = new HashMap<>();
            removeExtraSpaces.put("id", "remove_extra_spaces");
            removeExtraSpaces.put("enabled", true);
            preProcessingRules.add(removeExtraSpaces);

            Map<String, Object> removeUrlsEmails = new HashMap<>();
            removeUrlsEmails.put("id", "remove_urls_emails");
            removeUrlsEmails.put("enabled", false);
            preProcessingRules.add(removeUrlsEmails);

            rules.put("pre_processing_rules", preProcessingRules);

            processRule.put("rules", rules);
            config.put("process_rule", processRule);

            Map<String, Object> summarySetting = new HashMap<>();
            summarySetting.put("enable", false);
            config.put("summary_index_setting", summarySetting);

            return mapper.writeValueAsString(config);

        } catch (Exception e) {
            log.error("构建父子分段配置失败", e);
            return "{\"name\":\"" + documentName + "\",\"indexing_technique\":\"high_quality\",\"doc_form\":\"hierarchical_model\",\"process_rule\":{\"mode\":\"hierarchical\"}}";
        }
    }

    /**
     * 构建与 Dify 界面配置匹配的 data JSON - 父子分段模式
     */
    private String buildDataConfig() {
        try {
            ObjectMapper mapper = new ObjectMapper();
            Map<String, Object> config = new HashMap<>();

            config.put("indexing_technique", "high_quality");
            config.put("doc_form", "hierarchical_model");

            Map<String, Object> processRule = new HashMap<>();
            processRule.put("mode", "hierarchical");

            Map<String, Object> rules = new HashMap<>();

            Map<String, Object> segmentation = new HashMap<>();
            segmentation.put("separator", "&&&&");
            segmentation.put("max_tokens", 1000);
            rules.put("segmentation", segmentation);

            rules.put("parent_mode", "paragraph");

            Map<String, Object> subchunkSegmentation = new HashMap<>();
            subchunkSegmentation.put("separator", "###");
            subchunkSegmentation.put("max_tokens", 512);
            subchunkSegmentation.put("overlap", 50);
            rules.put("subchunk_segmentation", subchunkSegmentation);

            java.util.List<Map<String, Object>> preProcessingRules = new java.util.ArrayList<>();

            Map<String, Object> removeExtraSpaces = new HashMap<>();
            removeExtraSpaces.put("id", "remove_extra_spaces");
            removeExtraSpaces.put("enabled", true);
            preProcessingRules.add(removeExtraSpaces);

            Map<String, Object> removeUrlsEmails = new HashMap<>();
            removeUrlsEmails.put("id", "remove_urls_emails");
            removeUrlsEmails.put("enabled", false);
            preProcessingRules.add(removeUrlsEmails);

            rules.put("pre_processing_rules", preProcessingRules);

            processRule.put("rules", rules);
            config.put("process_rule", processRule);

            Map<String, Object> summarySetting = new HashMap<>();
            summarySetting.put("enable", false);
            config.put("summary_index_setting", summarySetting);

            return mapper.writeValueAsString(config);

        } catch (Exception e) {
            log.error("构建父子分段配置失败", e);
            return "{\"indexing_technique\":\"high_quality\",\"doc_form\":\"hierarchical_model\",\"process_rule\":{\"mode\":\"hierarchical\"}}";
        }
    }

    /**
     * 删除 Dify 知识库中的文档
     * 
     * @param documentId 文档 ID
     * @param isPublic   是否从公开知识库删除
     * @return 是否成功
     */
    public Mono<Boolean> deleteDocument(String documentId, boolean isPublic) {
        String targetKnowledgeBaseId = isPublic ? publicKnowledgeBaseId : privateKnowledgeBaseId;
        return deleteDocumentByKnowledgeBaseId(documentId, targetKnowledgeBaseId);
    }

    /**
     * 根据知识库 ID 删除 Dify 知识库中的文档
     * 
     * @param documentId      文档 ID
     * @param knowledgeBaseId 知识库 ID
     * @return 是否成功
     */
    public Mono<Boolean> deleteDocumentByKnowledgeBaseId(String documentId, String knowledgeBaseId) {
        log.info("Calling Dify API: DELETE /datasets/{}/documents/{}", knowledgeBaseId, documentId);
        return datasetWebClient.delete()
                .uri("/datasets/" + knowledgeBaseId + "/documents/" + documentId)
                .retrieve()
                .onStatus(status -> !status.is2xxSuccessful(), response -> {
                    return response.bodyToMono(String.class)
                            .flatMap(body -> {
                                log.error("Dify API error response: {}", body);
                                return Mono.error(new RuntimeException("Dify delete failed: " + body));
                            });
                })
                .bodyToMono(Void.class)
                .thenReturn(true)
                .onErrorReturn(false);
    }

    /**
     * 删除 Dify 公开知识库中的文档（默认）
     * 
     * @param documentId 文档 ID
     * @return 是否成功
     */
    public Mono<Boolean> deleteDocument(String documentId) {
        return deleteDocument(documentId, true);
    }

    /**
     * 列出 Dify 知识库中的文档
     * 
     * @param isPublic 是否列出公开知识库
     * @return 文档列表
     */
    public Mono<Map<String, Object>> listDocuments(boolean isPublic) {
        String targetKnowledgeBaseId = isPublic ? publicKnowledgeBaseId : privateKnowledgeBaseId;
        log.info("Calling Dify API: GET /datasets/{}/documents", targetKnowledgeBaseId);
        return listDocumentsByKnowledgeBaseId(targetKnowledgeBaseId);
    }

    /**
     * 根据知识库 ID 列出 Dify 知识库中的文档
     * 
     * @param knowledgeBaseId 知识库 ID
     * @return 文档列表
     */
    public Mono<Map<String, Object>> listDocumentsByKnowledgeBaseId(String knowledgeBaseId) {
        log.info("Calling Dify API: GET /datasets/{}/documents", knowledgeBaseId);
        return datasetWebClient.get()
                .uri("/datasets/" + knowledgeBaseId + "/documents")
                .retrieve()
                .onStatus(status -> !status.is2xxSuccessful(), response -> {
                    return response.bodyToMono(String.class)
                            .flatMap(body -> {
                                log.error("Dify API error response: {}", body);
                                return Mono.error(new RuntimeException("Dify list failed: " + body));
                            });
                })
                .bodyToMono(new ParameterizedTypeReference<Map<String, Object>>() {
                })
                .doOnSuccess(response -> {
                    log.info("Dify API response: {}", response);
                });
    }

    /**
     * 列出 Dify 公开知识库中的文档（默认）
     * 
     * @return 文档列表
     */
    public Mono<Map<String, Object>> listDocuments() {
        return listDocuments(true);
    }

    /**
     * 获取 Dify 知识库列表
     * 
     * @return 知识库列表
     */
    public Mono<Map<String, Object>> listKnowledgeBases() {
        return datasetWebClient.get()
                .uri("/datasets")
                .retrieve()
                .onStatus(status -> !status.is2xxSuccessful(), response -> {
                    return response.bodyToMono(String.class)
                            .flatMap(body -> {
                                log.error("Failed to list knowledge bases: {}", body);
                                return Mono.error(new RuntimeException("Failed to list knowledge bases: " + body));
                            });
                })
                .bodyToMono(new ParameterizedTypeReference<Map<String, Object>>() {
                })
                .doOnSuccess(response -> {
                    log.info("Successfully retrieved knowledge bases list");
                });
    }

    /**
     * 获取 Dify 文档详情
     * 
     * @param documentId 文档 ID
     * @param isPublic   是否从公开知识库获取
     * @return 文档详情
     */
    public Mono<Map<String, Object>> getDocumentDetail(String documentId, boolean isPublic) {
        String targetKnowledgeBaseId = isPublic ? publicKnowledgeBaseId : privateKnowledgeBaseId;
        return getDocumentDetailByKnowledgeBaseId(documentId, targetKnowledgeBaseId);
    }

    /**
     * 根据知识库 ID 获取 Dify 文档详情
     * 
     * @param documentId      文档 ID
     * @param knowledgeBaseId 知识库 ID
     * @return 文档详情
     */
    public Mono<Map<String, Object>> getDocumentDetailByKnowledgeBaseId(String documentId, String knowledgeBaseId) {
        log.info("Calling Dify API: GET /datasets/{}/documents/{}", knowledgeBaseId, documentId);
        return datasetWebClient.get()
                .uri("/datasets/" + knowledgeBaseId + "/documents/" + documentId)
                .retrieve()
                .onStatus(status -> !status.is2xxSuccessful(), response -> {
                    return response.bodyToMono(String.class)
                            .flatMap(body -> {
                                log.error("Failed to get document detail: {}", body);
                                return Mono.error(new RuntimeException("Failed to get document detail: " + body));
                            });
                })
                .bodyToMono(new ParameterizedTypeReference<Map<String, Object>>() {
                })
                .doOnSuccess(response -> {
                    log.info("Successfully retrieved document detail: {}", documentId);
                });
    }

    /**
     * 获取 Dify 文档详情（默认从公开知识库）
     * 
     * @param documentId 文档 ID
     * @return 文档详情
     */
    public Mono<Map<String, Object>> getDocumentDetail(String documentId) {
        return getDocumentDetail(documentId, true);
    }

    /**
     * 获取文档索引状态
     * 
     * @param documentId      文档 ID
     * @param knowledgeBaseId 知识库 ID
     * @return 索引状态
     */
    public Mono<Map<String, Object>> getDocumentIndexingStatus(String documentId, String knowledgeBaseId) {
        log.info("Calling Dify API: GET /datasets/{}/documents/{}/indexing-status", knowledgeBaseId, documentId);
        return datasetWebClient.get()
                .uri("/datasets/" + knowledgeBaseId + "/documents/" + documentId + "/indexing-status")
                .retrieve()
                .onStatus(status -> !status.is2xxSuccessful(), response -> {
                    return response.bodyToMono(String.class)
                            .flatMap(body -> {
                                log.error("Failed to get document indexing status: {}", body);
                                return Mono.error(new RuntimeException("Failed to get document indexing status: " + body));
                            });
                })
                .bodyToMono(new ParameterizedTypeReference<Map<String, Object>>() {
                })
                .doOnSuccess(response -> {
                    log.info("Successfully retrieved indexing status for document: {}", documentId);
                });
    }

    /**
     * 重新处理文档
     * 
     * @param documentId      文档 ID
     * @param knowledgeBaseId 知识库 ID
     * @return 是否成功
     */
    public Mono<Boolean> reprocessDocument(String documentId, String knowledgeBaseId) {
        log.info("Calling Dify API: POST /datasets/{}/documents/{}/reprocess", knowledgeBaseId, documentId);
        return datasetWebClient.post()
                .uri("/datasets/" + knowledgeBaseId + "/documents/" + documentId + "/reprocess")
                .retrieve()
                .onStatus(status -> !status.is2xxSuccessful(), response -> {
                    return response.bodyToMono(String.class)
                            .flatMap(body -> {
                                log.error("Failed to reprocess document: {}", body);
                                return Mono.error(new RuntimeException("Failed to reprocess document: " + body));
                            });
                })
                .bodyToMono(Void.class)
                .thenReturn(true)
                .onErrorReturn(false);
    }

    @Value("${dify.chunking.max_tokens:1024}")
    private int chunkMaxTokens;

    @Value("${dify.chunking.overlap:50}")
    private int chunkOverlap;

    /**
     * 调用 Dify Workflow 进行问答
     * 
     * @param query        用户输入的问题
     * @param userId       用户 ID
     * @param isRegistered 用户是否已注册
     * @return 问答结果
     */
    public Mono<Map<String, Object>> workflow(String query, String userId, boolean isRegistered) {
        return workflow(query, userId, null, isRegistered);
    }

    /**
     * 调用 Dify Workflow 进行问答（带会话 ID）
     * 
     * @param query          用户输入的问题
     * @param userId         用户 ID
     * @param conversationId 会话 ID（用于维持对话上下文）
     * @param isRegistered   用户是否已注册
     * @return 问答结果
     */
    public Mono<Map<String, Object>> workflow(String query, String userId, String conversationId,
            boolean isRegistered) {
        return executeWorkflow(query, userId, conversationId, isRegistered, null);
    }

    /**
     * 调用 Dify Workflow 进行问答（带会话 ID 和 sessionId）
     * 
     * @param query          用户输入的问题
     * @param userId         用户 ID
     * @param conversationId 会话 ID（用于维持对话上下文）
     * @param isRegistered   用户是否已注册
     * @param sessionId      会话 ID（用于工作流回调）
     * @return 问答结果
     */
    public Mono<Map<String, Object>> workflow(String query, String userId, String conversationId,
            boolean isRegistered, String sessionId) {
        return executeWorkflow(query, userId, conversationId, isRegistered, sessionId);
    }

    /**
     * 调用 Dify Workflow 进行问答（默认，未注册用户）
     * 
     * @param query  用户输入的问题
     * @param userId 用户 ID
     * @return 问答结果
     */
    public Mono<Map<String, Object>> workflow(String query, String userId) {
        return workflow(query, userId, false);
    }

    /**
     * 调用 Dify Chatflow 进行问答（默认，未注册用户）
     * 
     * @param query  用户输入的问题
     * @param userId 用户 ID
     * @return 问答结果
     */
    public Mono<Map<String, Object>> chatflow(String query, String userId) {
        return executeChatflow(query, userId, null, false, null);
    }

    /**
     * 调用 Dify Chatflow 进行问答（带会话 ID，默认未注册用户）
     * 
     * @param query          用户输入的问题
     * @param userId         用户 ID
     * @param conversationId 会话 ID（用于维持对话上下文）
     * @return 问答结果
     */
    public Mono<Map<String, Object>> chatflow(String query, String userId, String conversationId) {
        return executeChatflow(query, userId, conversationId, false, null);
    }

    /**
     * 调用 Dify Chatflow 进行问答
     * 
     * @param query        用户输入的问题
     * @param userId       用户 ID
     * @param isRegistered 用户是否已注册
     * @return 问答结果
     */
    public Mono<Map<String, Object>> chatflow(String query, String userId, boolean isRegistered) {
        return executeChatflow(query, userId, null, isRegistered, null);
    }

    /**
     * 调用 Dify Chatflow 进行问答（带会话 ID）
     * 
     * @param query          用户输入的问题
     * @param userId         用户 ID
     * @param conversationId 会话 ID（用于维持对话上下文）
     * @param isRegistered   用户是否已注册
     * @return 问答结果
     */
    public Mono<Map<String, Object>> chatflow(String query, String userId, String conversationId,
            boolean isRegistered) {
        return executeChatflow(query, userId, conversationId, isRegistered, null);
    }

    /**
     * 与Dify进行聊天（传统方式，不区分 workflow/chatflow）
     * 
     * @param query  问题
     * @param userId 用户ID
     * @return 聊天结果
     */
    public Mono<Map<String, Object>> chat(String query, String userId) {
        Map<String, Object> request = new HashMap<>();
        request.put("query", query);
        request.put("user", userId);
        request.put("stream", false);

        return webClient.post()
                .uri("/chat/completions")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(request)
                .retrieve()
                .onStatus(status -> !status.is2xxSuccessful(), response -> {
                    return response.bodyToMono(String.class)
                            .flatMap(body -> {
                                return Mono.error(new RuntimeException("Dify chat failed: " + body));
                            });
                })
                .bodyToMono(new ParameterizedTypeReference<Map<String, Object>>() {
                });
    }

    /**
     * 发送 Webhook 请求
     * 
     * @param payload Webhook payload
     * @param isDebug 是否使用调试 URL
     * @return Webhook 响应
     */
    public Mono<Map<String, Object>> sendWebhook(Map<String, Object> payload, boolean isDebug) {
        String targetUrl = isDebug ? webhookDebugUrl : webhookUrl;

        return webhookWebClient.post()
                .uri(targetUrl)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(payload)
                .retrieve()
                .onStatus(status -> !status.is2xxSuccessful(), response -> response.bodyToMono(String.class)
                        .flatMap(body -> Mono.error(new RuntimeException("Webhook failed: " + body))))
                .bodyToMono(new ParameterizedTypeReference<Map<String, Object>>() {
                });
    }

    /**
     * 发送 Webhook 请求（默认使用生产 URL）
     * 
     * @param payload Webhook payload
     * @return Webhook 响应
     */
    public Mono<Map<String, Object>> sendWebhook(Map<String, Object> payload) {
        return sendWebhook(payload, false);
    }

    /**
     * 构建 Webhook payload
     * 
     * @param query         用户查询
     * @param answer        AI 回答
     * @param userId        用户 ID
     * @param isRegistered  是否注册用户
     * @param knowledgeBase 使用的知识库
     * @return Webhook payload
     */
    public Map<String, Object> buildWebhookPayload(String query, String answer, String userId, boolean isRegistered,
            String knowledgeBase) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("query", query);
        payload.put("answer", answer);
        payload.put("user_id", userId);
        payload.put("is_registered", isRegistered);
        payload.put("knowledge_base", knowledgeBase);
        payload.put("timestamp", System.currentTimeMillis());
        return payload;
    }

    /**
     * 获取当前工作流类型
     * 
     * @return workflow 或 chatflow
     */
    public String getWorkflowType() {
        return workflowType;
    }

    /**
     * 统一的流式聊天执行入口
     * 根据 FEATURE_FLAG_WORKFLOW_TYPE 配置自动路由到 workflow 或 chatflow
     * 
     * @param query          用户输入的问题
     * @param userId         用户 ID
     * @param conversationId 会话 ID（用于维持对话上下文）
     * @param isRegistered   用户是否已注册
     * @param sessionId      会话 ID（用于工作流回调）
     * @return 流式问答结果 (Flux SSE 事件)
     */
    public Flux<Map<String, Object>> executeChatStreaming(String query, String userId, String conversationId,
            boolean isRegistered, String sessionId) {

        // 检查流式输出是否启用
        if (!streamingConfig.isStreamingEnabled()) {
            return executeChat(query, userId, conversationId, isRegistered, sessionId)
                    .flatMapMany(response -> {
                        Map<String, Object> event = new HashMap<>();
                        event.put("event", "message");
                        event.put("message_id", response.get("message_id"));
                        event.put("conversation_id", response.get("conversation_id"));
                        event.put("answer", response.get("answer"));
                        event.put("sequence", 0);
                        event.put("is_end", true);
                        return Flux.just(event);
                    });
        }

        // 根据配置选择调用方式
        if (CHATFLOW_TYPE.equals(workflowType)) {
            return executeChatflowStreaming(query, userId, conversationId, isRegistered, sessionId);
        } else {
            return executeChat(query, userId, conversationId, isRegistered, sessionId)
                    .flatMapMany(response -> {
                        Map<String, Object> event = new HashMap<>();
                        event.put("event", "message");
                        event.put("message_id", response.get("message_id"));
                        event.put("conversation_id", response.get("conversation_id"));
                        event.put("answer", response.get("answer"));
                        event.put("sequence", 0);
                        event.put("is_end", true);
                        return Flux.just(event);
                    });
        }
    }

    /**
     * 执行 Chatflow 流式模式聊天
     */
    private Flux<Map<String, Object>> executeChatflowStreaming(String query, String userId, String conversationId,
            boolean isRegistered, String sessionId) {

        Map<String, Object> request = createStreamingRequest(query, userId, conversationId, isRegistered, sessionId);
        Instant startTime = Instant.now();
        String requestId = userId + "_" + startTime.toEpochMilli();

        AtomicLong sequenceCounter = new AtomicLong(0);
        AtomicReference<String> messageIdRef = new AtomicReference<>();
        AtomicReference<String> conversationIdRef = new AtomicReference<>();

        return webClient.post()
                .uri("/chat-messages")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(request)
                .retrieve()
                .onStatus(status -> !status.is2xxSuccessful(), response -> response.bodyToMono(String.class)
                        .flatMap(body -> {
                            streamingEventLogger.logError(requestId, userId, "HTTP_ERROR", body);
                            return Mono.error(new RuntimeException("Dify streaming chatflow failed: " + body));
                        }))
                .bodyToFlux(String.class)
                .doOnSubscribe(subscription -> {
                    streamingEventLogger.logConnectionEstablished(requestId, userId);
                })
                .flatMap(sseEvent -> {
                    try {
                        Map<String, Object> eventData = parseSseEvent(sseEvent);
                        if (eventData == null) {
                            return Flux.empty();
                        }

                        if (eventData.containsKey("message_id") && messageIdRef.get() == null) {
                            messageIdRef.set((String) eventData.get("message_id"));
                        }
                        if (eventData.containsKey("conversation_id") && conversationIdRef.get() == null) {
                            conversationIdRef.set((String) eventData.get("conversation_id"));
                        }

                        long sequence = sequenceCounter.getAndIncrement();
                        eventData.put("sequence", sequence);

                        String event = (String) eventData.get("event");
                        boolean isEnd = "message_end".equals(event) || "error".equals(event);
                        eventData.put("is_end", isEnd);

                        // 在 message_end 事件中提取置信度和引用信息
                        if ("message_end".equals(event)) {
                            // 提取 retriever_resources
                            List<Map<String, Object>> resources = extractRetrieverResources(eventData);
                            if (resources != null && !resources.isEmpty()) {
                                eventData.put("sources", resources);
                                log.info("[Streaming] Extracted {} sources from message_end event", resources.size());
                            }
                            
                            // 提取或计算置信度
                            Double confidence = extractConfidenceFromEvent(eventData);
                            if (confidence != null) {
                                eventData.put("confidence", confidence);
                                log.info("[Streaming] Extracted confidence: {} from message_end event", confidence);
                            }
                        }

                        String answer = (String) eventData.getOrDefault("answer", "");
                        streamingEventLogger.logDataTransmitted(requestId, userId, sequence, answer.length());

                        if (isEnd) {
                            long timeToFirstByte = Duration.between(startTime, Instant.now()).toMillis();
                            streamingEventLogger.logPerformanceMetrics(requestId, userId, timeToFirstByte,
                                    timeToFirstByte);
                        }

                        return Flux.just(eventData);
                    } catch (Exception e) {
                        streamingEventLogger.logError(requestId, userId, "PARSE_ERROR", e.getMessage());
                        return Flux.error(e);
                    }
                })
                .timeout(Duration.ofSeconds(streamingConfig.getStreamingTimeout()))
                .onErrorResume(error -> {
                    streamingEventLogger.logError(requestId, userId, "STREAM_ERROR", error.getMessage());
                    return streamingErrorHandler.handleError(error, requestId);
                })
                .doOnComplete(() -> {
                    long totalDuration = Duration.between(startTime, Instant.now()).toMillis();
                    streamingEventLogger.logPerformanceMetrics(requestId, userId, totalDuration, totalDuration);
                });
    }

    /**
     * 创建流式请求体
     */
    private Map<String, Object> createStreamingRequest(String query, String userId, String conversationId,
            boolean isRegistered, String sessionId) {
        Map<String, Object> request = new HashMap<>();
        request.put("query", query);
        request.put("inputs", new HashMap<>());
        request.put("user", userId);
        request.put("response_mode", "streaming");

        if (conversationId != null && !conversationId.isEmpty()) {
            request.put("conversation_id", conversationId);
        }

        Map<String, Object> inputs = (Map<String, Object>) request.get("inputs");
        inputs.put("is_registered", isRegistered);
        inputs.put("public_knowledge_base_id", publicKnowledgeBaseId);
        inputs.put("private_knowledge_base_id", privateKnowledgeBaseId);
        if (sessionId != null && !sessionId.isEmpty()) {
            inputs.put("session_id", sessionId);
        }

        String bg = buildUserBackground(userId, isRegistered);
        inputs.put("bg", bg);
        log.info("[ChatflowStreaming] Background knowledge: {}", bg);

        if (isRegistered) {
            try {
                User user = findUserByIdOrUsername(userId);
                if (user != null && user.getProfile() != null && !user.getProfile().isEmpty()) {
                    inputs.put("user_profile", user.getProfile());
                    ObjectMapper mapper = new ObjectMapper();
                    Map<String, Object> profileMap = mapper.readValue(user.getProfile(), Map.class);
                    inputs.put("user_level", profileMap.getOrDefault("level", "standard"));
                    inputs.put("recent_products", profileMap.getOrDefault("recent_products", List.of()));
                } else {
                    inputs.put("user_profile", "注册用户（暂无画像）");
                    inputs.put("user_level", "standard");
                }
            } catch (Exception e) {
                log.warn("[ChatflowStreaming] Failed to load user profile for user: {}, error: {}", userId, e.getMessage());
                inputs.put("user_profile", "注册用户（画像加载失败）");
                inputs.put("user_level", "standard");
            }
        } else {
            inputs.put("user_profile", "游客用户");
            inputs.put("user_level", "guest");
        }

        return request;
    }

    /**
     * 解析 SSE 事件
     */
    private Map<String, Object> parseSseEvent(String sseEvent) {
        if (sseEvent == null || sseEvent.trim().isEmpty()) {
            return null;
        }

        // SSE 事件格式: data: {...}
        String dataPrefix = "data: ";
        if (sseEvent.startsWith(dataPrefix)) {
            String jsonData = sseEvent.substring(dataPrefix.length());
            try {
                ObjectMapper mapper = new ObjectMapper();
                return mapper.readValue(jsonData, Map.class);
            } catch (Exception e) {
                return null;
            }
        }

        return null;
    }

    /**
     * 执行 Workflow 阻塞模式（用于测试指定 Workflow）
     * 调用 POST /workflows/run 端点
     * 
     * @param query      用户输入
     * @param userId     用户ID
     * @param workflowId Workflow ID
     * @return 完整响应结果
     */
    public Mono<Map<String, Object>> executeWorkflowBlocking(String query, String userId, String workflowId) {
        Map<String, Object> inputs = new HashMap<>();
        inputs.put("query", query);

        Map<String, Object> request = new HashMap<>();
        request.put("inputs", inputs);
        request.put("user", userId);
        request.put("response_mode", "blocking");

        log.info("========================================");
        log.info("[TEST] Testing Workflow blocking mode");
        log.info("[TEST] URL: {}/workflows/{}/run", baseUrl, workflowId);
        log.info("[TEST] Using Workflow API Key: {}",
                workflowApiKey != null ? workflowApiKey.substring(0, Math.min(10, workflowApiKey.length())) + "***"
                        : "null");
        log.debug("[TEST] Request: {}", request);
        log.info("========================================");

        return workflowWebClient.post()
                .uri("/workflows/" + workflowId + "/run")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(request)
                .retrieve()
                .onStatus(status -> !status.is2xxSuccessful(), response -> {
                    return response.bodyToMono(String.class)
                            .flatMap(body -> {
                                log.error("========================================");
                                log.error("[TEST] Workflow call failed");
                                log.error("[TEST] HTTP Status: {}", response.statusCode());
                                log.error("[TEST] Error Response: {}", body);
                                log.error("========================================");
                                return Mono.error(new RuntimeException("Workflow failed: " + body));
                            });
                })
                .bodyToMono(new ParameterizedTypeReference<Map<String, Object>>() {
                })
                .doOnSuccess(response -> {
                    log.info("========================================");
                    log.info("[TEST] Workflow call successful");
                    log.info("[TEST] Response structure:");
                    printWorkflowResponse(response);
                    log.info("========================================");
                });
    }

    /**
     * 提取知识库引用信息
     * 
     * @param chatResponse Dify响应
     * @return 引用信息列表
     */
    public List<Map<String, Object>> extractRetrieverResources(Map<String, Object> chatResponse) {
        List<Map<String, Object>> resources = new ArrayList<>();
        
        try {
            // 从 Chatflow 响应中提取
            Object retrieverResources = chatResponse.get("retriever_resources");
            if (retrieverResources instanceof List) {
                List<Map<String, Object>> resourcesList = (List<Map<String, Object>>) retrieverResources;
                for (Map<String, Object> res : resourcesList) {
                    Map<String, Object> source = new HashMap<>();
                    source.put("document_name", res.getOrDefault("document_name", res.getOrDefault("title", "未知文档")));
                    source.put("content", res.getOrDefault("content", ""));
                    source.put("score", res.getOrDefault("score", 0.0));
                    source.put("document_id", res.getOrDefault("document_id", ""));
                    source.put("data_source_type", res.getOrDefault("data_source_type", ""));
                    resources.add(source);
                }
                log.info("[extractRetrieverResources] Extracted {} resources from Chatflow response", resources.size());
                return resources;
            }
            
            // 从 Workflow 响应的 data 中提取
            if (chatResponse.containsKey("data")) {
                Object dataObj = chatResponse.get("data");
                
                if (dataObj instanceof Map) {
                    Map<String, Object> dataMap = (Map<String, Object>) dataObj;
                    
                    // 先尝试从 data.retriever_resources 提取
                    Object dataRetrieverResources = dataMap.get("retriever_resources");
                    
                    if (dataRetrieverResources instanceof List) {
                        List<Map<String, Object>> resourcesList = (List<Map<String, Object>>) dataRetrieverResources;
                        for (Map<String, Object> res : resourcesList) {
                            Map<String, Object> source = new HashMap<>();
                            source.put("document_name", res.getOrDefault("document_name", res.getOrDefault("title", "未知文档")));
                            source.put("content", res.getOrDefault("content", ""));
                            source.put("score", res.getOrDefault("score", 0.0));
                            source.put("document_id", res.getOrDefault("document_id", ""));
                            source.put("data_source_type", res.getOrDefault("data_source_type", ""));
                            resources.add(source);
                        }
                        log.info("[extractRetrieverResources] Extracted {} resources from Workflow response", resources.size());
                        return resources;
                    }
                    
                    // 尝试从 data.outputs.result 提取
                    if (dataMap.containsKey("outputs")) {
                        Object outputsObj = dataMap.get("outputs");
                        if (outputsObj instanceof Map) {
                            Map<String, Object> outputs = (Map<String, Object>) outputsObj;
                            Object resultObj = outputs.get("result");
                            if (resultObj instanceof List) {
                                List<Map<String, Object>> resultList = (List<Map<String, Object>>) resultObj;
                                for (Map<String, Object> res : resultList) {
                                    Map<String, Object> source = new HashMap<>();
                                    source.put("document_name", res.getOrDefault("document_name", res.getOrDefault("title", "未知文档")));
                                    source.put("content", res.getOrDefault("content", ""));
                                    
                                    // 从 metadata 中提取 score
                                    Object metadataObj = res.get("metadata");
                                    if (metadataObj instanceof Map) {
                                        Map<String, Object> metadata = (Map<String, Object>) metadataObj;
                                        Object scoreObj = metadata.get("score");
                                        source.put("score", scoreObj instanceof Number ? ((Number) scoreObj).doubleValue() : 0.0);
                                    } else {
                                        source.put("score", 0.0);
                                    }
                                    
                                    source.put("document_id", res.getOrDefault("document_id", ""));
                                    source.put("data_source_type", res.getOrDefault("data_source_type", ""));
                                    resources.add(source);
                                }
                                log.info("[extractRetrieverResources] Extracted {} resources from outputs.result", resources.size());
                                return resources;
                            }
                        }
                    }
                }
            }
            
            // 从 metadata 中提取（流式输出的 message_end 事件）
            if (chatResponse.containsKey("metadata")) {
                Object metadataObj = chatResponse.get("metadata");
                if (metadataObj instanceof Map) {
                    Map<String, Object> metadata = (Map<String, Object>) metadataObj;
                    Object metadataRetrieverResources = metadata.get("retriever_resources");
                    if (metadataRetrieverResources instanceof List) {
                        List<Map<String, Object>> resourcesList = (List<Map<String, Object>>) metadataRetrieverResources;
                        for (Map<String, Object> res : resourcesList) {
                            Map<String, Object> source = new HashMap<>();
                            source.put("document_name", res.getOrDefault("document_name", res.getOrDefault("title", "未知文档")));
                            source.put("content", res.getOrDefault("content", ""));
                            source.put("score", res.getOrDefault("score", 0.0));
                            source.put("document_id", res.getOrDefault("document_id", ""));
                            source.put("data_source_type", res.getOrDefault("data_source_type", ""));
                            resources.add(source);
                        }
                        log.info("[extractRetrieverResources] Extracted {} resources from metadata", resources.size());
                        return resources;
                    }
                }
            }
            
            log.debug("[extractRetrieverResources] No retriever_resources found in response");
        } catch (Exception e) {
            log.warn("[extractRetrieverResources] Failed to extract retriever_resources: {}", e.getMessage());
        }
        
        return resources;
    }

    /**
     * 从事件中提取置信度
     * 
     * @param eventData 事件数据
     * @return 置信度值
     */
    private Double extractConfidenceFromEvent(Map<String, Object> eventData) {
        try {
            // 直接从事件中获取 confidence
            Object confidence = eventData.get("confidence");
            if (confidence instanceof Number) {
                return ((Number) confidence).doubleValue();
            }
            
            // 从 metadata 中获取
            if (eventData.containsKey("metadata")) {
                Object metadataObj = eventData.get("metadata");
                if (metadataObj instanceof Map) {
                    Map<String, Object> metadata = (Map<String, Object>) metadataObj;
                    Object metadataConfidence = metadata.get("confidence");
                    if (metadataConfidence instanceof Number) {
                        return ((Number) metadataConfidence).doubleValue();
                    }
                    
                    // 从 retriever_resources 的 score 计算
                    Object retrieverResources = metadata.get("retriever_resources");
                    if (retrieverResources instanceof List) {
                        List<Map<String, Object>> resources = (List<Map<String, Object>>) retrieverResources;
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
                            return totalScore / count;
                        }
                    }
                }
            }
            
            // 从 retriever_resources 的 score 计算
            List<Map<String, Object>> resources = extractRetrieverResources(eventData);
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
                    return totalScore / count;
                }
            }
        } catch (Exception e) {
            log.warn("[extractConfidenceFromEvent] Failed to extract confidence: {}", e.getMessage());
        }
        return null;
    }

    /**
     * Print Workflow response structure
     */
    private void printWorkflowResponse(Map<String, Object> response) {
        log.debug("");
        log.debug("[RESPONSE] Top-level fields:");
        response.forEach((key, value) -> {
            if (value == null) {
                log.debug("  - {}: null", key);
            } else if (value instanceof Map) {
                log.debug("  - {}: {...} (object)", key);
            } else if (value instanceof List) {
                log.debug("  - {}: [...] (array, size={})", key, ((List<?>) value).size());
            } else {
                String strValue = value.toString();
                if (strValue.length() > 100) {
                    log.debug("  - {}: {}...", key, strValue.substring(0, 100));
                } else {
                    log.debug("  - {}: {}", key, strValue);
                }
            }
        });

        // Print data object details
        if (response.containsKey("data")) {
            Object dataObj = response.get("data");
            if (dataObj instanceof Map) {
                Map<String, Object> data = (Map<String, Object>) dataObj;
                log.debug("");
                log.debug("[RESPONSE] data object details:");
                data.forEach((key, value) -> {
                    if ("outputs".equals(key) && value instanceof Map) {
                        log.debug("  [RESPONSE] outputs:");
                        Map<String, Object> outputs = (Map<String, Object>) value;
                        outputs.forEach((outKey, outValue) -> {
                            String strOut = outValue != null ? outValue.toString() : "null";
                            if (strOut.length() > 200) {
                                log.debug("    - {}: {}...", outKey, strOut.substring(0, 200));
                            } else {
                                log.debug("    - {}: {}", outKey, strOut);
                            }
                        });
                    } else if ("retriever_resources".equals(key) && value instanceof List) {
                        log.debug("  [RESPONSE] retriever_resources:");
                        List<Map<String, Object>> resources = (List<Map<String, Object>>) value;
                        for (int i = 0; i < resources.size(); i++) {
                            Map<String, Object> res = resources.get(i);
                            log.debug("    [{}] {}", i + 1, res.getOrDefault("title", "Unknown"));
                            String content = (String) res.getOrDefault("content", "");
                            if (content.length() > 150) {
                                log.debug("        Content: {}...", content.substring(0, 150));
                            } else {
                                log.debug("        Content: {}", content);
                            }
                        }
                    } else {
                        String strValue = value != null ? value.toString() : "null";
                        if (strValue.length() > 100) {
                            log.debug("  - {}: {}...", key, strValue.substring(0, 100));
                        } else {
                            log.debug("  - {}: {}", key, strValue);
                        }
                    }
                });
            }
        }
    }

    /**
     * 获取文档分段列表（带分页）
     * 
     * @param knowledgeBaseId 知识库 ID
     * @param documentId      文档 ID
     * @param page            页码（可选，默认1）
     * @param limit           每页数量（可选，默认100）
     * @return 分段列表
     */
    public Mono<Map<String, Object>> getSegments(String knowledgeBaseId, String documentId, Integer page,
            Integer limit) {
        int actualPage = (page != null && page > 0) ? page : 1;
        int actualLimit = (limit != null && limit > 0) ? limit : 100;

        log.info("Calling Dify API: GET /datasets/{}/documents/{}/segments?page={}&limit={}",
                knowledgeBaseId, documentId, actualPage, actualLimit);

        String uri = String.format("/datasets/%s/documents/%s/segments?page=%d&limit=%d",
                knowledgeBaseId, documentId, actualPage, actualLimit);

        return datasetWebClient.get()
                .uri(uri)
                .exchangeToMono(clientResponse -> {
                    log.info("Dify API response status: {}", clientResponse.statusCode());
                    log.info("Dify API response headers: {}", clientResponse.headers().asHttpHeaders());
                    
                    if (!clientResponse.statusCode().is2xxSuccessful()) {
                        return clientResponse.bodyToMono(String.class)
                                .flatMap(errorBody -> {
                                    log.error("Failed to get segments: {}", errorBody);
                                    return Mono.error(new RuntimeException("Failed to get segments: " + errorBody));
                                });
                    }
                    
                    return clientResponse.bodyToMono(String.class)
                            .doOnNext(rawResponse -> {
                                log.info("Dify API raw response length: {} characters", rawResponse.length());
                                log.info("Dify API raw response preview: {}", 
                                    rawResponse.length() > 500 ? rawResponse.substring(0, 500) + "..." : rawResponse);
                            })
                            .flatMap(rawResponse -> {
                                try {
                                    com.fasterxml.jackson.databind.ObjectMapper mapper = 
                                        new com.fasterxml.jackson.databind.ObjectMapper();
                                    Map<String, Object> response = mapper.readValue(rawResponse, 
                                        new com.fasterxml.jackson.core.type.TypeReference<Map<String, Object>>() {});
                                    log.info("Successfully parsed response, keys: {}", response.keySet());
                                    return Mono.just(response);
                                } catch (Exception e) {
                                    log.error("Failed to parse segments response: {}", rawResponse, e);
                                    return Mono.error(new RuntimeException("Failed to parse response: " + e.getMessage()));
                                }
                            });
                })
                .doOnSuccess(response -> {
                    log.info("Successfully retrieved segments for document: {}, page: {}, limit: {}, total: {}",
                            documentId, actualPage, actualLimit, response.get("total"));
                })
                .doOnError(error -> {
                    log.error("Error in getSegments: {} - {}", error.getClass().getName(), error.getMessage());
                    if (error.getCause() != null) {
                        log.error("Caused by: {} - {}", error.getCause().getClass().getName(), error.getCause().getMessage());
                    }
                })
                .onErrorMap(error -> {
                    if (error instanceof org.springframework.web.reactive.function.client.WebClientResponseException) {
                        org.springframework.web.reactive.function.client.WebClientResponseException wcre = 
                            (org.springframework.web.reactive.function.client.WebClientResponseException) error;
                        log.error("WebClient error - Status: {}, Body: {}", 
                            wcre.getStatusCode(), wcre.getResponseBodyAsString());
                    }
                    return error;
                });
    }

    /**
     * 获取文档分段列表（无分页，获取全部）
     * 
     * @param knowledgeBaseId 知识库 ID
     * @param documentId      文档 ID
     * @return 分段列表
     */
    public Mono<Map<String, Object>> getSegments(String knowledgeBaseId, String documentId) {
        return getSegments(knowledgeBaseId, documentId, null, null);
    }

    /**
     * 获取文档全部分段（循环分页获取）
     * 
     * @param knowledgeBaseId 知识库 ID
     * @param documentId      文档 ID
     * @return 全部分段列表
     */
    public Mono<Map<String, Object>> getAllSegments(String knowledgeBaseId, String documentId) {
        log.info("Starting to fetch all segments for document: {}", documentId);

        return getSegments(knowledgeBaseId, documentId, 1, 100)
                .flatMap(firstResponse -> {
                    List<Map<String, Object>> allSegments = new ArrayList<>();
                    Map<String, Object> result = new HashMap<>();

                    Object dataObj = firstResponse.get("data");
                    if (dataObj instanceof List) {
                        @SuppressWarnings("unchecked")
                        List<Map<String, Object>> segments = (List<Map<String, Object>>) dataObj;
                        allSegments.addAll(segments);
                    }

                    Object totalObj = firstResponse.get("total");
                    final int total;
                    if (totalObj instanceof Number) {
                        total = ((Number) totalObj).intValue();
                    } else {
                        total = allSegments.size();
                    }

                    int currentCount = allSegments.size();
                    int totalPages = (int) Math.ceil((double) total / 100);

                    if (totalPages <= 1) {
                        log.info("All segments retrieved in single page, total: {}", allSegments.size());
                        result.put("data", allSegments);
                        result.put("total", total);
                        result.put("page", 1);
                        result.put("limit", 100);
                        result.put("hasMore", false);
                        return Mono.just(result);
                    }

                    List<Mono<Map<String, Object>>> pageRequests = new ArrayList<>();
                    for (int page = 2; page <= totalPages; page++) {
                        pageRequests.add(getSegments(knowledgeBaseId, documentId, page, 100));
                    }

                    return Flux.concat(pageRequests)
                            .reduce(allSegments, (segments, response) -> {
                                Object pageDataObj = response.get("data");
                                if (pageDataObj instanceof List) {
                                    @SuppressWarnings("unchecked")
                                    List<Map<String, Object>> pageSegments = (List<Map<String, Object>>) pageDataObj;
                                    segments.addAll(pageSegments);
                                }
                                return segments;
                            })
                            .map(segments -> {
                                log.info("All segments retrieved across {} pages, total: {}", totalPages,
                                        segments.size());
                                result.put("data", segments);
                                result.put("total", total);
                                result.put("page", 1);
                                result.put("limit", total);
                                result.put("hasMore", false);
                                return result;
                            });
                });
    }

    /**
     * 新增文档分段
     * 
     * @param knowledgeBaseId 知识库 ID
     * @param documentId      文档 ID
     * @param content         分段内容
     * @param keywords        关键词列表
     * @return 新增的分段信息
     */
    public Mono<Map<String, Object>> createSegment(String knowledgeBaseId, String documentId, String content,
            List<String> keywords) {
        log.info("Calling Dify API: POST /datasets/{}/documents/{}/segments", knowledgeBaseId, documentId);

        Map<String, Object> segment = new HashMap<>();
        segment.put("content", content);
        if (keywords != null && !keywords.isEmpty()) {
            segment.put("keywords", keywords);
        }

        Map<String, Object> request = new HashMap<>();
        request.put("segments", java.util.Collections.singletonList(segment));

        return datasetWebClient.post()
                .uri("/datasets/" + knowledgeBaseId + "/documents/" + documentId + "/segments")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(request)
                .retrieve()
                .onStatus(status -> !status.is2xxSuccessful(), response -> {
                    return response.bodyToMono(String.class)
                            .flatMap(body -> {
                                log.error("Failed to create segment: {}", body);
                                return Mono.error(new RuntimeException("Failed to create segment: " + body));
                            });
                })
                .bodyToMono(new ParameterizedTypeReference<Map<String, Object>>() {
                })
                .doOnSuccess(response -> {
                    log.info("Successfully created segment for document: {}", documentId);
                });
    }

    /**
     * 更新文档分段
     * 
     * @param knowledgeBaseId 知识库 ID
     * @param documentId      文档 ID
     * @param segmentId       分段 ID
     * @param content         分段内容
     * @param keywords        关键词列表
     * @return 更新后的分段信息
     */
    public Mono<Map<String, Object>> updateSegment(String knowledgeBaseId, String documentId, String segmentId,
            String content, List<String> keywords) {
        log.info("Calling Dify API: POST /datasets/{}/documents/{}/segments/{}", knowledgeBaseId, documentId,
                segmentId);

        Map<String, Object> segment = new HashMap<>();
        segment.put("content", content);
        if (keywords != null) {
            segment.put("keywords", keywords);
        }

        Map<String, Object> request = new HashMap<>();
        request.put("segment", segment);

        return datasetWebClient.post()
                .uri("/datasets/" + knowledgeBaseId + "/documents/" + documentId + "/segments/" + segmentId)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(request)
                .retrieve()
                .onStatus(status -> !status.is2xxSuccessful(), response -> {
                    return response.bodyToMono(String.class)
                            .flatMap(body -> {
                                log.error("Failed to update segment: {}", body);
                                return Mono.error(new RuntimeException("Failed to update segment: " + body));
                            });
                })
                .bodyToMono(new ParameterizedTypeReference<Map<String, Object>>() {
                })
                .doOnSuccess(response -> {
                    log.info("Successfully updated segment: {}", segmentId);
                });
    }

    /**
     * 删除文档分段
     * 
     * @param knowledgeBaseId 知识库 ID
     * @param documentId      文档 ID
     * @param segmentId       分段 ID
     * @return 是否成功
     */
    public Mono<Boolean> deleteSegment(String knowledgeBaseId, String documentId, String segmentId) {
        log.info("Calling Dify API: DELETE /datasets/{}/documents/{}/segments/{}", knowledgeBaseId, documentId,
                segmentId);
        return datasetWebClient.delete()
                .uri("/datasets/" + knowledgeBaseId + "/documents/" + documentId + "/segments/" + segmentId)
                .retrieve()
                .onStatus(status -> !status.is2xxSuccessful(), response -> {
                    return response.bodyToMono(String.class)
                            .flatMap(body -> {
                                log.error("Failed to delete segment: {}", body);
                                return Mono.error(new RuntimeException("Failed to delete segment: " + body));
                            });
                })
                .bodyToMono(Void.class)
                .map(response -> true)
                .doOnSuccess(response -> {
                    log.info("Successfully deleted segment: {}", segmentId);
                });
    }

    /**
     * 构建用户背景知识文本
     * 包含用户画像和历史咨询记录摘要
     * 
     * @param user 用户对象
     * @return 格式化的背景知识文本
     */
    public String buildUserBackground(User user) {
        StringBuilder background = new StringBuilder();
        
        background.append("【用户背景】\n");
        
        if (user.getProfile() != null && !user.getProfile().isEmpty()) {
            try {
                ObjectMapper mapper = new ObjectMapper();
                Map<String, Object> profileMap = mapper.readValue(user.getProfile(), Map.class);
                
                String level = (String) profileMap.getOrDefault("level", "普通用户");
                background.append("用户等级：").append(level).append("\n");
                
                Object products = profileMap.get("recent_products");
                if (products != null) {
                    if (products instanceof List) {
                        List<?> productList = (List<?>) products;
                        if (!productList.isEmpty()) {
                            background.append("历史订单：").append(String.join("、", 
                                productList.stream().map(Object::toString).toList())).append("\n");
                        }
                    }
                }
                
                Object preferences = profileMap.get("preferences");
                if (preferences != null) {
                    if (preferences instanceof List) {
                        List<?> prefList = (List<?>) preferences;
                        if (!prefList.isEmpty()) {
                            background.append("用户偏好：").append(String.join("、", 
                                prefList.stream().map(Object::toString).toList())).append("\n");
                        }
                    } else if (preferences instanceof String) {
                        background.append("用户偏好：").append(preferences).append("\n");
                    }
                }
            } catch (Exception e) {
                log.warn("Failed to parse user profile for user: {}, error: {}", user.getId(), e.getMessage());
                background.append("用户等级：普通用户\n");
            }
        } else {
            background.append("用户等级：普通用户\n");
        }
        
        background.append("\n【最近咨询记录】\n");
        
        try {
            List<ChatMessage> recentMessages = chatMessageRepository.findRecentMessagesByUserId(
                user.getId(), PageRequest.of(0, 10));
            
            if (recentMessages == null || recentMessages.isEmpty()) {
                background.append("暂无历史咨询记录\n");
            } else {
                int recordIndex = 1;
                for (int i = recentMessages.size() - 1; i >= 0; i--) {
                    ChatMessage msg = recentMessages.get(i);
                    String content = msg.getContent();
                    if (content != null && content.length() > 100) {
                        content = content.substring(0, 100) + "...";
                    }
                    
                    if ("user".equals(msg.getRole())) {
                        background.append(recordIndex).append(". 问：").append(content != null ? content : "").append("\n");
                    } else if ("assistant".equals(msg.getRole())) {
                        background.append("   答：").append(content != null ? content : "").append("\n");
                        recordIndex++;
                    }
                }
            }
        } catch (Exception e) {
            log.warn("Failed to fetch recent messages for user: {}, error: {}", user.getId(), e.getMessage());
            background.append("历史记录加载失败\n");
        }
        
        return background.toString();
    }
}
