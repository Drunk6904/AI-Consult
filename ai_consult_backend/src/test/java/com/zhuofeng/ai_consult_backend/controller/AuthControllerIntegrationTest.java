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
import org.springframework.test.web.servlet.MvcResult;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("AuthController 集成测试")
class AuthControllerIntegrationTest extends BaseIntegrationTest {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public void init() {
        userRepository.deleteAll();
        roleRepository.deleteAll();
    }

    @BeforeEach
    public void setUp() {
        userRepository.deleteAll();
        roleRepository.deleteAll();
    }

    @Test
    @DisplayName("测试用户注册 - 成功")
    void testRegister_Success() throws Exception {
        Map<String, String> request = new HashMap<>();
        request.put("username", "newuser");
        request.put("email", "newuser@example.com");
        request.put("password", "password123");

        String responseContent = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        Map<String, Object> response = objectMapper.readValue(responseContent, Map.class);
        assertNotNull(response.get("id"));
        assertEquals("newuser", response.get("username"));
        assertEquals("newuser@example.com", response.get("email"));

        Optional<com.zhuofeng.ai_consult_backend.model.User> savedUser = 
            userRepository.findByUsername("newuser");
        assertTrue(savedUser.isPresent());
        assertTrue(passwordEncoder.matches("password123", savedUser.get().getPassword()));
    }

    @Test
    @DisplayName("测试用户注册 - 缺少必填字段")
    void testRegister_MissingFields() throws Exception {
        Map<String, String> request = new HashMap<>();
        request.put("username", "testuser");

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("测试用户注册 - 用户名已存在")
    void testRegister_UsernameExists() throws Exception {
        com.zhuofeng.ai_consult_backend.model.User existingUser = TestDataFactory.createUser();
        userRepository.save(existingUser);

        Map<String, String> request = new HashMap<>();
        request.put("username", "testuser");
        request.put("email", "another@example.com");
        request.put("password", "password123");

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("测试用户登录 - 成功")
    void testLogin_Success() throws Exception {
        String rawPassword = "password123";
        com.zhuofeng.ai_consult_backend.model.User user = TestDataFactory.createUser();
        user.setPassword(passwordEncoder.encode(rawPassword));
        userRepository.save(user);

        Map<String, String> request = new HashMap<>();
        request.put("username", "testuser");
        request.put("password", rawPassword);

        String responseContent = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        Map<String, Object> response = objectMapper.readValue(responseContent, Map.class);
        assertTrue((Boolean) response.get("success"));
        assertNotNull(response.get("token"));
        
        @SuppressWarnings("unchecked")
        Map<String, Object> userInfo = (Map<String, Object>) response.get("user");
        assertEquals("testuser", userInfo.get("username"));
    }

    @Test
    @DisplayName("测试用户登录 - 密码错误")
    void testLogin_WrongPassword() throws Exception {
        com.zhuofeng.ai_consult_backend.model.User user = TestDataFactory.createUser();
        user.setPassword(passwordEncoder.encode("correctPassword"));
        userRepository.save(user);

        Map<String, String> request = new HashMap<>();
        request.put("username", "testuser");
        request.put("password", "wrongPassword");

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("测试用户登录 - 用户不存在")
    void testLogin_UserNotFound() throws Exception {
        Map<String, String> request = new HashMap<>();
        request.put("username", "nonexistent");
        request.put("password", "password123");

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("测试获取当前用户信息 - 已登录")
    void testGetCurrentUser_Authenticated() throws Exception {
        // 先创建角色
        Role adminRole = TestDataFactory.createAdminRole();
        adminRole = roleRepository.save(adminRole);
        
        com.zhuofeng.ai_consult_backend.model.User user = TestDataFactory.createAdminUser();
        user.setPassword(passwordEncoder.encode("password123"));
        java.util.Set<Role> roles = new java.util.HashSet<>();
        roles.add(adminRole);
        user.setRoles(roles);
        user = userRepository.save(user);

        String token = loginUser("admin", "password123");

        MvcResult result = mockMvc.perform(get("/api/v1/auth/me")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();

        String responseContent = result.getResponse().getContentAsString();
        Map<String, Object> response = objectMapper.readValue(responseContent, Map.class);
        assertEquals("admin", response.get("username"));
        assertEquals("admin@example.com", response.get("email"));
    }

    @Test
    @DisplayName("测试获取当前用户信息 - 未登录")
    void testGetCurrentUser_Unauthenticated() throws Exception {
        mockMvc.perform(get("/api/v1/auth/me"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("测试退出登录")
    void testLogout() throws Exception {
        com.zhuofeng.ai_consult_backend.model.User user = TestDataFactory.createUser();
        user.setPassword(passwordEncoder.encode("password123"));
        userRepository.save(user);

        String token = loginUser("testuser", "password123");

        mockMvc.perform(post("/api/v1/auth/logout")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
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

        Map<String, Object> response = objectMapper.readValue(responseContent, Map.class);
        return (String) response.get("token");
    }
}
