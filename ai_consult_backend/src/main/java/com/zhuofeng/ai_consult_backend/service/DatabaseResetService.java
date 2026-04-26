package com.zhuofeng.ai_consult_backend.service;

import com.zhuofeng.ai_consult_backend.config.AppProperties;
import com.zhuofeng.ai_consult_backend.repository.PermissionRepository;
import com.zhuofeng.ai_consult_backend.repository.RoleRepository;
import com.zhuofeng.ai_consult_backend.repository.SystemConfigRepository;
import com.zhuofeng.ai_consult_backend.repository.UserRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.List;

/**
 * 数据库重置服务
 * 用于删除所有表数据并重新初始化（危险操作）
 */
@Slf4j
@Service
public class DatabaseResetService {

    private final JdbcTemplate jdbcTemplate;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PermissionRepository permissionRepository;
    private final SystemConfigRepository systemConfigRepository;
    private final PasswordEncoder passwordEncoder;
    private final AppProperties appProperties;

    public DatabaseResetService(JdbcTemplate jdbcTemplate, UserRepository userRepository,
                                RoleRepository roleRepository, PermissionRepository permissionRepository,
                                SystemConfigRepository systemConfigRepository, PasswordEncoder passwordEncoder,
                                AppProperties appProperties) {
        this.jdbcTemplate = jdbcTemplate;
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.permissionRepository = permissionRepository;
        this.systemConfigRepository = systemConfigRepository;
        this.passwordEncoder = passwordEncoder;
        this.appProperties = appProperties;
    }

    /**
     * 重置数据库：删除所有表数据并重新初始化
     * 注意：不使用 @Transactional，让每个 TRUNCATE 独立执行
     */
    public void resetDatabase() {
        log.warn("⚠️  开始执行数据库重置操作...");
        
        try {
            // 1. 删除所有表的数据（使用 CASCADE 自动处理外键）
            log.info("正在清空表数据...");
            deleteAllData();
            
            // 2. 重新初始化基础数据
            log.info("正在重新初始化基础数据...");
            initializeData();
            
            log.info("✅ 数据库重置完成！");
            
        } catch (Exception e) {
            log.error("❌ 数据库重置失败：{}", e.getMessage(), e);
            throw new RuntimeException("数据库重置失败：" + e.getMessage(), e);
        }
    }

    /**
     * 删除所有表的数据
     * 使用 TRUNCATE CASCADE 自动处理外键约束
     */
    private void deleteAllData() {
        // 使用 CASCADE 自动处理外键约束，不需要按顺序
        List<String> tables = Arrays.asList(
            "user_roles",
            "role_permissions",
            "chat_messages",
            "chat_sessions",
            "customer_service_messages",
            "agent_status",
            "transfer_records",
            "service_records",
            "orders",
            "document_process_task",
            "question_categories",
            "vector_embedding",
            "knowledge_documents",
            "system_config",
            "users",
            "roles",
            "permissions"
        );
        
        for (String table : tables) {
            try {
                // 使用 TRUNCATE CASCADE 自动处理外键约束
                jdbcTemplate.execute("TRUNCATE TABLE " + table + " RESTART IDENTITY CASCADE");
                log.info("已清空表：{}", table);
            } catch (Exception e) {
                log.warn("清空表 {} 失败（可能表不存在）: {}", table, e.getMessage());
            }
        }
    }

    /**
     * 重新初始化基础数据
     */
    private void initializeData() {
        // 初始化权限
        initPermissions();
        
        // 初始化角色
        initRoles();
        
        // 初始化管理员账户
        initAdminUser();
        
        // 初始化系统配置
        initSystemConfig();
    }

    /**
     * 初始化权限数据
     */
    private void initPermissions() {
        log.info("初始化权限数据...");
        
        // 权限数据：permission_name, permission_code, resource_type, parent_id, path, icon, sort_order, status
        String[][] permissions = {
            // 知识库管理权限
            {"知识库管理", "knowledge:manage", "MENU", "0", "/knowledge", "folder", "1", "1"},
            {"查看知识库", "knowledge:read", "BUTTON", "1", null, null, "1", "1"},
            {"上传文档", "knowledge:upload", "BUTTON", "1", null, null, "2", "1"},
            {"删除文档", "knowledge:delete", "BUTTON", "1", null, null, "3", "1"},
            {"编辑文档", "knowledge:edit", "BUTTON", "1", null, null, "4", "1"},
            
            // 聊天功能权限
            {"发送消息", "chat:send", "BUTTON", "0", null, "chat", "2", "1"},
            {"查看历史", "chat:history", "BUTTON", "0", null, "history", "3", "1"},
            {"管理会话", "chat:manage", "BUTTON", "0", null, "settings", "4", "1"},
            
            // 用户管理权限
            {"用户管理", "user:manage", "MENU", "0", "/users", "user", "5", "1"},
            {"查看用户", "user:view", "BUTTON", "9", null, null, "1", "1"},
            {"创建用户", "user:create", "BUTTON", "9", null, null, "2", "1"},
            {"更新用户", "user:update", "BUTTON", "9", null, null, "3", "1"},
            {"删除用户", "user:delete", "BUTTON", "9", null, null, "4", "1"},
            {"分配角色", "user:role", "BUTTON", "9", null, null, "5", "1"},
            
            // 角色管理权限
            {"角色管理", "role:manage", "MENU", "0", "/roles", "shield", "6", "1"},
            {"查看角色", "role:view", "BUTTON", "14", null, null, "1", "1"},
            {"创建角色", "role:create", "BUTTON", "14", null, null, "2", "1"},
            {"更新角色", "role:update", "BUTTON", "14", null, null, "3", "1"},
            {"删除角色", "role:delete", "BUTTON", "14", null, null, "4", "1"},
            {"分配权限", "role:permission", "BUTTON", "14", null, null, "5", "1"},

            // 客服功能权限
            {"查看客服功能", "customer_service:view", "MENU", "0", "/customer-service", "headset", "7", "1"},
            {"客服聊天", "customer_service:chat", "BUTTON", "20", null, null, "1", "1"},
            {"抢单", "customer_service:grab", "BUTTON", "20", null, null, "2", "1"},
            {"转接会话", "customer_service:transfer", "BUTTON", "20", null, null, "3", "1"},
            {"结束会话", "customer_service:end_session", "BUTTON", "20", null, null, "4", "1"},
            
            // 系统配置权限
            {"系统配置", "settings:manage", "MENU", "0", "/settings", "setting", "8", "1"},
            {"查看配置", "settings:view", "BUTTON", "25", null, null, "1", "1"},
            {"编辑配置", "settings:edit", "BUTTON", "25", null, null, "2", "1"},
            
            // 数据分析权限
            {"数据分析", "analytics:view", "MENU", "0", "/analytics", "chart", "9", "1"}
        };
        
        for (String[] p : permissions) {
            try {
                String sql = String.format(
                    "INSERT INTO permissions (permission_name, permission_code, resource_type, parent_id, path, icon, sort_order, status, created_at, updated_at) " +
                    "VALUES ('%s', '%s', '%s', %s, %s, %s, %s, %s, NOW(), NOW())",
                    p[0], p[1], p[2], p[3], 
                    p[4] != null ? "'" + p[4] + "'" : "NULL",
                    p[5] != null ? "'" + p[5] + "'" : "NULL",
                    p[6], p[7]
                );
                jdbcTemplate.execute(sql);
            } catch (Exception e) {
                log.warn("插入权限失败：{} - {}", p[1], e.getMessage());
            }
        }
    }

    /**
     * 初始化角色数据
     */
    private void initRoles() {
        log.info("初始化角色数据...");
        
        // 角色数据：role_name, role_code, description, status
        String[][] roles = {
            {"超级管理员", "SUPER_ADMIN", "系统最高权限，可管理所有功能和用户", "1"},
            {"管理员", "ADMIN", "管理知识库、用户和聊天记录", "1"},
            {"普通用户", "USER", "使用聊天功能，管理个人知识库", "1"},
            {"访客", "GUEST", "仅可使用聊天功能", "1"},
            {"客服人员", "AGENT", "客服人员，处理用户转人工请求", "1"}
        };
        
        for (String[] r : roles) {
            try {
                String sql = String.format(
                    "INSERT INTO roles (role_name, role_code, description, status, created_at, updated_at) " +
                    "VALUES ('%s', '%s', '%s', %s, NOW(), NOW())",
                    r[0], r[1], r[2], r[3]
                );
                jdbcTemplate.execute(sql);
            } catch (Exception e) {
                log.warn("插入角色失败：{} - {}", r[1], e.getMessage());
            }
        }
        
        // 分配权限给角色
        assignPermissionsToRoles();
    }

    /**
     * 为角色分配权限
     */
    private void assignPermissionsToRoles() {
        log.info("为角色分配权限...");
        
        // SUPER_ADMIN: 所有权限
        jdbcTemplate.execute("INSERT INTO role_permissions (role_id, permission_id) " +
                            "SELECT r.id, p.id FROM roles r, permissions p " +
                            "WHERE r.role_code = 'SUPER_ADMIN'");
        
        // ADMIN: 除角色管理外的所有权限
        jdbcTemplate.execute("INSERT INTO role_permissions (role_id, permission_id) " +
                            "SELECT r.id, p.id FROM roles r, permissions p " +
                            "WHERE r.role_code = 'ADMIN' AND p.permission_code NOT LIKE 'role:%'");
        
        // USER: 聊天和知识库权限
        jdbcTemplate.execute("INSERT INTO role_permissions (role_id, permission_id) " +
                            "SELECT r.id, p.id FROM roles r, permissions p " +
                            "WHERE r.role_code = 'USER' AND (p.permission_code LIKE 'chat:%' OR p.permission_code LIKE 'knowledge:%')");
        
        // GUEST: 仅聊天权限
        jdbcTemplate.execute("INSERT INTO role_permissions (role_id, permission_id) " +
                            "SELECT r.id, p.id FROM roles r, permissions p " +
                            "WHERE r.role_code = 'GUEST' AND (p.permission_code = 'chat:send' OR p.permission_code = 'chat:history')");

        // AGENT: 客服和聊天权限
        jdbcTemplate.execute("INSERT INTO role_permissions (role_id, permission_id) " +
                            "SELECT r.id, p.id FROM roles r, permissions p " +
                            "WHERE r.role_code = 'AGENT' AND (p.permission_code LIKE 'customer_service:%' OR p.permission_code LIKE 'chat:%')");
    }

    /**
     * 初始化管理员账户
     */
    private void initAdminUser() {
        log.info("初始化管理员账户...");
        
        try {
            String encodedPassword = passwordEncoder.encode("admin");
            String sql = String.format(
                "INSERT INTO users (username, email, password, status, created_at, updated_at) " +
                "VALUES ('admin', 'admin@qq.com', '%s', 1, NOW(), NOW())",
                encodedPassword
            );
            jdbcTemplate.execute(sql);
            
            // 分配 SUPER_ADMIN 角色
            jdbcTemplate.execute("INSERT INTO user_roles (user_id, role_id) " +
                               "SELECT u.id, r.id FROM users u, roles r " +
                               "WHERE u.username = 'admin' AND r.role_code = 'SUPER_ADMIN'");
            
            log.info("管理员账户已创建：admin / admin");
        } catch (Exception e) {
            log.error("创建管理员账户失败：{}", e.getMessage());
        }
    }

    /**
     * 初始化系统配置
     */
    private void initSystemConfig() {
        log.info("初始化系统配置...");
        
        // 配置数据：config_key, config_value, description, config_type, is_sensitive
        String[][] configs = {
            {"dify.api.url", appProperties.getDify().getApiUrl(), "Dify API 基础 URL", "string", "false"},
            {"llm.provider", appProperties.getLlm().getProvider(), "LLM 提供者", "string", "false"},
            {"client.logged-in.history.enabled", String.valueOf(appProperties.getClient().isLoggedInHistoryEnabled()), "登录后用户历史记录开关", "boolean", "false"},
            {"client.guest.history.enabled", String.valueOf(appProperties.getClient().isGuestHistoryEnabled()), "未登录用户历史记录开关", "boolean", "false"}
        };
        
        for (String[] config : configs) {
            try {
                String sql = String.format(
                    "INSERT INTO system_config (config_key, config_value, description, config_type, is_sensitive, created_at, updated_at) " +
                    "VALUES ('%s', '%s', '%s', '%s', %s, NOW(), NOW()) " +
                    "ON CONFLICT (config_key) DO NOTHING",
                    config[0], config[1], config[2], config[3], config[4]
                );
                jdbcTemplate.execute(sql);
            } catch (Exception e) {
                log.warn("插入配置失败：{} - {}", config[0], e.getMessage());
            }
        }
    }
    
    /**
     * 获取 JdbcTemplate（用于检查表是否存在）
     * @return JdbcTemplate
     */
    public JdbcTemplate getJdbcTemplate() {
        return jdbcTemplate;
    }
}
