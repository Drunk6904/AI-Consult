package com.zhuofeng.ai_consult_backend.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.zhuofeng.ai_consult_backend.common.BaseControllerTest;
import com.zhuofeng.ai_consult_backend.common.TestDataFactory;
import com.zhuofeng.ai_consult_backend.model.*;
import com.zhuofeng.ai_consult_backend.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("CustomerServiceController 接口测试")
class CustomerServiceControllerTest extends BaseControllerTest {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private TransferRecordRepository transferRecordRepository;

    @Autowired
    private CustomerServiceMessageRepository messageRepository;

    @Autowired
    private AgentStatusRepository agentStatusRepository;

    @Autowired
    private ChatSessionRepository chatSessionRepository;

    @Autowired
    private ChatMessageRepository chatMessageRepository;

    private final ObjectMapper objectMapper = new ObjectMapper();

    private String userToken;
    private String agentToken;
    private String adminToken;
    private User testUser;
    private User testAgent;
    private User testAdmin;

    @BeforeEach
    public void setUp() throws Exception {
        chatMessageRepository.deleteAll();
        chatSessionRepository.deleteAll();
        messageRepository.deleteAll();
        transferRecordRepository.deleteAll();
        agentStatusRepository.deleteAll();
        userRepository.deleteAll();
        roleRepository.deleteAll();

        Role userRole = TestDataFactory.createUserRole();
        userRole = roleRepository.save(userRole);

        Role agentRole = TestDataFactory.createRole("客服", "AGENT");
        agentRole = roleRepository.save(agentRole);

        Role adminRole = TestDataFactory.createAdminRole();
        adminRole = roleRepository.save(adminRole);

        testUser = TestDataFactory.createUser("testuser", "test@example.com");
        testUser.setPassword(passwordEncoder.encode("password123"));
        java.util.Set<Role> userRoles = new java.util.HashSet<>();
        userRoles.add(userRole);
        testUser.setRoles(userRoles);
        testUser = userRepository.save(testUser);

        testAgent = TestDataFactory.createUser("agent", "agent@example.com");
        testAgent.setPassword(passwordEncoder.encode("password123"));
        java.util.Set<Role> agentRoles = new java.util.HashSet<>();
        agentRoles.add(agentRole);
        testAgent.setRoles(agentRoles);
        testAgent = userRepository.save(testAgent);

        testAdmin = TestDataFactory.createUser("admin", "admin@example.com");
        testAdmin.setPassword(passwordEncoder.encode("password123"));
        java.util.Set<Role> adminRoles = new java.util.HashSet<>();
        adminRoles.add(adminRole);
        testAdmin.setRoles(adminRoles);
        testAdmin = userRepository.save(testAdmin);

        userToken = loginUser("testuser", "password123");
        agentToken = loginUser("agent", "password123");
        adminToken = loginUser("admin", "password123");
    }

    @Test
    @DisplayName("GET /session/current - 获取当前会话 - 无会话")
    void testGetCurrentSession_NoSession() throws Exception {
        String responseContent = mockMvc.perform(get("/api/v1/customer-service/session/current")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        Map<String, Object> response = objectMapper.readValue(responseContent, Map.class);
        assertEquals(200, ((Number) response.get("code")).intValue());

        @SuppressWarnings("unchecked")
        Map<String, Object> data = (Map<String, Object>) response.get("data");
        assertNull(data);
    }

    @Test
    @DisplayName("GET /session/current - 获取当前会话 - 有会话")
    void testGetCurrentSession_HasSession() throws Exception {
        TransferRecord record = new TransferRecord();
        record.setUserId(testUser.getId());
        record.setReason("需要帮助");
        record.setStatus(1);
        record.setToAgentId(testAgent.getId());
        record.setAiHistory("[{\"role\":\"user\",\"content\":\"你好\"}]");
        record.setSessionStatus("active");
        record = transferRecordRepository.save(record);

        String responseContent = mockMvc.perform(get("/api/v1/customer-service/session/current")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        Map<String, Object> response = objectMapper.readValue(responseContent, Map.class);
        assertEquals(200, ((Number) response.get("code")).intValue());

        @SuppressWarnings("unchecked")
        Map<String, Object> data = (Map<String, Object>) response.get("data");
        assertNotNull(data);
        assertEquals(record.getId(), Long.valueOf(data.get("recordId").toString()));
        assertEquals(1, ((Number) data.get("status")).intValue());
        assertNotNull(data.get("aiHistory"));
    }

    @Test
    @DisplayName("GET /session/current - 未登录")
    void testGetCurrentSession_Unauthorized() throws Exception {
        mockMvc.perform(get("/api/v1/customer-service/session/current"))
                .andExpect(status().is4xxClientError());
    }

    @Test
    @DisplayName("POST /request - 请求转人工 - 成功")
    void testRequestTransfer_Success() throws Exception {
        Map<String, Object> request = new HashMap<>();
        request.put("reason", "问题需要人工处理");
        request.put("aiHistory", "[{\"role\":\"user\",\"content\":\"你好\"}]");

        String responseContent = mockMvc.perform(post("/api/v1/customer-service/request")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request))
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        Map<String, Object> response = objectMapper.readValue(responseContent, Map.class);
        assertEquals(200, ((Number) response.get("code")).intValue());

        @SuppressWarnings("unchecked")
        Map<String, Object> data = (Map<String, Object>) response.get("data");
        assertNotNull(data);
        assertFalse((Boolean) data.get("exists"));
        assertNotNull(data.get("recordId"));
        assertNotNull(data.get("sessionId"));
    }

    @Test
    @DisplayName("POST /request - 请求转人工 - 重复请求")
    void testRequestTransfer_Duplicate() throws Exception {
        TransferRecord existingRecord = new TransferRecord();
        existingRecord.setUserId(testUser.getId());
        existingRecord.setReason("第一次请求");
        existingRecord.setStatus(1);
        existingRecord.setToAgentId(testAgent.getId());
        existingRecord = transferRecordRepository.save(existingRecord);

        Map<String, Object> request = new HashMap<>();
        request.put("reason", "第二次请求");

        String responseContent = mockMvc.perform(post("/api/v1/customer-service/request")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request))
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        Map<String, Object> response = objectMapper.readValue(responseContent, Map.class);
        assertEquals(200, ((Number) response.get("code")).intValue());

        @SuppressWarnings("unchecked")
        Map<String, Object> data = (Map<String, Object>) response.get("data");
        assertNotNull(data);
        assertTrue((Boolean) data.get("exists"));
        assertEquals(existingRecord.getId(), Long.valueOf(data.get("recordId").toString()));
    }

    @Test
    @DisplayName("POST /grab/{recordId} - 抢单 - 成功")
    void testGrabRequest_Success() throws Exception {
        TransferRecord record = new TransferRecord();
        record.setUserId(testUser.getId());
        record.setReason("测试请求");
        record.setStatus(0);
        record.setSessionStatus("waiting");
        record = transferRecordRepository.save(record);

        String responseContent = mockMvc.perform(post("/api/v1/customer-service/grab/" + record.getId())
                        .header("Authorization", "Bearer " + agentToken))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        Map<String, Object> response = objectMapper.readValue(responseContent, Map.class);
        assertEquals(200, ((Number) response.get("code")).intValue());
    }

    @Test
    @DisplayName("POST /grab/{recordId} - 抢单 - 记录不存在")
    void testGrabRequest_NotFound() throws Exception {
        String responseContent = mockMvc.perform(post("/api/v1/customer-service/grab/999999")
                        .header("Authorization", "Bearer " + agentToken))
                .andExpect(status().is4xxClientError())
                .andReturn()
                .getResponse()
                .getContentAsString();

        Map<String, Object> response = objectMapper.readValue(responseContent, Map.class);
        assertNotNull(response.get("message"));
    }

    @Test
    @DisplayName("POST /grab/{recordId} - 抢单 - 已被处理")
    void testGrabRequest_AlreadyProcessed() throws Exception {
        TransferRecord record = new TransferRecord();
        record.setUserId(testUser.getId());
        record.setReason("测试请求");
        record.setStatus(1);
        record.setToAgentId(testAgent.getId());
        record = transferRecordRepository.save(record);

        String responseContent = mockMvc.perform(post("/api/v1/customer-service/grab/" + record.getId())
                        .header("Authorization", "Bearer " + agentToken))
                .andExpect(status().is4xxClientError())
                .andReturn()
                .getResponse()
                .getContentAsString();

        Map<String, Object> response = objectMapper.readValue(responseContent, Map.class);
        assertNotNull(response.get("message"));
    }

    @Test
    @DisplayName("POST /complete/{recordId} - 结束会话 - 成功")
    void testCompleteRequest_Success() throws Exception {
        TransferRecord record = new TransferRecord();
        record.setUserId(testUser.getId());
        record.setReason("测试请求");
        record.setStatus(1);
        record.setToAgentId(testAgent.getId());
        record = transferRecordRepository.save(record);

        String responseContent = mockMvc.perform(post("/api/v1/customer-service/complete/" + record.getId())
                        .header("Authorization", "Bearer " + agentToken))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        Map<String, Object> response = objectMapper.readValue(responseContent, Map.class);
        assertEquals(200, ((Number) response.get("code")).intValue());

        TransferRecord updatedRecord = transferRecordRepository.findById(record.getId()).orElse(null);
        assertNotNull(updatedRecord);
        assertEquals(2, updatedRecord.getStatus());
    }

    @Test
    @DisplayName("POST /complete/{recordId} - 结束会话 - 权限不足")
    void testCompleteRequest_Forbidden() throws Exception {
        TransferRecord record = new TransferRecord();
        record.setUserId(testUser.getId());
        record.setReason("测试请求");
        record.setStatus(1);
        record.setToAgentId(testAgent.getId());
        record = transferRecordRepository.save(record);

        mockMvc.perform(post("/api/v1/customer-service/complete/" + record.getId())
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().is5xxServerError());
    }

    @Test
    @DisplayName("PUT /agents/status - 更新客服状态 - 权限不足")
    void testUpdateAgentStatus_Forbidden() throws Exception {
        Map<String, String> request = new HashMap<>();
        request.put("status", "ONLINE");

        mockMvc.perform(put("/api/v1/customer-service/agents/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request))
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().is5xxServerError());
    }

    @Test
    @DisplayName("POST /message - 发送消息 - 用户发送")
    void testSendMessage_User() throws Exception {
        TransferRecord record = new TransferRecord();
        record.setUserId(testUser.getId());
        record.setReason("测试请求");
        record.setStatus(1);
        record.setToAgentId(testAgent.getId());
        record = transferRecordRepository.save(record);

        Map<String, Object> request = new HashMap<>();
        request.put("recordId", record.getId());
        request.put("content", "你好，我需要帮助");
        request.put("senderType", "user");

        String responseContent = mockMvc.perform(post("/api/v1/customer-service/message")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request))
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        Map<String, Object> response = objectMapper.readValue(responseContent, Map.class);
        assertEquals(200, ((Number) response.get("code")).intValue());

        @SuppressWarnings("unchecked")
        Map<String, Object> data = (Map<String, Object>) response.get("data");
        assertNotNull(data);
        assertEquals(record.getId(), Long.valueOf(data.get("recordId").toString()));
        assertEquals("user", data.get("senderType"));
    }

    @Test
    @DisplayName("POST /message - 发送消息 - 客服发送")
    void testSendMessage_Agent() throws Exception {
        TransferRecord record = new TransferRecord();
        record.setUserId(testUser.getId());
        record.setReason("测试请求");
        record.setStatus(1);
        record.setToAgentId(testAgent.getId());
        record = transferRecordRepository.save(record);

        Map<String, Object> request = new HashMap<>();
        request.put("recordId", record.getId());
        request.put("content", "您好，请问有什么可以帮您？");
        request.put("senderType", "agent");

        String responseContent = mockMvc.perform(post("/api/v1/customer-service/message")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request))
                        .header("Authorization", "Bearer " + agentToken))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        Map<String, Object> response = objectMapper.readValue(responseContent, Map.class);
        assertEquals(200, ((Number) response.get("code")).intValue());

        @SuppressWarnings("unchecked")
        Map<String, Object> data = (Map<String, Object>) response.get("data");
        assertNotNull(data);
        assertEquals("agent", data.get("senderType"));
    }

    @Test
    @DisplayName("POST /message - 发送消息 - 对方未接单")
    void testSendMessage_NoReceiver() throws Exception {
        TransferRecord record = new TransferRecord();
        record.setUserId(testUser.getId());
        record.setReason("测试请求");
        record.setStatus(0);
        record = transferRecordRepository.save(record);

        Map<String, Object> request = new HashMap<>();
        request.put("recordId", record.getId());
        request.put("content", "你好");
        request.put("senderType", "user");

        mockMvc.perform(post("/api/v1/customer-service/message")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request))
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().is4xxClientError());
    }

    @Test
    @DisplayName("GET /history/{recordId} - 获取聊天记录")
    void testGetChatHistory() throws Exception {
        TransferRecord record = new TransferRecord();
        record.setUserId(testUser.getId());
        record.setReason("测试请求");
        record.setStatus(1);
        record.setToAgentId(testAgent.getId());
        record.setAiHistory("[{\"role\":\"user\",\"content\":\"历史消息\"}]");
        record = transferRecordRepository.save(record);

        CustomerServiceMessage msg1 = new CustomerServiceMessage();
        msg1.setRecordId(record.getId());
        msg1.setSenderId(testUser.getId());
        msg1.setReceiverId(testAgent.getId());
        msg1.setContent("用户消息");
        msg1.setSenderType("user");
        msg1.setMessageType("text");
        msg1.setIsRead(false);
        messageRepository.save(msg1);

        CustomerServiceMessage msg2 = new CustomerServiceMessage();
        msg2.setRecordId(record.getId());
        msg2.setSenderId(testAgent.getId());
        msg2.setReceiverId(testUser.getId());
        msg2.setContent("客服消息");
        msg2.setSenderType("agent");
        msg2.setMessageType("text");
        msg2.setIsRead(false);
        messageRepository.save(msg2);

        String responseContent = mockMvc.perform(get("/api/v1/customer-service/history/" + record.getId())
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        Map<String, Object> response = objectMapper.readValue(responseContent, Map.class);
        assertEquals(200, ((Number) response.get("code")).intValue());

        @SuppressWarnings("unchecked")
        Map<String, Object> data = (Map<String, Object>) response.get("data");
        assertNotNull(data);

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> messages = (List<Map<String, Object>>) data.get("messages");
        assertNotNull(messages);
        assertEquals(2, messages.size());

        Long unreadCount = Long.valueOf(data.get("unreadCount").toString());
        assertTrue(unreadCount >= 0);

        String aiHistory = (String) data.get("aiHistory");
        assertNotNull(aiHistory);
    }

    @Test
    @DisplayName("GET /history/{recordId} - 获取聊天记录 - 无消息")
    void testGetChatHistory_Empty() throws Exception {
        TransferRecord record = new TransferRecord();
        record.setUserId(testUser.getId());
        record.setReason("测试请求");
        record.setStatus(1);
        record.setToAgentId(testAgent.getId());
        record = transferRecordRepository.save(record);

        String responseContent = mockMvc.perform(get("/api/v1/customer-service/history/" + record.getId())
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        Map<String, Object> response = objectMapper.readValue(responseContent, Map.class);
        assertEquals(200, ((Number) response.get("code")).intValue());

        @SuppressWarnings("unchecked")
        Map<String, Object> data = (Map<String, Object>) response.get("data");
        assertNotNull(data);

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> messages = (List<Map<String, Object>>) data.get("messages");
        assertNotNull(messages);
        assertTrue(messages.isEmpty());
    }

    @Test
    @DisplayName("GET /history/user/{userId} - 获取用户所有历史记录")
    void testGetUserChatHistory() throws Exception {
        TransferRecord record1 = new TransferRecord();
        record1.setUserId(testUser.getId());
        record1.setReason("请求 1");
        record1.setStatus(2);
        record1.setToAgentId(testAgent.getId());
        record1 = transferRecordRepository.save(record1);

        TransferRecord record2 = new TransferRecord();
        record2.setUserId(testUser.getId());
        record2.setReason("请求 2");
        record2.setStatus(1);
        record2.setToAgentId(testAgent.getId());
        record2 = transferRecordRepository.save(record2);

        CustomerServiceMessage msg = new CustomerServiceMessage();
        msg.setRecordId(record1.getId());
        msg.setSenderId(testUser.getId());
        msg.setReceiverId(testAgent.getId());
        msg.setContent("测试消息");
        msg.setSenderType("user");
        msg.setMessageType("text");
        msg.setIsRead(true);
        messageRepository.save(msg);

        String responseContent = mockMvc.perform(get("/api/v1/customer-service/history/user/" + testUser.getId())
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        Map<String, Object> response = objectMapper.readValue(responseContent, Map.class);
        assertEquals(200, ((Number) response.get("code")).intValue());

        @SuppressWarnings("unchecked")
        Map<String, Object> data = (Map<String, Object>) response.get("data");
        assertNotNull(data);

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> messages = (List<Map<String, Object>>) data.get("messages");
        assertNotNull(messages);
        assertEquals(1, messages.size());

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> records = (List<Map<String, Object>>) data.get("transferRecords");
        assertNotNull(records);
        assertEquals(2, records.size());
    }

    @Test
    @DisplayName("PUT /agents/status - 更新客服状态 - 成功")
    void testUpdateAgentStatus_Success() throws Exception {
        AgentStatus agentStatus = new AgentStatus();
        agentStatus.setAgentId(testAgent.getId());
        agentStatus.setStatus("OFFLINE");
        agentStatus.setMaxConcurrent(5);
        agentStatus.setCurrentConcurrent(0);
        agentStatus.setLastActiveAt(LocalDateTime.now());
        agentStatusRepository.save(agentStatus);

        Map<String, String> request = new HashMap<>();
        request.put("status", "ONLINE");

        String responseContent = mockMvc.perform(put("/api/v1/customer-service/agents/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request))
                        .header("Authorization", "Bearer " + agentToken))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        Map<String, Object> response = objectMapper.readValue(responseContent, Map.class);
        assertEquals(200, ((Number) response.get("code")).intValue());

        @SuppressWarnings("unchecked")
        Map<String, Object> data = (Map<String, Object>) response.get("data");
        assertNotNull(data);
        assertEquals("ONLINE", data.get("status"));
    }

    @Test
    @DisplayName("PUT /agents/status - 更新客服状态 - 状态为空")
    void testUpdateAgentStatus_EmptyStatus() throws Exception {
        Map<String, String> request = new HashMap<>();
        request.put("status", "");

        mockMvc.perform(put("/api/v1/customer-service/agents/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request))
                        .header("Authorization", "Bearer " + agentToken))
                .andExpect(status().is4xxClientError());
    }

    @Test
    @DisplayName("GET /agents/online - 获取在线客服列表")
    void testGetOnlineAgents() throws Exception {
        AgentStatus agent1 = TestDataFactory.createOnlineAgentStatus(testAgent.getId());
        agentStatusRepository.save(agent1);

        AgentStatus agent2 = TestDataFactory.createOnlineAgentStatus(999L);
        agentStatusRepository.save(agent2);

        String responseContent = mockMvc.perform(get("/api/v1/customer-service/agents/online")
                        .header("Authorization", "Bearer " + agentToken))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        Map<String, Object> response = objectMapper.readValue(responseContent, Map.class);
        assertEquals(200, ((Number) response.get("code")).intValue());

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> data = (List<Map<String, Object>>) response.get("data");
        assertNotNull(data);
        assertEquals(2, data.size());
    }

    @Test
    @DisplayName("GET /agents/online - 获取在线客服列表 - 无在线客服")
    void testGetOnlineAgents_Empty() throws Exception {
        String responseContent = mockMvc.perform(get("/api/v1/customer-service/agents/online")
                        .header("Authorization", "Bearer " + agentToken))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        Map<String, Object> response = objectMapper.readValue(responseContent, Map.class);
        assertEquals(200, ((Number) response.get("code")).intValue());

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> data = (List<Map<String, Object>>) response.get("data");
        assertNotNull(data);
        assertTrue(data.isEmpty());
    }

    @Test
    @DisplayName("GET /agents/workload - 获取客服负载信息 - 成功")
    void testGetAgentWorkload_Success() throws Exception {
        AgentStatus agentStatus = TestDataFactory.createAgentStatus(testAgent.getId(), "ONLINE", 5, 2);
        agentStatusRepository.save(agentStatus);

        String responseContent = mockMvc.perform(get("/api/v1/customer-service/agents/workload")
                        .header("Authorization", "Bearer " + agentToken))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        Map<String, Object> response = objectMapper.readValue(responseContent, Map.class);
        assertEquals(200, ((Number) response.get("code")).intValue());

        @SuppressWarnings("unchecked")
        Map<String, Object> data = (Map<String, Object>) response.get("data");
        assertNotNull(data);
        assertEquals("ONLINE", data.get("status"));
        assertEquals(5, ((Number) data.get("maxConcurrent")).intValue());
        assertEquals(2, ((Number) data.get("currentConcurrent")).intValue());
    }

    @Test
    @DisplayName("GET /agents/workload - 获取客服负载信息 - 状态不存在")
    void testGetAgentWorkload_NotFound() throws Exception {
        String responseContent = mockMvc.perform(get("/api/v1/customer-service/agents/workload")
                        .header("Authorization", "Bearer " + agentToken))
                .andExpect(status().isBadRequest())
                .andReturn()
                .getResponse()
                .getContentAsString();

        Map<String, Object> response = objectMapper.readValue(responseContent, Map.class);
        assertNotNull(response.get("message"));
    }

    @Test
    @DisplayName("POST /transfer/{recordId} - 转接会话 - 成功")
    void testTransferSession_Success() throws Exception {
        TransferRecord record = new TransferRecord();
        record.setUserId(testUser.getId());
        record.setReason("测试请求");
        record.setStatus(1);
        record.setToAgentId(testAgent.getId());
        record = transferRecordRepository.save(record);

        AgentStatus agentStatus = new AgentStatus();
        agentStatus.setAgentId(testAgent.getId());
        agentStatus.setStatus("ONLINE");
        agentStatus.setMaxConcurrent(5);
        agentStatus.setCurrentConcurrent(1);
        agentStatus.setLastActiveAt(LocalDateTime.now());
        agentStatusRepository.save(agentStatus);

        Role targetRole = TestDataFactory.createRole("目标客服", "TARGET_AGENT");
        targetRole.setId(null);
        targetRole = roleRepository.save(targetRole);

        String targetAgentUsername = "target_agent_" + System.currentTimeMillis();
        User targetAgent = TestDataFactory.createUser(targetAgentUsername, targetAgentUsername + "@example.com");
        targetAgent.setPassword(passwordEncoder.encode("password123"));
        java.util.Set<Role> targetAgentRoles = new java.util.HashSet<>();
        targetAgentRoles.add(targetRole);
        targetAgent.setRoles(targetAgentRoles);
        targetAgent = userRepository.save(targetAgent);

        AgentStatus targetStatus = TestDataFactory.createOnlineAgentStatus(targetAgent.getId());
        agentStatusRepository.save(targetStatus);

        Map<String, Object> request = new HashMap<>();
        request.put("targetAgentId", targetAgent.getId());

        String responseContent = mockMvc.perform(post("/api/v1/customer-service/transfer/" + record.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request))
                        .header("Authorization", "Bearer " + agentToken))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        Map<String, Object> response = objectMapper.readValue(responseContent, Map.class);
        assertEquals(200, ((Number) response.get("code")).intValue());
    }

    @Test
    @DisplayName("POST /transfer/{recordId} - 转接会话 - 权限不足")
    void testTransferSession_Forbidden() throws Exception {
        TransferRecord record = new TransferRecord();
        record.setUserId(testUser.getId());
        record.setReason("测试请求");
        record.setStatus(1);
        record.setToAgentId(testAgent.getId());
        record = transferRecordRepository.save(record);

        Map<String, Object> request = new HashMap<>();
        request.put("targetAgentId", testAgent.getId());

        mockMvc.perform(post("/api/v1/customer-service/transfer/" + record.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request))
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().is5xxServerError());
    }

    @Test
    @DisplayName("POST /transfer/{recordId} - 转接会话 - 缺少参数")
    void testTransferSession_MissingParams() throws Exception {
        TransferRecord record = new TransferRecord();
        record.setUserId(testUser.getId());
        record.setReason("测试请求");
        record.setStatus(1);
        record.setToAgentId(testAgent.getId());
        record = transferRecordRepository.save(record);

        Map<String, Object> request = new HashMap<>();

        mockMvc.perform(post("/api/v1/customer-service/transfer/" + record.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request))
                        .header("Authorization", "Bearer " + agentToken))
                .andExpect(status().is4xxClientError());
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
