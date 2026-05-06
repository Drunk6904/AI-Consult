package com.zhuofeng.ai_consult_backend.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.zhuofeng.ai_consult_backend.common.BaseIntegrationTest;
import com.zhuofeng.ai_consult_backend.common.TestDataFactory;
import com.zhuofeng.ai_consult_backend.model.Role;
import com.zhuofeng.ai_consult_backend.model.User;
import com.zhuofeng.ai_consult_backend.repository.RoleRepository;
import com.zhuofeng.ai_consult_backend.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("UserController 集成测试")
class UserControllerIntegrationTest extends BaseIntegrationTest {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private final ObjectMapper objectMapper = new ObjectMapper();

    private String adminToken;

    @Override
    public void init() {
        userRepository.deleteAll();
        roleRepository.deleteAll();
    }

    @BeforeEach
    public void setUp() throws java.lang.Exception {
        userRepository.deleteAll();
        roleRepository.deleteAll();

        Role adminRole = TestDataFactory.createAdminRole();
        adminRole = roleRepository.save(adminRole);

        Role userRole = TestDataFactory.createUserRole();
        userRole = roleRepository.save(userRole);

        User admin = TestDataFactory.createAdminUser();
        admin.setPassword(passwordEncoder.encode("admin123"));
        java.util.Set<Role> roles = new java.util.HashSet<>();
        roles.add(adminRole);
        admin.setRoles(roles);
        userRepository.save(admin);

        adminToken = loginUser("admin", "admin123");
    }

    @Test
    @DisplayName("测试获取所有用户列表")
    void testGetUsers() throws Exception {
        User user1 = TestDataFactory.createUser("user1", "user1@example.com");
        user1.setPassword(passwordEncoder.encode("password123"));
        userRepository.save(user1);

        User user2 = TestDataFactory.createUser("user2", "user2@example.com");
        user2.setPassword(passwordEncoder.encode("password123"));
        userRepository.save(user2);

        String responseContent = mockMvc.perform(get("/api/v1/users")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        @SuppressWarnings("unchecked")
        Map<String, Object> response = objectMapper.readValue(responseContent, Map.class);
        assertTrue((Boolean) response.get("success"));
        
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> users = (List<Map<String, Object>>) response.get("data");
        assertTrue(users.size() >= 2);
    }

    @Test
    @DisplayName("测试获取单个用户信息")
    void testGetUser() throws Exception {
        User user = TestDataFactory.createUser("testuser", "test@example.com");
        user.setPassword(passwordEncoder.encode("password123"));
        user = userRepository.save(user);

        String responseContent = mockMvc.perform(get("/api/v1/users/" + user.getId())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        @SuppressWarnings("unchecked")
        Map<String, Object> response = objectMapper.readValue(responseContent, Map.class);
        assertTrue((Boolean) response.get("success"));
        
        @SuppressWarnings("unchecked")
        Map<String, Object> userData = (Map<String, Object>) response.get("data");
        assertEquals("testuser", userData.get("username"));
    }

    @Test
    @DisplayName("测试获取不存在的用户")
    void testGetUser_NotFound() throws Exception {
        mockMvc.perform(get("/api/v1/users/999")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isInternalServerError());
    }

    @Test
    @DisplayName("测试创建用户 - 成功")
    void testCreateUser_Success() throws Exception {
        Map<String, Object> request = new HashMap<>();
        request.put("username", "newuser");
        request.put("email", "newuser@example.com");
        request.put("password", "password123");
        request.put("phone", "13800138000");
        request.put("status", 1);

        String responseContent = mockMvc.perform(post("/api/v1/users")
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
        
        Optional<User> savedUser = userRepository.findByUsername("newuser");
        assertTrue(savedUser.isPresent());
    }

    @Test
    @DisplayName("测试创建用户 - 用户名已存在")
    void testCreateUser_UsernameExists() throws Exception {
        User existingUser = TestDataFactory.createUser();
        existingUser.setPassword(passwordEncoder.encode("password123"));
        userRepository.save(existingUser);

        Map<String, Object> request = new HashMap<>();
        request.put("username", "testuser");
        request.put("email", "another@example.com");
        request.put("password", "password123");

        mockMvc.perform(post("/api/v1/users")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("测试更新用户信息")
    void testUpdateUser() throws Exception {
        User user = TestDataFactory.createUser("testuser", "test@example.com");
        user.setPassword(passwordEncoder.encode("password123"));
        user = userRepository.save(user);

        Map<String, Object> request = new HashMap<>();
        request.put("username", "updateduser");
        request.put("email", "updated@example.com");
        request.put("phone", "13900139000");
        request.put("status", 1);

        String responseContent = mockMvc.perform(put("/api/v1/users/" + user.getId())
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

        Optional<User> updatedUser = userRepository.findById(user.getId());
        assertTrue(updatedUser.isPresent());
        assertEquals("updateduser", updatedUser.get().getUsername());
        assertEquals("updated@example.com", updatedUser.get().getEmail());
    }

    @Test
    @DisplayName("测试删除用户")
    void testDeleteUser() throws Exception {
        User user = TestDataFactory.createUser("testuser", "test@example.com");
        user.setPassword(passwordEncoder.encode("password123"));
        user = userRepository.save(user);

        String responseContent = mockMvc.perform(delete("/api/v1/users/" + user.getId())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        @SuppressWarnings("unchecked")
        Map<String, Object> response = objectMapper.readValue(responseContent, Map.class);
        assertTrue((Boolean) response.get("success"));

        Optional<User> deletedUser = userRepository.findById(user.getId());
        assertFalse(deletedUser.isPresent());
    }

    @Test
    @DisplayName("测试为用户分配角色")
    void testAssignRoles() throws Exception {
        User user = TestDataFactory.createUser("testuser", "test@example.com");
        user.setPassword(passwordEncoder.encode("password123"));
        user = userRepository.save(user);

        Role role1 = TestDataFactory.createRole("角色 1", "ROLE1");
        Role role2 = TestDataFactory.createRole("角色 2", "ROLE2");
        role1 = roleRepository.save(role1);
        role2 = roleRepository.save(role2);

        Map<String, Object> request = new HashMap<>();
        request.put("roleIds", Arrays.asList(role1.getId().intValue(), role2.getId().intValue()));

        String responseContent = mockMvc.perform(post("/api/v1/users/" + user.getId() + "/roles")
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

        Optional<User> updatedUser = userRepository.findById(user.getId());
        assertTrue(updatedUser.isPresent());
        assertEquals(2, updatedUser.get().getRoles().size());
    }

    @Test
    @DisplayName("测试更新用户状态")
    void testUpdateUserStatus() throws Exception {
        User user = TestDataFactory.createUser("testuser", "test@example.com");
        user.setPassword(passwordEncoder.encode("password123"));
        user = userRepository.save(user);

        Map<String, Object> request = new HashMap<>();
        request.put("status", 0);

        String responseContent = mockMvc.perform(put("/api/v1/users/" + user.getId() + "/status")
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

        Optional<User> updatedUser = userRepository.findById(user.getId());
        assertTrue(updatedUser.isPresent());
        assertEquals(0, updatedUser.get().getStatus());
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
