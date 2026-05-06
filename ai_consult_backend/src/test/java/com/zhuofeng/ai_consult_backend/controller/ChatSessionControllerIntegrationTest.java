package com.zhuofeng.ai_consult_backend.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.zhuofeng.ai_consult_backend.common.BaseIntegrationTest;
import com.zhuofeng.ai_consult_backend.common.TestDataFactory;
import com.zhuofeng.ai_consult_backend.model.ChatSession;
import com.zhuofeng.ai_consult_backend.model.Role;
import com.zhuofeng.ai_consult_backend.model.User;
import com.zhuofeng.ai_consult_backend.repository.ChatSessionRepository;
import com.zhuofeng.ai_consult_backend.repository.RoleRepository;
import com.zhuofeng.ai_consult_backend.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("ChatSessionController 集成测试")
class ChatSessionControllerIntegrationTest extends BaseIntegrationTest {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private ChatSessionRepository sessionRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private final ObjectMapper objectMapper = new ObjectMapper();

    private String authToken;
    private Long testUserId;

    @Override
    public void init() {
        sessionRepository.deleteAll();
        userRepository.deleteAll();
        roleRepository.deleteAll();
    }

    @BeforeEach
    public void setUp() throws Exception {
        sessionRepository.deleteAll();
        userRepository.deleteAll();
        roleRepository.deleteAll();
        
        Role userRole = TestDataFactory.createUserRole();
        userRole = roleRepository.save(userRole);
        
        User user = TestDataFactory.createUser("testuser", "test@example.com");
        user.setPassword(passwordEncoder.encode("password123"));
        java.util.Set<Role> roles = new java.util.HashSet<>();
        roles.add(userRole);
        user.setRoles(roles);
        user = userRepository.save(user);
        testUserId = user.getId();
        
        authToken = loginUser("testuser", "password123");
        
        ChatSession session = TestDataFactory.createChatSession(testUserId);
        sessionRepository.save(session);
    }

    @Test
    @DisplayName("测试创建会话 - 成功")
    void testCreateSession_Success() throws Exception {
        long timestamp = System.currentTimeMillis();
        Map<String, Object> request = new HashMap<>();
        request.put("sessionKey", "test-session-key-" + timestamp);
        request.put("title", "Test Session");
        request.put("difyConversationId", "123e4567-e89b-12d3-a456-426614174000");

        mockMvc.perform(post("/api/v1/chat/sessions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request))
                        .header("Authorization", "Bearer " + authToken))
                .andExpect(status().isOk())
                .andExpect(result -> {
                    String responseContent = result.getResponse().getContentAsString();
                    Map<String, Object> response = objectMapper.readValue(responseContent, Map.class);
                    assertTrue((Boolean) response.get("success"));
                    @SuppressWarnings("unchecked")
                    Map<String, Object> data = (Map<String, Object>) response.get("data");
                    assertNotNull(data.get("id"));
                    assertEquals("test-session-key-" + timestamp, data.get("sessionKey"));
                    assertEquals("Test Session", data.get("title"));
                });
    }

    @Test
    @DisplayName("测试创建会话 - 缺少 sessionKey")
    void testCreateSession_MissingSessionKey() throws Exception {
        Map<String, Object> request = new HashMap<>();
        request.put("title", "测试会话");

        String responseContent = mockMvc.perform(post("/api/v1/chat/sessions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request))
                        .header("Authorization", "Bearer " + authToken))
                .andExpect(status().isBadRequest())
                .andReturn()
                .getResponse()
                .getContentAsString();

        Map<String, Object> response = objectMapper.readValue(responseContent, Map.class);
        assertFalse((Boolean) response.get("success"));
        assertNotNull(response.get("message"));
    }

    @Test
    @DisplayName("测试创建会话 - 空 sessionKey")
    void testCreateSession_EmptySessionKey() throws Exception {
        Map<String, Object> request = new HashMap<>();
        request.put("sessionKey", "");
        request.put("title", "测试会话");

        String responseContent = mockMvc.perform(post("/api/v1/chat/sessions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request))
                        .header("Authorization", "Bearer " + authToken))
                .andExpect(status().isBadRequest())
                .andReturn()
                .getResponse()
                .getContentAsString();

        Map<String, Object> response = objectMapper.readValue(responseContent, Map.class);
        assertFalse((Boolean) response.get("success"));
    }

    @Test
    @DisplayName("测试获取会话 - 通过 ID")
    void testGetSession_By_Id() throws Exception {
        ChatSession session = sessionRepository.findAll().iterator().next();
        
        mockMvc.perform(get("/api/v1/chat/sessions/" + session.getId())
                        .header("Authorization", "Bearer " + authToken))
                .andExpect(status().isOk())
                .andExpect(result -> {
                    String responseContent = result.getResponse().getContentAsString();
                    Map<String, Object> response = objectMapper.readValue(responseContent, Map.class);
                    assertTrue((Boolean) response.get("success"));
                    @SuppressWarnings("unchecked")
                    Map<String, Object> data = (Map<String, Object>) response.get("data");
                    assertNotNull(data.get("id"));
                    assertEquals(session.getSessionKey(), data.get("sessionKey"));
                });
    }

    @Test
    @DisplayName("测试获取会话 - ID 不存在")
    void testGetSession_NotFound() throws Exception {
        mockMvc.perform(get("/api/v1/chat/sessions/999999")
                        .header("Authorization", "Bearer " + authToken))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("测试获取会话 - 通过 sessionKey")
    void testGetSession_BySessionKey() throws Exception {
        ChatSession session = sessionRepository.findAll().iterator().next();
        
        String responseContent = mockMvc.perform(get("/api/v1/chat/sessions/key/" + session.getSessionKey())
                        .header("Authorization", "Bearer " + authToken))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        Map<String, Object> response = objectMapper.readValue(responseContent, Map.class);
        assertTrue((Boolean) response.get("success"));
        
        @SuppressWarnings("unchecked")
        Map<String, Object> data = (Map<String, Object>) response.get("data");
        assertEquals(session.getSessionKey(), data.get("sessionKey"));
    }

    @Test
    @DisplayName("测试获取用户会话列表")
    void testGetSessions_ByUserId() throws Exception {
        String responseContent = mockMvc.perform(get("/api/v1/chat/sessions")
                        .param("userId", testUserId.toString())
                        .header("Authorization", "Bearer " + authToken))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        Map<String, Object> response = objectMapper.readValue(responseContent, Map.class);
        assertTrue((Boolean) response.get("success"));
        
        @SuppressWarnings("unchecked")
        java.util.List<Map<String, Object>> data = (java.util.List<Map<String, Object>>) response.get("data");
        assertFalse(data.isEmpty());
    }

    @Test
    @DisplayName("测试获取用户会话列表 - 分页")
    void testGetSessions_WithPagination() throws Exception {
        String responseContent = mockMvc.perform(get("/api/v1/chat/sessions")
                        .param("userId", testUserId.toString())
                        .param("page", "0")
                        .param("size", "10")
                        .header("Authorization", "Bearer " + authToken))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        Map<String, Object> response = objectMapper.readValue(responseContent, Map.class);
        assertTrue((Boolean) response.get("success"));
        assertNotNull(response.get("total"));
        assertNotNull(response.get("page"));
        assertNotNull(response.get("size"));
    }

    @Test
    @DisplayName("测试获取活跃会话列表")
    void testGetActiveSessions() throws Exception {
        String responseContent = mockMvc.perform(get("/api/v1/chat/sessions/active")
                        .param("userId", testUserId.toString())
                        .header("Authorization", "Bearer " + authToken))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        Map<String, Object> response = objectMapper.readValue(responseContent, Map.class);
        assertTrue((Boolean) response.get("success"));
    }

    @Test
    @DisplayName("测试更新会话")
    void testUpdateSession() throws Exception {
        ChatSession session = sessionRepository.findAll().iterator().next();
        
        Map<String, Object> request = new HashMap<>();
        request.put("title", "Updated Session Title");
        request.put("difyConversationId", "new-conversation-id");

        mockMvc.perform(put("/api/v1/chat/sessions/" + session.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request))
                        .header("Authorization", "Bearer " + authToken))
                .andExpect(status().isOk())
                .andExpect(result -> {
                    String responseContent = result.getResponse().getContentAsString();
                    Map<String, Object> response = objectMapper.readValue(responseContent, Map.class);
                    assertTrue((Boolean) response.get("success"));
                    @SuppressWarnings("unchecked")
                    Map<String, Object> data = (Map<String, Object>) response.get("data");
                    assertEquals("Updated Session Title", data.get("title"));
                });
    }

    @Test
    @DisplayName("测试删除会话 - 通过 ID")
    void testDeleteSession_By_Id() throws Exception {
        ChatSession session = sessionRepository.findAll().iterator().next();
        
        String responseContent = mockMvc.perform(delete("/api/v1/chat/sessions/" + session.getId())
                        .header("Authorization", "Bearer " + authToken))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        Map<String, Object> response = objectMapper.readValue(responseContent, Map.class);
        assertTrue((Boolean) response.get("success"));
        assertFalse(sessionRepository.existsById(session.getId()));
    }

    @Test
    @DisplayName("测试删除会话 - 通过 sessionKey")
    void testDeleteSession_BySessionKey() throws Exception {
        ChatSession session = sessionRepository.findAll().iterator().next();
        
        String responseContent = mockMvc.perform(delete("/api/v1/chat/sessions/key/" + session.getSessionKey())
                        .header("Authorization", "Bearer " + authToken))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        Map<String, Object> response = objectMapper.readValue(responseContent, Map.class);
        assertTrue((Boolean) response.get("success"));
    }

    @Test
    @DisplayName("测试切换会话模式 - 切换到人工客服")
    void testSwitchSessionMode_ToHuman() throws Exception {
        ChatSession session = sessionRepository.findAll().iterator().next();
        
        Map<String, Object> request = new HashMap<>();
        request.put("sessionMode", "human");

        String responseContent = mockMvc.perform(post("/api/v1/chat/sessions/" + session.getId() + "/switch-mode")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request))
                        .header("Authorization", "Bearer " + authToken))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        Map<String, Object> response = objectMapper.readValue(responseContent, Map.class);
        assertTrue((Boolean) response.get("success"));
        
        @SuppressWarnings("unchecked")
        Map<String, Object> data = (Map<String, Object>) response.get("data");
        assertEquals("human", data.get("sessionMode"));
    }

    @Test
    @DisplayName("测试切换会话模式 - 切换到 AI")
    void testSwitchSessionMode_ToAi() throws Exception {
        ChatSession session = sessionRepository.findAll().iterator().next();
        session.setSessionMode("human");
        sessionRepository.save(session);
        
        Map<String, Object> request = new HashMap<>();
        request.put("sessionMode", "ai");

        String responseContent = mockMvc.perform(post("/api/v1/chat/sessions/" + session.getId() + "/switch-mode")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request))
                        .header("Authorization", "Bearer " + authToken))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        Map<String, Object> response = objectMapper.readValue(responseContent, Map.class);
        assertTrue((Boolean) response.get("success"));
        
        @SuppressWarnings("unchecked")
        Map<String, Object> data = (Map<String, Object>) response.get("data");
        assertEquals("ai", data.get("sessionMode"));
    }

    @Test
    @DisplayName("测试切换会话模式 - 无效模式")
    void testSwitchSessionMode_InvalidMode() throws Exception {
        ChatSession session = sessionRepository.findAll().iterator().next();
        
        Map<String, Object> request = new HashMap<>();
        request.put("sessionMode", "invalid_mode");

        mockMvc.perform(post("/api/v1/chat/sessions/" + session.getId() + "/switch-mode")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request))
                        .header("Authorization", "Bearer " + authToken))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("测试切换会话模式 - 缺少模式参数")
    void testSwitchSessionMode_MissingMode() throws Exception {
        ChatSession session = sessionRepository.findAll().iterator().next();
        
        Map<String, Object> request = new HashMap<>();

        mockMvc.perform(post("/api/v1/chat/sessions/" + session.getId() + "/switch-mode")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request))
                        .header("Authorization", "Bearer " + authToken))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("测试插入系统消息")
    void testInsertSystemMessage() throws Exception {
        ChatSession session = sessionRepository.findAll().iterator().next();
        
        Map<String, Object> request = new HashMap<>();
        request.put("sessionId", session.getId());
        request.put("content", "This is a system message");
        request.put("messageType", "system_notice");

        mockMvc.perform(post("/api/v1/chat/sessions/system-message")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request))
                        .header("Authorization", "Bearer " + authToken))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("测试插入系统消息 - 缺少内容")
    void testInsertSystemMessage_MissingContent() throws Exception {
        ChatSession session = sessionRepository.findAll().iterator().next();
        
        Map<String, Object> request = new HashMap<>();
        request.put("sessionId", session.getId());

        mockMvc.perform(post("/api/v1/chat/sessions/system-message")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request))
                        .header("Authorization", "Bearer " + authToken))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("测试插入系统消息 - 空内容")
    void testInsertSystemMessage_EmptyContent() throws Exception {
        ChatSession session = sessionRepository.findAll().iterator().next();
        
        Map<String, Object> request = new HashMap<>();
        request.put("sessionId", session.getId());
        request.put("content", "");

        mockMvc.perform(post("/api/v1/chat/sessions/system-message")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request))
                        .header("Authorization", "Bearer " + authToken))
                .andExpect(status().isBadRequest());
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
