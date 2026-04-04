package com.zhuofeng.ai_consult_backend.common;

import com.zhuofeng.ai_consult_backend.model.*;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class TestDataFactory {

    private TestDataFactory() {
    }

    public static User createUser() {
        User user = new User();
        user.setId(1L);
        user.setUsername("testuser");
        user.setEmail("test@example.com");
        user.setPhone("13800138000");
        user.setPassword(TestUtils.getPasswordEncoder().encode("password123"));
        user.setAvatar("https://example.com/avatar.jpg");
        user.setStatus(1);
        user.setRoles(new HashSet<>());
        user.setCreatedAt(LocalDateTime.now());
        user.setUpdatedAt(LocalDateTime.now());
        return user;
    }

    public static User createUser(String username, String email) {
        User user = createUser();
        user.setUsername(username);
        user.setEmail(email);
        return user;
    }

    public static User createUserWithRoles(Set<Role> roles) {
        User user = createUser();
        user.setRoles(roles);
        return user;
    }

    public static User createAdminUser() {
        User user = createUser("admin", "admin@example.com");
        Set<Role> roles = new HashSet<>();
        roles.add(createAdminRole());
        user.setRoles(roles);
        return user;
    }

    public static Role createRole() {
        Role role = new Role();
        role.setId(1L);
        role.setRoleName("测试角色");
        role.setRoleCode("TEST_ROLE");
        role.setDescription("测试角色描述");
        role.setStatus(1);
        role.setPermissions(new HashSet<>());
        role.setCreatedAt(LocalDateTime.now());
        role.setUpdatedAt(LocalDateTime.now());
        return role;
    }

    public static Role createRole(String roleName, String roleCode) {
        Role role = createRole();
        role.setRoleName(roleName);
        role.setRoleCode(roleCode);
        return role;
    }

    public static Role createAdminRole() {
        return createRole("管理员", "ADMIN");
    }

    public static Role createUserRole() {
        return createRole("普通用户", "USER");
    }

    public static Permission createPermission() {
        Permission permission = new Permission();
        permission.setId(1L);
        permission.setPermissionName("测试权限");
        permission.setPermissionCode("TEST:PERMISSION");
        permission.setResourceType("MENU");
        permission.setParentId(0L);
        permission.setPath("/test");
        permission.setIcon("test-icon");
        permission.setSortOrder(1);
        permission.setStatus(1);
        permission.setCreatedAt(LocalDateTime.now());
        permission.setUpdatedAt(LocalDateTime.now());
        return permission;
    }

    public static Permission createPermission(String permissionName, String permissionCode, String resourceType) {
        Permission permission = createPermission();
        permission.setPermissionName(permissionName);
        permission.setPermissionCode(permissionCode);
        permission.setResourceType(resourceType);
        return permission;
    }

    public static ChatSession createChatSession() {
        ChatSession session = new ChatSession();
        session.setId(1L);
        session.setUserId(1L);
        session.setSessionKey(UUID.randomUUID().toString().replace("-", ""));
        session.setTitle("测试会话");
        session.setDifyConversationId(UUID.randomUUID().toString().replace("-", ""));
        session.setSessionMode("ai");
        session.setStatus(1);
        session.setMessageCount(0);
        session.setLastMessageTime(LocalDateTime.now());
        session.setLastMessagePreview("这是最后一条消息的预览...");
        session.setCreatedAt(LocalDateTime.now());
        session.setUpdatedAt(LocalDateTime.now());
        session.setExpiredAt(LocalDateTime.now().plusHours(24));
        return session;
    }

    public static ChatSession createChatSession(Long userId) {
        ChatSession session = createChatSession();
        session.setUserId(userId);
        return session;
    }

    public static ChatSession createHumanServiceSession() {
        ChatSession session = createChatSession();
        session.setSessionMode("human");
        session.setTitle("人工客服会话");
        return session;
    }

    public static ChatMessage createChatMessage() {
        ChatMessage message = new ChatMessage();
        message.setId(1L);
        message.setSession(createChatSession());
        message.setMessageId(UUID.randomUUID().toString().replace("-", ""));
        message.setRole("user");
        message.setMessageType("normal");
        message.setContent("这是一条测试消息");
        message.setSources(null);
        message.setDifyMessageId(UUID.randomUUID().toString().replace("-", ""));
        message.setIsRead(false);
        message.setCreatedAt(LocalDateTime.now());
        return message;
    }

    public static ChatMessage createChatMessage(ChatSession session, String role, String content) {
        ChatMessage message = createChatMessage();
        message.setSession(session);
        message.setRole(role);
        message.setContent(content);
        return message;
    }

    public static ChatMessage createUserMessage(ChatSession session, String content) {
        return createChatMessage(session, "user", content);
    }

    public static ChatMessage createAssistantMessage(ChatSession session, String content) {
        return createChatMessage(session, "assistant", content);
    }

    public static ChatMessage createAgentMessage(ChatSession session, String content) {
        return createChatMessage(session, "agent", content);
    }

    public static Set<Role> createRoles() {
        Set<Role> roles = new HashSet<>();
        roles.add(createRole("管理员", "ADMIN"));
        roles.add(createRole("普通用户", "USER"));
        return roles;
    }

    public static Set<Permission> createPermissions() {
        Set<Permission> permissions = new HashSet<>();
        permissions.add(createPermission("查看知识库", "KNOWLEDGE:VIEW", "MENU"));
        permissions.add(createPermission("编辑知识库", "KNOWLEDGE:EDIT", "BUTTON"));
        permissions.add(createPermission("查看用户", "USER:VIEW", "MENU"));
        permissions.add(createPermission("编辑用户", "USER:EDIT", "BUTTON"));
        return permissions;
    }

    public static Role createRoleWithPermissions() {
        Role role = createRole();
        role.setPermissions(createPermissions());
        return role;
    }

    public static User createUserWithPermissions() {
        User user = createUser();
        Set<Role> roles = new HashSet<>();
        roles.add(createRoleWithPermissions());
        user.setRoles(roles);
        return user;
    }
}
