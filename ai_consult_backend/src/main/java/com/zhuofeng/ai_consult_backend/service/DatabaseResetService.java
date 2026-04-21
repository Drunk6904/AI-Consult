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
import org.springframework.transaction.annotation.Transactional;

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
     */
    @Transactional
    public void resetDatabase() {
        log.warn("⚠️  开始执行数据库重置操作...");
        
        try {
            // 1. 禁用外键约束检查
            jdbcTemplate.execute("SET CONSTRAINTS ALL DEFERRED");
            
            // 2. 删除所有表的数据（按顺序）
            log.info("正在清空表数据...");
            deleteAllData();
            
            // 3. 重新启用外键约束
            jdbcTemplate.execute("SET CONSTRAINTS ALL IMMEDIATE");
            
            // 4. 重新初始化基础数据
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
     */
    private void deleteAllData() {
        // 注意：需要按外键约束顺序删除
        List<String> tables = Arrays.asList(
            // 关联表先删除
            "user_roles",
            "role_permissions",
            // 主表
            "chat_messages",
            "chat_sessions",
            "customer_service_messages",
            "document_process_tasks",
            "transfer_records",
            "system_configs",
            "users",
            "roles",
            "permissions"
        );
        
        for (String table : tables) {
            try {
                // 先尝试检查表是否存在
                jdbcTemplate.queryForObject("SELECT 1 FROM " + table + " LIMIT 1", Integer.class);
                // 使用 TRUNCATE 快速清空表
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
        
        String[] permissions = {
            // 知识库管理权限
            "('知识库管理', 'knowledge:manage', 'MENU', 0, '/knowledge', 'folder', 1, 1)",
            "('查看知识库', 'knowledge:read', 'BUTTON', 1, NULL, NULL, 1, 1)",
            "('上传文档', 'knowledge:upload', 'BUTTON', 1, NULL, NULL, 2, 1)",
            "('删除文档', 'knowledge:delete', 'BUTTON', 1, NULL, NULL, 3, 1)",
            
            // 聊天功能权限
            "('发送消息', 'chat:send', 'BUTTON', 0, NULL, 'chat', 2, 1)",
            "('查看历史', 'chat:history', 'BUTTON', 0, NULL, 'history', 3, 1)",
            "('管理会话', 'chat:manage', 'BUTTON', 0, NULL, 'settings', 4, 1)",
            
            // 用户管理权限
            "('用户管理', 'user:manage', 'MENU', 0, '/users', 'users', 5, 1)",
            "('查看用户', 'user:read', 'BUTTON', 9, NULL, NULL, 1, 1)",
            "('创建用户', 'user:create', 'BUTTON', 9, NULL, NULL, 2, 1)",
            "('更新用户', 'user:update', 'BUTTON', 9, NULL, NULL, 3, 1)",
            "('删除用户', 'user:delete', 'BUTTON', 9, NULL, NULL, 4, 1)",
            "('分配角色', 'user:role', 'BUTTON', 9, NULL, NULL, 5, 1)",
            
            // 角色管理权限
            "('角色管理', 'role:manage', 'MENU', 0, '/roles', 'shield', 6, 1)",
            "('查看角色', 'role:read', 'BUTTON', 14, NULL, NULL, 1, 1)",
            "('创建角色', 'role:create', 'BUTTON', 14, NULL, NULL, 2, 1)",
            "('更新角色', 'role:update', 'BUTTON', 14, NULL, NULL, 3, 1)",
            "('删除角色', 'role:delete', 'BUTTON', 14, NULL, NULL, 4, 1)",
            "('分配权限', 'role:permission', 'BUTTON', 14, NULL, NULL, 5, 1)",

            "('查看客服功能', 'customer_service:view', 'MENU', 0, '/customer-service', 'headset', 7, 1)",
            "('客服聊天', 'customer_service:chat', 'BUTTON', 20, NULL, NULL, 1, 1)",
            "('抢单', 'customer_service:grab', 'BUTTON', 20, NULL, NULL, 2, 1)",
            "('转接会话', 'customer_service:transfer', 'BUTTON', 20, NULL, NULL, 3, 1)",
            "('结束会话', 'customer_service:end_session', 'BUTTON', 20, NULL, NULL, 4, 1)"
        };
        
        for (String permission : permissions) {
            try {
                String sql = "INSERT INTO permissions (permission_name, permission_code, resource_type, parent_id, path, icon, sort_order, status) VALUES " + permission;
                jdbcTemplate.execute(sql);
            } catch (Exception e) {
                log.warn("插入权限失败：{}", e.getMessage());
            }
        }
    }

    /**
     * 初始化角色数据
     */
    private void initRoles() {
        log.info("初始化角色数据...");
        
        // 插入角色
        String[] roles = {
            "('超级管理员', 'SUPER_ADMIN', '系统最高权限，可管理所有功能和用户', 1)",
            "('管理员', 'ADMIN', '管理知识库、用户和聊天记录', 1)",
            "('普通用户', 'USER', '使用聊天功能，管理个人知识库', 1)",
            "('访客', 'GUEST', '仅可使用聊天功能', 1)",
            "('客服人员', 'AGENT', '客服人员，处理用户转人工请求', 1)"
        };
        
        for (String role : roles) {
            try {
                String sql = "INSERT INTO roles (role_name, role_code, description, status) VALUES " + role;
                jdbcTemplate.execute(sql);
            } catch (Exception e) {
                log.warn("插入角色失败：{}", e.getMessage());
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
            String sql = "INSERT INTO users (username, email, password, status, avatar) VALUES " +
                        "('admin', 'admin@qq.com', '" + encodedPassword + "', 1, '')";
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
        
        // 这里可以添加默认配置，具体配置项根据 application.properties
        // 由于配置项较多，这里只初始化关键配置
        String[][] configs = {
            {"dify.api.url", appProperties.getDify().getApiUrl(), "Dify API 基础 URL", "string", "0"},
            {"llm.provider", appProperties.getLlm().getProvider(), "LLM 提供者", "string", "0"},
            {"client.logged-in.history.enabled", String.valueOf(appProperties.getClient().isLoggedInHistoryEnabled()), "登录后用户历史记录开关", "boolean", "0"},
            {"client.guest.history.enabled", String.valueOf(appProperties.getClient().isGuestHistoryEnabled()), "未登录用户历史记录开关", "boolean", "0"}
        };
        
        for (String[] config : configs) {
            try {
                String sql = String.format(
                    "INSERT INTO system_configs (config_key, config_value, description, config_type, is_sensitive) " +
                    "VALUES ('%s', '%s', '%s', '%s', %s) " +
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
