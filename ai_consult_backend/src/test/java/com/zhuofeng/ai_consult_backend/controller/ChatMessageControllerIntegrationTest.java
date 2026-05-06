package com.zhuofeng.ai_consult_backend.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.zhuofeng.ai_consult_backend.common.BaseIntegrationTest;
import com.zhuofeng.ai_consult_backend.common.TestDataFactory;
import com.zhuofeng.ai_consult_backend.model.ChatMessage;
import com.zhuofeng.ai_consult_backend.model.ChatSession;
import com.zhuofeng.ai_consult_backend.model.Role;
import com.zhuofeng.ai_consult_backend.model.User;
import com.zhuofeng.ai_consult_backend.repository.ChatMessageRepository;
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
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("ChatMessageController 集成测试")
class ChatMessageControllerIntegrationTest extends BaseIntegrationTest {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private ChatSessionRepository sessionRepository;

    @Autowired
    private ChatMessageRepository messageRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private final ObjectMapper objectMapper = new ObjectMapper();

    private String authToken;
    private Long testUserId;
    private ChatSession testSession;

    @Override
    public void init() {
        messageRepository.deleteAll();
        sessionRepository.deleteAll();
        userRepository.deleteAll();
        roleRepository.deleteAll();
    }

    @BeforeEach
    public void setUp() throws Exception {
        messageRepository.deleteAll();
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
        
        testSession = TestDataFactory.createChatSession(testUserId);
        testSession = sessionRepository.save(testSession);
        
        ChatMessage message = TestDataFactory.createChatMessage(testSession, "user", "第一条消息");
        messageRepository.save(message);
    }

    @Test
    @DisplayName("测试保存消息 - 成功")
    void testSaveMessage_Success() throws Exception {
        Map<String, Object> request = new HashMap<>();
        request.put("sessionId", testSession.getId());
        request.put("messageId", "msg-" + System.currentTimeMillis());
        request.put("role", "user");
        request.put("content", "This is a test message");
        request.put("messageType", "normal");

        mockMvc.perform(post("/api/v1/chat/messages")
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
                    assertEquals("user", data.get("role"));
                    assertEquals("This is a test message", data.get("content"));
                });
    }

    @Test
    @DisplayName("测试保存消息 - 助手消息")
    void testSaveMessage_Assistant() throws Exception {
        Map<String, Object> request = new HashMap<>();
        request.put("sessionId", testSession.getId());
        request.put("messageId", "msg-" + System.currentTimeMillis());
        request.put("role", "assistant");
        request.put("content", "这是 AI 助手的回复");
        request.put("difyMessageId", "dify-" + System.currentTimeMillis());

        String responseContent = mockMvc.perform(post("/api/v1/chat/messages")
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
        assertEquals("assistant", data.get("role"));
        assertNotNull(data.get("difyMessageId"));
    }

    @Test
    @DisplayName("测试保存消息 - 带来源信息")
    void testSaveMessage_WithSources() throws Exception {
        Map<String, Object> request = new HashMap<>();
        request.put("sessionId", testSession.getId());
        request.put("messageId", "msg-" + System.currentTimeMillis());
        request.put("role", "assistant");
        request.put("content", "这是基于知识库的回答");
        request.put("sources", "[{\"title\": \"文档 1\", \"content\": \"内容片段\"}]");

        String responseContent = mockMvc.perform(post("/api/v1/chat/messages")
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
        assertNotNull(data.get("sources"));
    }

    @Test
    @DisplayName("测试保存消息 - 缺少必填参数")
    void testSaveMessage_MissingParameters() throws Exception {
        Map<String, Object> request = new HashMap<>();
        request.put("sessionId", testSession.getId());
        request.put("role", "user");

        mockMvc.perform(post("/api/v1/chat/messages")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request))
                        .header("Authorization", "Bearer " + authToken))
                .andExpect(status().is5xxServerError());
    }

    @Test
    @DisplayName("测试保存消息 - 会话不存在")
    void testSaveMessage_SessionNotFound() throws Exception {
        Map<String, Object> request = new HashMap<>();
        request.put("sessionId", 999999L);
        request.put("messageId", "msg-" + System.currentTimeMillis());
        request.put("role", "user");
        request.put("content", "测试消息");

        mockMvc.perform(post("/api/v1/chat/messages")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request))
                        .header("Authorization", "Bearer " + authToken))
                .andExpect(status().is5xxServerError());
    }

    @Test
    @DisplayName("测试获取消息 - 通过 ID")
    void testGetMessage_By_Id() throws Exception {
        ChatMessage message = messageRepository.findAll().iterator().next();
        
        mockMvc.perform(get("/api/v1/chat/messages/" + message.getId())
                        .header("Authorization", "Bearer " + authToken))
                .andExpect(status().isOk())
                .andExpect(result -> {
                    String responseContent = result.getResponse().getContentAsString();
                    Map<String, Object> response = objectMapper.readValue(responseContent, Map.class);
                    assertTrue((Boolean) response.get("success"));
                    @SuppressWarnings("unchecked")
                    Map<String, Object> data = (Map<String, Object>) response.get("data");
                    assertNotNull(data.get("id"));
                    assertEquals("user", data.get("role"));
                });
    }

    @Test
    @DisplayName("测试获取消息 - ID 不存在")
    void testGetMessage_NotFound() throws Exception {
        mockMvc.perform(get("/api/v1/chat/messages/999999")
                        .header("Authorization", "Bearer " + authToken))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("测试获取会话消息列表 - 通过会话 ID")
    void testGetMessages_BySessionId() throws Exception {
        mockMvc.perform(get("/api/v1/chat/messages/session/" + testSession.getId())
                        .header("Authorization", "Bearer " + authToken))
                .andExpect(status().isOk())
                .andExpect(result -> {
                    String responseContent = result.getResponse().getContentAsString();
                    Map<String, Object> response = objectMapper.readValue(responseContent, Map.class);
                    assertTrue((Boolean) response.get("success"));
                    @SuppressWarnings("unchecked")
                    List<Map<String, Object>> data = (List<Map<String, Object>>) response.get("data");
                    assertFalse(data.isEmpty());
                });
    }

    @Test
    @DisplayName("测试获取会话消息列表 - 通过 sessionKey")
    void testGetMessages_BySessionKey() throws Exception {
        mockMvc.perform(get("/api/v1/chat/messages/session/key/" + testSession.getSessionKey())
                        .header("Authorization", "Bearer " + authToken))
                .andExpect(status().isOk())
                .andExpect(result -> {
                    String responseContent = result.getResponse().getContentAsString();
                    Map<String, Object> response = objectMapper.readValue(responseContent, Map.class);
                    assertTrue((Boolean) response.get("success"));
                    @SuppressWarnings("unchecked")
                    List<Map<String, Object>> data = (List<Map<String, Object>>) response.get("data");
                    assertFalse(data.isEmpty());
                });
    }

    @Test
    @DisplayName("测试获取会话消息列表 - sessionKey 不存在")
    void testGetMessages_SessionKeyNotFound() throws Exception {
        mockMvc.perform(get("/api/v1/chat/messages/session/key/non-existent-key")
                        .header("Authorization", "Bearer " + authToken))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("测试标记消息为已读")
    void testMarkAsRead() throws Exception {
        ChatMessage message = messageRepository.findAll().iterator().next();
        
        String responseContent = mockMvc.perform(put("/api/v1/chat/messages/" + message.getId() + "/read")
                        .header("Authorization", "Bearer " + authToken))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        Map<String, Object> response = objectMapper.readValue(responseContent, Map.class);
        assertTrue((Boolean) response.get("success"));
        
        ChatMessage updatedMessage = messageRepository.findById(message.getId()).orElse(null);
        assertNotNull(updatedMessage);
        assertTrue(updatedMessage.getIsRead());
    }

    @Test
    @DisplayName("测试标记会话所有消息为已读")
    void testMarkAllAsRead() throws Exception {
        ChatMessage message2 = TestDataFactory.createChatMessage(testSession, "assistant", "第二条消息");
        message2.setIsRead(false);
        messageRepository.save(message2);
        
        String responseContent = mockMvc.perform(put("/api/v1/chat/messages/session/" + testSession.getId() + "/read-all")
                        .header("Authorization", "Bearer " + authToken))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        Map<String, Object> response = objectMapper.readValue(responseContent, Map.class);
        assertTrue((Boolean) response.get("success"));
        
        java.util.List<ChatMessage> messages = messageRepository.findBySessionIdOrderByCreatedAtAsc(testSession.getId());
        for (ChatMessage msg : messages) {
            assertTrue(msg.getIsRead());
        }
    }

    @Test
    @DisplayName("测试标记会话所有消息为已读 - 会话不存在")
    void testMarkAllAsRead_SessionNotFound() throws Exception {
        mockMvc.perform(put("/api/v1/chat/messages/session/999999/read-all")
                        .header("Authorization", "Bearer " + authToken))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("测试删除消息")
    void testDeleteMessage() throws Exception {
        ChatMessage message = messageRepository.findAll().iterator().next();
        Long messageId = message.getId();
        
        String responseContent = mockMvc.perform(delete("/api/v1/chat/messages/" + messageId)
                        .header("Authorization", "Bearer " + authToken))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        Map<String, Object> response = objectMapper.readValue(responseContent, Map.class);
        assertTrue((Boolean) response.get("success"));
        assertFalse(messageRepository.existsById(messageId));
    }

    @Test
    @DisplayName("测试删除会话所有消息")
    void testDeleteMessagesBySession() throws Exception {
        ChatMessage message2 = TestDataFactory.createChatMessage(testSession, "assistant", "第二条消息");
        messageRepository.save(message2);
        
        String responseContent = mockMvc.perform(delete("/api/v1/chat/messages/session/" + testSession.getId())
                        .header("Authorization", "Bearer " + authToken))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        Map<String, Object> response = objectMapper.readValue(responseContent, Map.class);
        assertTrue((Boolean) response.get("success"));
        
        java.util.List<ChatMessage> messages = messageRepository.findBySessionIdOrderByCreatedAtAsc(testSession.getId());
        assertTrue(messages.isEmpty());
    }

    @Test
    @DisplayName("测试保存系统消息")
    void testSaveSystemMessage() throws Exception {
        Map<String, Object> request = new HashMap<>();
        request.put("sessionId", testSession.getId());
        request.put("messageId", "sys-msg-" + System.currentTimeMillis());
        request.put("role", "system");
        request.put("content", "系统通知：会话即将结束");
        request.put("messageType", "system_notice");

        String responseContent = mockMvc.perform(post("/api/v1/chat/messages")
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
        assertEquals("system", data.get("role"));
        assertEquals("system_notice", data.get("messageType"));
    }

    @Test
    @DisplayName("测试保存 AI 历史消息")
    void testSaveAiHistoryMessage() throws Exception {
        Map<String, Object> request = new HashMap<>();
        request.put("sessionId", testSession.getId());
        request.put("messageId", "ai-hist-" + System.currentTimeMillis());
        request.put("role", "assistant");
        request.put("content", "这是 AI 历史消息");
        request.put("messageType", "ai_history");

        String responseContent = mockMvc.perform(post("/api/v1/chat/messages")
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
        assertEquals("ai_history", data.get("messageType"));
    }

    @Test
    @DisplayName("测试保存客服消息")
    void testSaveAgentMessage() throws Exception {
        Map<String, Object> request = new HashMap<>();
        request.put("sessionId", testSession.getId());
        request.put("messageId", "agent-msg-" + System.currentTimeMillis());
        request.put("role", "agent");
        request.put("content", "您好，我是人工客服，很高兴为您服务");

        String responseContent = mockMvc.perform(post("/api/v1/chat/messages")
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
        assertEquals("agent", data.get("role"));
    }

    @Test
    @DisplayName("测试消息角色验证 - 无效角色")
    void testSaveMessage_InvalidRole() throws Exception {
        Map<String, Object> request = new HashMap<>();
        request.put("sessionId", testSession.getId());
        request.put("messageId", "msg-" + System.currentTimeMillis());
        request.put("role", "invalid_role");
        request.put("content", "测试消息");

        mockMvc.perform(post("/api/v1/chat/messages")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request))
                        .header("Authorization", "Bearer " + authToken))
                .andExpect(status().is5xxServerError());
    }

    @Test
    @DisplayName("测试消息类型验证 - 无效类型")
    void testSaveMessage_InvalidMessageType() throws Exception {
        Map<String, Object> request = new HashMap<>();
        request.put("sessionId", testSession.getId());
        request.put("messageId", "msg-" + System.currentTimeMillis());
        request.put("role", "user");
        request.put("content", "测试消息");
        request.put("messageType", "invalid_type");

        mockMvc.perform(post("/api/v1/chat/messages")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request))
                        .header("Authorization", "Bearer " + authToken))
                .andExpect(status().is5xxServerError());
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
