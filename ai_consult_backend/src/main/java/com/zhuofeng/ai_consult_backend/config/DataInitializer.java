package com.zhuofeng.ai_consult_backend.config;

import com.zhuofeng.ai_consult_backend.model.Permission;
import com.zhuofeng.ai_consult_backend.model.Role;
import com.zhuofeng.ai_consult_backend.model.SystemConfig;
import com.zhuofeng.ai_consult_backend.model.User;
import com.zhuofeng.ai_consult_backend.repository.PermissionRepository;
import com.zhuofeng.ai_consult_backend.repository.RoleRepository;
import com.zhuofeng.ai_consult_backend.repository.SystemConfigRepository;
import com.zhuofeng.ai_consult_backend.repository.UserRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Configuration
public class DataInitializer {

    @Bean
    CommandLineRunner initDatabase(JdbcTemplate jdbcTemplate, RoleRepository roleRepository,
            PermissionRepository permissionRepository, UserRepository userRepository,
            PasswordEncoder passwordEncoder, SystemConfigRepository systemConfigRepository,
            AppProperties appProperties) {
        return args -> {
            try {
                // 检查是否已有表结构（通过检查 users 表是否存在）
                boolean hasTables = checkTablesExist(jdbcTemplate);

                if (!hasTables) {
                    log.info("数据库表不存在，等待 Hibernate 自动创建表结构...");
                    // 给 Hibernate 一点时间创建表
                    Thread.sleep(2000);
                    hasTables = checkTablesExist(jdbcTemplate);
                }

                if (hasTables) {
                    // 检查是否有用户数据
                    long userCount = 0;
                    try {
                        userCount = userRepository.count();
                    } catch (Exception e) {
                        log.warn("查询用户数量失败，可能表结构还未完全创建: {}", e.getMessage());
                        return;
                    }

                    if (userCount == 0) {
                        log.warn("检测到表已存在但没有用户数据，开始重新初始化...");

                        // 检查是否有权限和角色数据
                        long permissionCount = 0;
                        long roleCount = 0;
                        try {
                            permissionCount = permissionRepository.count();
                            roleCount = roleRepository.count();
                        } catch (Exception e) {
                            log.warn("查询权限/角色数量失败: {}", e.getMessage());
                        }

                        List<Permission> permissions;
                        if (permissionCount == 0) {
                            permissions = initPermissions(permissionRepository);
                        } else {
                            permissions = permissionRepository.findAll();
                        }

                        if (roleCount == 0) {
                            initRoles(roleRepository, permissionRepository, permissions);
                        }

                        initAdminUser(userRepository, roleRepository, passwordEncoder);
                        initSystemConfig(systemConfigRepository, appProperties);

                        log.info("数据重新初始化完成！默认管理员账户：admin / admin");
                    } else {
                        log.info("检测到数据库表已存在且有用户数据（{}个用户），跳过自动初始化。", userCount);
                    }
                }
            } catch (Exception e) {
                log.error("数据初始化过程中发生错误: {}", e.getMessage(), e);
            }
        };
    }

    /**
     * 检查数据库表是否已存在
     * 
     * @param jdbcTemplate JDBC 模板
     * @return 表是否存在
     */
    private boolean checkTablesExist(JdbcTemplate jdbcTemplate) {
        try {
            // 尝试查询 users 表，如果表不存在会抛出异常
            Integer count = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM users", Integer.class);
            return count != null && count >= 0;
        } catch (Exception e) {
            // 表不存在或其他错误
            log.debug("检查表结构时发生异常，视为表不存在：{}", e.getMessage());
            return false;
        }
    }

    private List<Permission> initPermissions(PermissionRepository permissionRepository) {
        // 知识库管理权限
        Permission knowledgeManage = createPermission("知识库管理", "knowledge:manage", "MENU", 0L, "/knowledge", "folder",
                1);
        Permission knowledgeRead = createPermission("查看知识库", "knowledge:read", "BUTTON", knowledgeManage.getId(), null,
                null, 1);
        Permission knowledgeUpload = createPermission("上传文档", "knowledge:upload", "BUTTON", knowledgeManage.getId(),
                null, null, 2);
        Permission knowledgeDelete = createPermission("删除文档", "knowledge:delete", "BUTTON", knowledgeManage.getId(),
                null, null, 3);

        // 聊天功能权限
        Permission chatSend = createPermission("发送消息", "chat:send", "BUTTON", 0L, null, "chat", 2);
        Permission chatHistory = createPermission("查看历史", "chat:history", "BUTTON", 0L, null, "history", 3);
        Permission chatManage = createPermission("管理会话", "chat:manage", "BUTTON", 0L, null, "settings", 4);

        // 用户管理权限
        Permission userManage = createPermission("用户管理", "user:manage", "MENU", 0L, "/users", "users", 5);
        Permission userRead = createPermission("查看用户", "user:read", "BUTTON", userManage.getId(), null, null, 1);
        Permission userCreate = createPermission("创建用户", "user:create", "BUTTON", userManage.getId(), null, null, 2);
        Permission userUpdate = createPermission("更新用户", "user:update", "BUTTON", userManage.getId(), null, null, 3);
        Permission userDelete = createPermission("删除用户", "user:delete", "BUTTON", userManage.getId(), null, null, 4);
        Permission userRole = createPermission("分配角色", "user:role", "BUTTON", userManage.getId(), null, null, 5);

        // 角色管理权限
        Permission roleManage = createPermission("角色管理", "role:manage", "MENU", 0L, "/roles", "shield", 6);
        Permission roleRead = createPermission("查看角色", "role:read", "BUTTON", roleManage.getId(), null, null, 1);
        Permission roleCreate = createPermission("创建角色", "role:create", "BUTTON", roleManage.getId(), null, null, 2);
        Permission roleUpdate = createPermission("更新角色", "role:update", "BUTTON", roleManage.getId(), null, null, 3);
        Permission roleDelete = createPermission("删除角色", "role:delete", "BUTTON", roleManage.getId(), null, null, 4);
        Permission rolePermission = createPermission("分配权限", "role:permission", "BUTTON", roleManage.getId(), null,
                null, 5);

        Permission csView = createPermission("查看客服功能", "customer_service:view", "MENU", 0L, "/customer-service", "headset", 7);
        Permission csChat = createPermission("客服聊天", "customer_service:chat", "BUTTON", csView.getId(), null, null, 1);
        Permission csGrab = createPermission("抢单", "customer_service:grab", "BUTTON", csView.getId(), null, null, 2);
        Permission csTransfer = createPermission("转接会话", "customer_service:transfer", "BUTTON", csView.getId(), null, null, 3);
        Permission csEndSession = createPermission("结束会话", "customer_service:end_session", "BUTTON", csView.getId(), null, null, 4);

        List<Permission> allPermissions = Arrays.asList(
                knowledgeManage, knowledgeRead, knowledgeUpload, knowledgeDelete,
                chatSend, chatHistory, chatManage,
                userManage, userRead, userCreate, userUpdate, userDelete, userRole,
                roleManage, roleRead, roleCreate, roleUpdate, roleDelete, rolePermission,
                csView, csChat, csGrab, csTransfer, csEndSession);

        for (Permission permission : allPermissions) {
            if (!permissionRepository.existsByPermissionCode(permission.getPermissionCode())) {
                permissionRepository.save(permission);
            }
        }

        return permissionRepository.findAll();
    }

    private Permission createPermission(String name, String code, String type, Long parentId, String path, String icon,
            int sort) {
        Permission permission = new Permission();
        permission.setPermissionName(name);
        permission.setPermissionCode(code);
        permission.setResourceType(type);
        permission.setParentId(parentId);
        permission.setPath(path);
        permission.setIcon(icon);
        permission.setSortOrder(sort);
        permission.setStatus(1);
        return permission;
    }

    private void initRoles(RoleRepository roleRepository, PermissionRepository permissionRepository,
            List<Permission> allPermissions) {
        if (!roleRepository.existsByRoleCode("SUPER_ADMIN")) {
            Role superAdmin = new Role();
            superAdmin.setRoleName("超级管理员");
            superAdmin.setRoleCode("SUPER_ADMIN");
            superAdmin.setDescription("系统最高权限，可管理所有功能和用户");
            superAdmin.setStatus(1);
            superAdmin.setPermissions(new java.util.HashSet<>(allPermissions));
            roleRepository.save(superAdmin);
        }

        if (!roleRepository.existsByRoleCode("ADMIN")) {
            Role admin = new Role();
            admin.setRoleName("管理员");
            admin.setRoleCode("ADMIN");
            admin.setDescription("管理知识库、用户和聊天记录");
            admin.setStatus(1);
            java.util.Set<Permission> adminPermissions = new java.util.HashSet<>();
            for (Permission p : allPermissions) {
                if (!p.getPermissionCode().startsWith("role:")) {
                    adminPermissions.add(p);
                }
            }
            admin.setPermissions(adminPermissions);
            roleRepository.save(admin);
        }

        if (!roleRepository.existsByRoleCode("USER")) {
            Role user = new Role();
            user.setRoleName("普通用户");
            user.setRoleCode("USER");
            user.setDescription("使用聊天功能，管理个人知识库");
            user.setStatus(1);
            java.util.Set<Permission> userPermissions = new java.util.HashSet<>();
            for (Permission p : allPermissions) {
                if (p.getPermissionCode().startsWith("chat:") ||
                        p.getPermissionCode().startsWith("knowledge:")) {
                    userPermissions.add(p);
                }
            }
            user.setPermissions(userPermissions);
            roleRepository.save(user);
        }

        if (!roleRepository.existsByRoleCode("GUEST")) {
            Role guest = new Role();
            guest.setRoleName("访客");
            guest.setRoleCode("GUEST");
            guest.setDescription("仅可使用聊天功能");
            guest.setStatus(1);
            java.util.Set<Permission> guestPermissions = new java.util.HashSet<>();
            for (Permission p : allPermissions) {
                if (p.getPermissionCode().equals("chat:send") ||
                        p.getPermissionCode().equals("chat:history")) {
                    guestPermissions.add(p);
                }
            }
            guest.setPermissions(guestPermissions);
            roleRepository.save(guest);
        }

        if (!roleRepository.existsByRoleCode("AGENT")) {
            Role agent = new Role();
            agent.setRoleName("客服人员");
            agent.setRoleCode("AGENT");
            agent.setDescription("客服人员，处理用户转人工请求");
            agent.setStatus(1);
            java.util.Set<Permission> agentPermissions = new java.util.HashSet<>();
            for (Permission p : allPermissions) {
                if (p.getPermissionCode().startsWith("customer_service:") ||
                        p.getPermissionCode().startsWith("chat:")) {
                    agentPermissions.add(p);
                }
            }
            agent.setPermissions(agentPermissions);
            roleRepository.save(agent);
        }
    }

    private void initAdminUser(UserRepository userRepository, RoleRepository roleRepository,
            PasswordEncoder passwordEncoder) {
        if (userRepository.findByUsername("admin").isEmpty()) {
            User admin = new User();
            admin.setUsername("admin");
            admin.setEmail("admin@qq.com");
            admin.setPassword(passwordEncoder.encode("admin"));
            admin.setStatus(1);
            admin.setAvatar("");
            admin.setProfile("{\"level\":\"vip\",\"total_orders\":5,\"total_amount\":15000,\"recent_products\":[\"智能客服系统企业版\",\"数据分析模块\"],\"service_tickets\":2,\"preferences\":[\"企业版\",\"定制化部署\"]}");

            Role superAdminRole = roleRepository.findByRoleCode("SUPER_ADMIN").orElseThrow();
            admin.setRoles(new java.util.HashSet<>(java.util.Set.of(superAdminRole)));

            userRepository.save(admin);
        }
    }

    private void initSystemConfig(SystemConfigRepository systemConfigRepository, AppProperties appProperties) {
        Map<String, ConfigItem> defaultConfigs = new HashMap<>();

        defaultConfigs.put("dify.api.url", new ConfigItem(
                appProperties.getDify().getApiUrl(),
                "Dify API基础URL",
                "string",
                false));

        defaultConfigs.put("dify.workflow.api-key", new ConfigItem(
                appProperties.getDify().getWorkflowApiKey(),
                "Workflow API Key",
                "string",
                true));

        defaultConfigs.put("dify.chatflow.api-key", new ConfigItem(
                appProperties.getDify().getChatflowApiKey(),
                "Chatflow API Key",
                "string",
                true));

        defaultConfigs.put("dify.dataset.api-key", new ConfigItem(
                appProperties.getDify().getDatasetApiKey(),
                "Dataset API Key",
                "string",
                true));

        defaultConfigs.put("dify.knowledge-base.id", new ConfigItem(
                appProperties.getDify().getKnowledgeBaseId(),
                "公开知识库ID",
                "string",
                false));

        defaultConfigs.put("dify.knowledge-private-base.id", new ConfigItem(
                appProperties.getDify().getKnowledgePrivateBaseId(),
                "私有知识库ID",
                "string",
                false));

        if (appProperties.getDify().getWebhookUrl() != null) {
            defaultConfigs.put("dify.webhook.url", new ConfigItem(
                    appProperties.getDify().getWebhookUrl(),
                    "Webhook URL",
                    "string",
                    false));
        }

        defaultConfigs.put("llm.provider", new ConfigItem(
                appProperties.getLlm().getProvider(),
                "LLM提供者",
                "string",
                false));

        defaultConfigs.put("llm.parallel.count", new ConfigItem(
                String.valueOf(appProperties.getLlm().getParallelCount()),
                "LLM并行调用数量",
                "number",
                false));

        defaultConfigs.put("llm.ollama.baseUrl", new ConfigItem(
                appProperties.getLlm().getOllamaBaseUrl(),
                "Ollama API地址",
                "string",
                false));

        defaultConfigs.put("llm.ollama.model", new ConfigItem(
                appProperties.getLlm().getOllamaModel(),
                "Ollama模型名称",
                "string",
                false));

        defaultConfigs.put("llm.openai.apiKey", new ConfigItem(
                appProperties.getLlm().getOpenaiApiKey(),
                "OpenAI API密钥",
                "string",
                true));

        defaultConfigs.put("llm.openai.baseUrl", new ConfigItem(
                appProperties.getLlm().getOpenaiBaseUrl(),
                "OpenAI API地址",
                "string",
                false));

        defaultConfigs.put("llm.openai.model", new ConfigItem(
                appProperties.getLlm().getOpenaiModel(),
                "OpenAI模型名称",
                "string",
                false));

        defaultConfigs.put("chunker.outline.size", new ConfigItem(
                String.valueOf(appProperties.getLlm().getChunkerOutlineSize()),
                "大纲分块大小",
                "number",
                false));

        defaultConfigs.put("chunker.outline.overlap", new ConfigItem(
                String.valueOf(appProperties.getLlm().getChunkerOutlineOverlap()),
                "大纲分块重叠",
                "number",
                false));

        defaultConfigs.put("chunker.content.size", new ConfigItem(
                String.valueOf(appProperties.getLlm().getChunkerContentSize()),
                "内容分块大小",
                "number",
                false));

        defaultConfigs.put("chunker.content.overlap", new ConfigItem(
                String.valueOf(appProperties.getLlm().getChunkerContentOverlap()),
                "内容分块重叠",
                "number",
                false));

        defaultConfigs.put("client.logged-in.history.enabled", new ConfigItem(
                String.valueOf(appProperties.getClient().isLoggedInHistoryEnabled()),
                "登录后用户历史记录开关",
                "boolean",
                false));

        defaultConfigs.put("client.guest.history.enabled", new ConfigItem(
                String.valueOf(appProperties.getClient().isGuestHistoryEnabled()),
                "未登录用户历史记录开关",
                "boolean",
                false));

        defaultConfigs.put("client.local.history.limit", new ConfigItem(
                String.valueOf(appProperties.getClient().getLocalHistoryLimit()),
                "本地聊天记录保留条数",
                "number",
                false));

        for (Map.Entry<String, ConfigItem> entry : defaultConfigs.entrySet()) {
            String key = entry.getKey();
            ConfigItem item = entry.getValue();

            if (!systemConfigRepository.existsByConfigKey(key)) {
                SystemConfig config = new SystemConfig();
                config.setConfigKey(key);
                config.setConfigValue(item.value);
                config.setDescription(item.description);
                config.setConfigType(item.type);
                config.setIsSensitive(item.sensitive);
                systemConfigRepository.save(config);
            }
        }
        
        cleanEmptyConfigs(systemConfigRepository);
    }
    
    private void cleanEmptyConfigs(SystemConfigRepository systemConfigRepository) {
        List<SystemConfig> configs = systemConfigRepository.findAll();
        int cleaned = 0;
        for (SystemConfig config : configs) {
            if (config.getConfigValue() == null || config.getConfigValue().trim().isEmpty()) {
                log.info("Cleaning empty config: {}", config.getConfigKey());
                systemConfigRepository.delete(config);
                cleaned++;
            }
        }
        if (cleaned > 0) {
            log.info("Cleaned {} empty config entries", cleaned);
        }
    }

    private static class ConfigItem {
        String value;
        String description;
        String type;
        boolean sensitive;

        ConfigItem(String value, String description, String type, boolean sensitive) {
            this.value = value;
            this.description = description;
            this.type = type;
            this.sensitive = sensitive;
        }
    }
}
