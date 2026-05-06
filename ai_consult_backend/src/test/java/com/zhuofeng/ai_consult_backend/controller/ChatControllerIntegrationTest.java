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
import org.springframework.test.web.servlet.MvcResult;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("ChatController 集成测试")
class ChatControllerIntegrationTest extends BaseIntegrationTest {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private final ObjectMapper objectMapper = new ObjectMapper();

    private String authToken;

    @Override
    public void init() {
        userRepository.deleteAll();
        roleRepository.deleteAll();
    }

    @BeforeEach
    public void setUp() throws Exception {
        userRepository.deleteAll();
        roleRepository.deleteAll();
        
        Role adminRole = TestDataFactory.createAdminRole();
        adminRole = roleRepository.save(adminRole);
        
        User user = TestDataFactory.createAdminUser();
        user.setPassword(passwordEncoder.encode("password123"));
        java.util.Set<Role> roles = new java.util.HashSet<>();
        roles.add(adminRole);
        user.setRoles(roles);
        userRepository.save(user);
        
        authToken = loginUser("admin", "password123");
    }

    @Test
    @DisplayName("测试聊天接口 - 空查询参数")
    void testChat_EmptyQuery() throws Exception {
        Map<String, Object> request = new HashMap<>();
        request.put("query", "");
        request.put("user", "test-user");
        request.put("session_id", "test-session");

        String responseContent = mockMvc.perform(post("/api/v1/chat/completions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andReturn()
                .getResponse()
                .getContentAsString();

        Map<String, Object> response = objectMapper.readValue(responseContent, Map.class);
        assertFalse((Boolean) response.get("success"));
        assertNotNull(response.get("message"));
    }

    @Test
    @DisplayName("测试聊天接口 - 缺少查询参数")
    void testChat_MissingQuery() throws Exception {
        Map<String, Object> request = new HashMap<>();
        request.put("user", "test-user");
        request.put("session_id", "test-session");

        String responseContent = mockMvc.perform(post("/api/v1/chat/completions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andReturn()
                .getResponse()
                .getContentAsString();

        Map<String, Object> response = objectMapper.readValue(responseContent, Map.class);
        assertFalse((Boolean) response.get("success"));
        assertNotNull(response.get("message"));
    }

    @Test
    @DisplayName("测试聊天接口 - 匿名用户")
    void testChat_AnonymousUser() throws Exception {
        Map<String, Object> request = new HashMap<>();
        request.put("query", "你好，请问有什么可以帮助你的？");
        request.put("session_id", "test-session-" + System.currentTimeMillis());

        mockMvc.perform(post("/api/v1/chat/completions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().is5xxServerError());
    }

    @Test
    @DisplayName("测试聊天接口 - 已认证用户")
    void testChat_AuthenticatedUser() throws Exception {
        Map<String, Object> request = new HashMap<>();
        request.put("query", "你好，请问有什么可以帮助你的？");
        request.put("session_id", "test-session-" + System.currentTimeMillis());

        mockMvc.perform(post("/api/v1/chat/completions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request))
                        .header("Authorization", "Bearer " + authToken))
                .andExpect(status().is5xxServerError());
    }

    @Test
    @DisplayName("测试流式聊天接口 - Flux 版本")
    void testChatStreaming_Flux() throws Exception {
        Map<String, Object> request = new HashMap<>();
        request.put("query", "你好");
        request.put("session_id", "test-session-" + System.currentTimeMillis());

        mockMvc.perform(post("/api/v1/chat/completions/stream")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request))
                        .accept(MediaType.TEXT_EVENT_STREAM))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("测试流式聊天接口 - SseEmitter 版本")
    void testChatStreaming_SseEmitter() throws Exception {
        Map<String, Object> request = new HashMap<>();
        request.put("query", "你好");
        request.put("session_id", "test-session-" + System.currentTimeMillis());

        mockMvc.perform(post("/api/v1/chat/completions/stream-emitter")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request))
                        .header("Authorization", "Bearer " + authToken))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("测试流式聊天接口 - 空查询")
    void testChatStreaming_EmptyQuery() throws Exception {
        Map<String, Object> request = new HashMap<>();
        request.put("query", "");
        request.put("session_id", "test-session");

        mockMvc.perform(post("/api/v1/chat/completions/stream")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("测试获取配置接口")
    void testGetConfig() throws Exception {
        String responseContent = mockMvc.perform(post("/api/v1/chat/config")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        Map<String, Object> response = objectMapper.readValue(responseContent, Map.class);
        assertTrue((Boolean) response.get("success"));
        
        @SuppressWarnings("unchecked")
        Map<String, Object> data = (Map<String, Object>) response.get("data");
        assertNotNull(data.get("workflow_type"));
        assertNotNull(data.get("supported_types"));
        assertNotNull(data.get("streaming_enabled"));
        assertNotNull(data.get("streaming_timeout"));
        assertNotNull(data.get("streaming_retry_max"));
    }

    @Test
    @DisplayName("测试聊天接口 - 带 conversation_id 参数")
    void testChat_WithConversationId() throws Exception {
        Map<String, Object> request = new HashMap<>();
        request.put("query", "你好");
        request.put("session_id", "test-session-" + System.currentTimeMillis());
        request.put("conversation_id", "123e4567-e89b-12d3-a456-426614174000");

        String responseContent = mockMvc.perform(post("/api/v1/chat/completions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request))
                        .header("Authorization", "Bearer " + authToken))
                .andExpect(status().is5xxServerError())
                .andReturn()
                .getResponse()
                .getContentAsString();

        Map<String, Object> response = objectMapper.readValue(responseContent, Map.class);
        assertFalse((Boolean) response.get("success"));
    }

    @Test
    @DisplayName("测试聊天接口 - 无效 UUID 格式的 conversation_id")
    void testChat_InvalidConversationId() throws Exception {
        Map<String, Object> request = new HashMap<>();
        request.put("query", "你好");
        request.put("session_id", "test-session-" + System.currentTimeMillis());
        request.put("conversation_id", "invalid-uuid");

        String responseContent = mockMvc.perform(post("/api/v1/chat/completions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request))
                        .header("Authorization", "Bearer " + authToken))
                .andExpect(status().is5xxServerError())
                .andReturn()
                .getResponse()
                .getContentAsString();

        Map<String, Object> response = objectMapper.readValue(responseContent, Map.class);
        assertFalse((Boolean) response.get("success"));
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
