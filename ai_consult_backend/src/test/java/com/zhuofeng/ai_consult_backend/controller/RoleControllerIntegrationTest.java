package com.zhuofeng.ai_consult_backend.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.zhuofeng.ai_consult_backend.common.BaseIntegrationTest;
import com.zhuofeng.ai_consult_backend.common.TestDataFactory;
import com.zhuofeng.ai_consult_backend.model.Role;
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

@DisplayName("RoleController 集成测试")
class RoleControllerIntegrationTest extends BaseIntegrationTest {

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
        roleRepository.deleteAll();
        userRepository.deleteAll();
    }

    @BeforeEach
    public void setUp() throws java.lang.Exception {
        // 先清除用户，再清除角色，避免外键约束问题
        userRepository.deleteAll();
        roleRepository.deleteAll();

        Role adminRole = TestDataFactory.createAdminRole();
        adminRole = roleRepository.save(adminRole);

        com.zhuofeng.ai_consult_backend.model.User admin = TestDataFactory.createAdminUser();
        admin.setPassword(passwordEncoder.encode("admin123"));
        java.util.Set<Role> roles = new java.util.HashSet<>();
        roles.add(adminRole);
        admin.setRoles(roles);
        userRepository.save(admin);

        adminToken = loginUser("admin", "admin123");
    }

    @Test
    @DisplayName("测试获取所有角色列表")
    void testGetRoles() throws Exception {
        Role role1 = TestDataFactory.createRole("角色 1", "ROLE1");
        Role role2 = TestDataFactory.createRole("角色 2", "ROLE2");
        roleRepository.save(role1);
        roleRepository.save(role2);

        String responseContent = mockMvc.perform(get("/api/v1/roles")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        @SuppressWarnings("unchecked")
        Map<String, Object> response = objectMapper.readValue(responseContent, Map.class);
        assertTrue((Boolean) response.get("success"));
        
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> roles = (List<Map<String, Object>>) response.get("data");
        assertTrue(roles.size() >= 2);
    }

    @Test
    @DisplayName("测试获取单个角色信息")
    void testGetRole() throws Exception {
        Role role = TestDataFactory.createRole("测试角色", "TEST_ROLE");
        role = roleRepository.save(role);

        String responseContent = mockMvc.perform(get("/api/v1/roles/" + role.getId())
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
        Map<String, Object> roleData = (Map<String, Object>) response.get("data");
        assertEquals("测试角色", roleData.get("roleName"));
        assertEquals("TEST_ROLE", roleData.get("roleCode"));
    }

    @Test
    @DisplayName("测试获取不存在的角色")
    void testGetRole_NotFound() throws Exception {
        mockMvc.perform(get("/api/v1/roles/999")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isInternalServerError());
    }

    @Test
    @DisplayName("测试创建角色 - 成功")
    void testCreateRole_Success() throws Exception {
        Map<String, Object> request = new HashMap<>();
        request.put("roleName", "新角色");
        request.put("roleCode", "NEW_ROLE");
        request.put("description", "新角色描述");
        request.put("status", 1);

        String responseContent = mockMvc.perform(post("/api/v1/roles")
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

        Optional<Role> savedRole = roleRepository.findByRoleCode("NEW_ROLE");
        assertTrue(savedRole.isPresent());
        assertEquals("新角色", savedRole.get().getRoleName());
    }

    @Test
    @DisplayName("测试创建角色 - 角色代码已存在")
    void testCreateRole_CodeExists() throws Exception {
        Role existingRole = TestDataFactory.createRole("现有角色", "EXISTING_ROLE");
        roleRepository.save(existingRole);

        Map<String, Object> request = new HashMap<>();
        request.put("roleName", "重复角色");
        request.put("roleCode", "EXISTING_ROLE");
        request.put("description", "重复描述");
        request.put("status", 1);

        mockMvc.perform(post("/api/v1/roles")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("测试更新角色信息")
    void testUpdateRole() throws Exception {
        Role role = TestDataFactory.createRole("原角色", "ORIGINAL_ROLE");
        role = roleRepository.save(role);

        Map<String, Object> request = new HashMap<>();
        request.put("roleName", "更新后的角色");
        request.put("roleCode", "UPDATED_ROLE");
        request.put("description", "更新后的描述");
        request.put("status", 0);

        String responseContent = mockMvc.perform(put("/api/v1/roles/" + role.getId())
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

        Optional<Role> updatedRole = roleRepository.findById(role.getId());
        assertTrue(updatedRole.isPresent());
        assertEquals("更新后的角色", updatedRole.get().getRoleName());
        assertEquals("UPDATED_ROLE", updatedRole.get().getRoleCode());
        assertEquals(0, updatedRole.get().getStatus());
    }

    @Test
    @DisplayName("测试更新不存在的角色")
    void testUpdateRole_NotFound() throws Exception {
        Map<String, Object> request = new HashMap<>();
        request.put("roleName", "测试角色");
        request.put("roleCode", "TEST_ROLE");

        mockMvc.perform(put("/api/v1/roles/999")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isInternalServerError());
    }

    @Test
    @DisplayName("测试删除角色")
    void testDeleteRole() throws Exception {
        Role role = TestDataFactory.createRole("待删除角色", "DELETE_ROLE");
        role = roleRepository.save(role);

        String responseContent = mockMvc.perform(delete("/api/v1/roles/" + role.getId())
                        .header("Authorization", "Bearer " + adminToken)
                        .accept("application/json;charset=UTF-8"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString(java.nio.charset.StandardCharsets.UTF_8);

        @SuppressWarnings("unchecked")
        Map<String, Object> response = objectMapper.readValue(responseContent, Map.class);
        assertTrue((Boolean) response.get("success"));
        assertEquals("角色删除成功", response.get("message"));

        Optional<Role> deletedRole = roleRepository.findById(role.getId());
        assertFalse(deletedRole.isPresent());
    }

    @Test
    @DisplayName("测试删除不存在的角色")
    void testDeleteRole_NotFound() throws Exception {
        // 删除不存在的角色会成功，因为 deleteById 不会检查是否存在
        mockMvc.perform(delete("/api/v1/roles/999")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("测试创建角色 - 缺少必填字段")
    void testCreateRole_MissingFields() throws Exception {
        Map<String, Object> request = new HashMap<>();
        request.put("roleName", "不完整角色");

        mockMvc.perform(post("/api/v1/roles")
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
