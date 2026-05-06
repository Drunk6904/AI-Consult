package com.zhuofeng.ai_consult_backend.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.zhuofeng.ai_consult_backend.common.BaseIntegrationTest;
import com.zhuofeng.ai_consult_backend.common.TestDataFactory;
import com.zhuofeng.ai_consult_backend.model.Permission;
import com.zhuofeng.ai_consult_backend.model.Role;
import com.zhuofeng.ai_consult_backend.model.User;
import com.zhuofeng.ai_consult_backend.repository.PermissionRepository;
import com.zhuofeng.ai_consult_backend.repository.RoleRepository;
import com.zhuofeng.ai_consult_backend.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("PermissionController 集成测试")
class PermissionControllerIntegrationTest extends BaseIntegrationTest {

    @Autowired
    private PermissionRepository permissionRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private final ObjectMapper objectMapper = new ObjectMapper();

    private String adminToken;

    @Override
    public void init() {
        permissionRepository.deleteAll();
        roleRepository.deleteAll();
        userRepository.deleteAll();
    }

    @BeforeEach
    public void setUp() throws java.lang.Exception {
        // 按顺序清除：用户 -> 角色 -> 权限，避免外键约束问题
        userRepository.deleteAll();
        roleRepository.deleteAll();
        permissionRepository.deleteAll();

        Permission permission = TestDataFactory.createPermission();
        permission = permissionRepository.save(permission);

        Role adminRole = TestDataFactory.createAdminRole();
        adminRole = roleRepository.save(adminRole);

        User admin = TestDataFactory.createAdminUser();
        admin.setPassword(passwordEncoder.encode("admin123"));
        java.util.Set<Role> roles = new java.util.HashSet<>();
        roles.add(adminRole);
        admin.setRoles(roles);
        userRepository.save(admin);

        adminToken = loginUser("admin", "admin123");
    }

    @Test
    @DisplayName("测试获取所有权限列表")
    void testGetPermissions() throws Exception {
        Permission permission1 = TestDataFactory.createPermission("权限 1", "PERMISSION_1", "MENU");
        Permission permission2 = TestDataFactory.createPermission("权限 2", "PERMISSION_2", "BUTTON");
        permissionRepository.save(permission1);
        permissionRepository.save(permission2);

        String responseContent = mockMvc.perform(get("/api/v1/permissions")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        @SuppressWarnings("unchecked")
        Map<String, Object> response = objectMapper.readValue(responseContent, Map.class);
        assertTrue((Boolean) response.get("success"));
        
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> permissions = (List<Map<String, Object>>) response.get("data");
        assertTrue(permissions.size() >= 1);
    }

    @Test
    @DisplayName("测试获取单个权限信息")
    void testGetPermission() throws Exception {
        Permission permission = TestDataFactory.createPermission("测试权限", "TEST_PERMISSION", "MENU");
        permission = permissionRepository.save(permission);

        String responseContent = mockMvc.perform(get("/api/v1/permissions/" + permission.getId())
                        .header("Authorization", "Bearer " + adminToken)
                        .accept("application/json;charset=UTF-8"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString(java.nio.charset.StandardCharsets.UTF_8);

        @SuppressWarnings("unchecked")
        Map<String, Object> response = objectMapper.readValue(responseContent, Map.class);
        assertTrue((Boolean) response.get("success"));
        
        @SuppressWarnings("unchecked")
        Map<String, Object> permissionData = (Map<String, Object>) response.get("data");
        assertEquals("测试权限", permissionData.get("permissionName"));
        assertEquals("TEST_PERMISSION", permissionData.get("permissionCode"));
    }

    @Test
    @DisplayName("测试获取不存在的权限")
    void testGetPermission_NotFound() throws Exception {
        mockMvc.perform(get("/api/v1/permissions/999")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isInternalServerError());
    }

    @Test
    @DisplayName("测试创建权限 - 成功")
    void testCreatePermission_Success() throws Exception {
        Map<String, Object> request = new HashMap<>();
        request.put("permissionName", "新权限");
        request.put("permissionCode", "NEW_PERMISSION");
        request.put("resourceType", "MENU");
        request.put("parentId", 0);
        request.put("path", "/new/permission");
        request.put("icon", "new-icon");
        request.put("sortOrder", 1);
        request.put("status", 1);

        String responseContent = mockMvc.perform(post("/api/v1/permissions")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        @SuppressWarnings("unchecked")
        Map<String, Object> response = objectMapper.readValue(responseContent, Map.class);
        assertTrue((Boolean) response.get("success"));

        Optional<Permission> savedPermission = permissionRepository.findByPermissionCode("NEW_PERMISSION");
        assertTrue(savedPermission.isPresent());
        assertEquals("新权限", savedPermission.get().getPermissionName());
    }

    @Test
    @DisplayName("测试创建权限 - 权限代码已存在")
    void testCreatePermission_CodeExists() throws Exception {
        Permission existingPermission = TestDataFactory.createPermission("现有权限", "EXISTING_PERMISSION", "MENU");
        permissionRepository.save(existingPermission);

        Map<String, Object> request = new HashMap<>();
        request.put("permissionName", "重复权限");
        request.put("permissionCode", "EXISTING_PERMISSION");
        request.put("resourceType", "BUTTON");
        request.put("status", 1);

        mockMvc.perform(post("/api/v1/permissions")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("测试更新权限信息")
    void testUpdatePermission() throws Exception {
        Permission permission = TestDataFactory.createPermission("原权限", "ORIGINAL_PERMISSION", "MENU");
        permission = permissionRepository.save(permission);

        Map<String, Object> request = new HashMap<>();
        request.put("permissionName", "更新后的权限");
        request.put("permissionCode", "UPDATED_PERMISSION");
        request.put("resourceType", "BUTTON");
        request.put("parentId", 1L);
        request.put("path", "/updated/permission");
        request.put("icon", "updated-icon");
        request.put("sortOrder", 2);
        request.put("status", 0);

        String responseContent = mockMvc.perform(put("/api/v1/permissions/" + permission.getId())
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        @SuppressWarnings("unchecked")
        Map<String, Object> response = objectMapper.readValue(responseContent, Map.class);
        assertTrue((Boolean) response.get("success"));

        Optional<Permission> updatedPermission = permissionRepository.findById(permission.getId());
        assertTrue(updatedPermission.isPresent());
        assertEquals("更新后的权限", updatedPermission.get().getPermissionName());
        assertEquals("UPDATED_PERMISSION", updatedPermission.get().getPermissionCode());
        assertEquals("BUTTON", updatedPermission.get().getResourceType());
        assertEquals(0, updatedPermission.get().getStatus());
    }

    @Test
    @DisplayName("测试更新不存在的权限")
    void testUpdatePermission_NotFound() throws Exception {
        Map<String, Object> request = new HashMap<>();
        request.put("permissionName", "测试权限");
        request.put("permissionCode", "TEST_PERMISSION");

        mockMvc.perform(put("/api/v1/permissions/999")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isInternalServerError());
    }

    @Test
    @DisplayName("测试删除权限")
    void testDeletePermission() throws Exception {
        Permission permission = TestDataFactory.createPermission("待删除权限", "DELETE_PERMISSION", "MENU");
        permission = permissionRepository.save(permission);

        String responseContent = mockMvc.perform(delete("/api/v1/permissions/" + permission.getId())
                        .header("Authorization", "Bearer " + adminToken)
                        .accept("application/json;charset=UTF-8"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString(java.nio.charset.StandardCharsets.UTF_8);

        @SuppressWarnings("unchecked")
        Map<String, Object> response = objectMapper.readValue(responseContent, Map.class);
        assertTrue((Boolean) response.get("success"));
        assertEquals("权限删除成功", response.get("message"));

        Optional<Permission> deletedPermission = permissionRepository.findById(permission.getId());
        assertFalse(deletedPermission.isPresent());
    }

    @Test
    @DisplayName("测试删除不存在的权限")
    void testDeletePermission_NotFound() throws Exception {
        // 删除不存在的权限会成功，因为 deleteById 不会检查是否存在
        mockMvc.perform(delete("/api/v1/permissions/999")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("测试创建权限 - 缺少必填字段")
    void testCreatePermission_MissingFields() throws Exception {
        // 只传 permissionName，缺少 permissionCode（必填字段）
        // 由于控制器没有添加参数验证，数据库会抛出约束违反异常，返回 500
        Map<String, Object> request = new HashMap<>();
        request.put("permissionName", "不完整权限");

        mockMvc.perform(post("/api/v1/permissions")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isInternalServerError());
    }

    private String loginUser(String username, String password) throws Exception {
        Map<String, String> request = new HashMap<>();
        request.put("username", username);
        request.put("password", password);

        String responseContent = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        @SuppressWarnings("unchecked")
        Map<String, Object> response = objectMapper.readValue(responseContent, Map.class);
        return (String) response.get("token");
    }
}
