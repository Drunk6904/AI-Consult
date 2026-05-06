package com.zhuofeng.ai_consult_backend.service;

import com.zhuofeng.ai_consult_backend.model.TransferRecord;
import com.zhuofeng.ai_consult_backend.repository.TransferRecordRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.messaging.simp.SimpMessageSendingOperations;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("CustomerServiceService 单元测试")
class CustomerServiceServiceTest {

    @Mock
    private TransferRecordRepository transferRecordRepository;

    @Mock
    private SimpMessageSendingOperations messagingTemplate;

    @Mock
    private AgentStatusService agentStatusService;

    @Mock
    private CustomerServiceMessageService messageService;

    @InjectMocks
    private CustomerServiceService customerServiceService;

    private TransferRecord testRecord;
    private static final Long TEST_USER_ID = 100L;
    private static final Long TEST_AGENT_ID = 200L;
    private static final Long TEST_TARGET_AGENT_ID = 300L;

    @BeforeEach
    void setUp() {
        testRecord = createTransferRecord(1L, TEST_USER_ID, TEST_AGENT_ID, 1, "测试原因");
    }

    @Test
    @DisplayName("测试请求人工客服 - 无活跃会话时创建新请求")
    void testRequestAgent_NoActiveSession() {
        when(transferRecordRepository.findByUserId(TEST_USER_ID)).thenReturn(Arrays.asList());
        
        TransferRecord savedRecord = createTransferRecord(1L, TEST_USER_ID, null, 0, "需要帮助");
        savedRecord.setAiHistory("{\"messages\": []}");
        when(transferRecordRepository.save(any(TransferRecord.class))).thenAnswer(invocation -> {
            TransferRecord record = invocation.getArgument(0);
            if (record.getId() == null) {
                record.setId(1L);
            }
            return record;
        });

        TransferRecord result = customerServiceService.requestAgent(TEST_USER_ID, "需要帮助", "{\"messages\": []}");

        assertNotNull(result);
        assertEquals(TEST_USER_ID, result.getUserId());
        assertEquals(0, result.getStatus());
        assertEquals("{\"messages\": []}", result.getAiHistory());
        
        verify(transferRecordRepository, times(1)).findByUserId(TEST_USER_ID);
        verify(transferRecordRepository, times(1)).save(any(TransferRecord.class));
        verify(messagingTemplate, times(1)).convertAndSend(eq("/topic/agent/requests"), any(Object.class));
    }

    @Test
    @DisplayName("测试请求人工客服 - 已有活跃会话时返回现有会话")
    void testRequestAgent_HasActiveSession() {
        TransferRecord activeRecord = createTransferRecord(2L, TEST_USER_ID, TEST_AGENT_ID, 1, "已有会话");
        when(transferRecordRepository.findByUserId(TEST_USER_ID)).thenReturn(Arrays.asList(activeRecord));

        TransferRecord result = customerServiceService.requestAgent(TEST_USER_ID, "新请求", null);

        assertNotNull(result);
        assertEquals(2L, result.getId());
        assertEquals(1, result.getStatus());
        
        verify(transferRecordRepository, times(1)).findByUserId(TEST_USER_ID);
        verify(transferRecordRepository, never()).save(any(TransferRecord.class));
        verifyNoInteractions(messagingTemplate);
    }

    @Test
    @DisplayName("测试客服抢单 - 成功")
    void testGrabRequest_Success() {
        TransferRecord pendingRecord = createTransferRecord(1L, TEST_USER_ID, null, 0, "等待接单");
        when(transferRecordRepository.findById(1L)).thenReturn(Optional.of(pendingRecord));
        when(transferRecordRepository.save(any(TransferRecord.class))).thenReturn(pendingRecord);

        TransferRecord result = customerServiceService.grabRequest(1L, TEST_AGENT_ID);

        assertNotNull(result);
        assertEquals(TEST_AGENT_ID, pendingRecord.getToAgentId());
        assertEquals(1, pendingRecord.getStatus());
        assertEquals("active", pendingRecord.getSessionStatus());
        assertNotNull(pendingRecord.getLastMessageAt());
        
        verify(transferRecordRepository, times(1)).findById(1L);
        verify(transferRecordRepository, times(1)).save(pendingRecord);
    }

    @Test
    @DisplayName("测试客服抢单 - 记录不存在")
    void testGrabRequest_RecordNotFound() {
        when(transferRecordRepository.findById(999L)).thenReturn(Optional.empty());

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            customerServiceService.grabRequest(999L, TEST_AGENT_ID);
        });

        assertEquals("转接记录不存在", exception.getMessage());
        verify(transferRecordRepository, times(1)).findById(999L);
        verify(transferRecordRepository, never()).save(any(TransferRecord.class));
    }

    @Test
    @DisplayName("测试客服抢单 - 请求已被处理")
    void testGrabRequest_AlreadyProcessed() {
        TransferRecord processedRecord = createTransferRecord(1L, TEST_USER_ID, TEST_AGENT_ID, 1, "已处理");
        when(transferRecordRepository.findById(1L)).thenReturn(Optional.of(processedRecord));

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            customerServiceService.grabRequest(1L, TEST_AGENT_ID);
        });

        assertEquals("该请求已被处理", exception.getMessage());
        verify(transferRecordRepository, times(1)).findById(1L);
        verify(transferRecordRepository, never()).save(any(TransferRecord.class));
    }

    @Test
    @DisplayName("测试会话转接 - 成功")
    void testTransferSession_Success() {
        TransferRecord activeRecord = createTransferRecord(1L, TEST_USER_ID, TEST_AGENT_ID, 1, "进行中");
        when(transferRecordRepository.findById(1L)).thenReturn(Optional.of(activeRecord));
        
        TransferRecord savedRecord = createTransferRecord(1L, TEST_USER_ID, TEST_TARGET_AGENT_ID, 1, "转接中");
        savedRecord.setFromAgentId(TEST_AGENT_ID);
        when(transferRecordRepository.save(any(TransferRecord.class))).thenReturn(savedRecord);

        TransferRecord result = customerServiceService.transferSession(1L, TEST_AGENT_ID, TEST_TARGET_AGENT_ID);

        assertNotNull(result);
        assertEquals(TEST_TARGET_AGENT_ID, activeRecord.getToAgentId());
        assertEquals(TEST_AGENT_ID, activeRecord.getFromAgentId());
        
        verify(transferRecordRepository, times(1)).findById(1L);
        verify(transferRecordRepository, times(1)).save(any(TransferRecord.class));
        verify(agentStatusService, times(1)).decrementCurrentConcurrent(TEST_AGENT_ID);
        verify(agentStatusService, times(1)).incrementCurrentConcurrent(TEST_TARGET_AGENT_ID);
        verify(messageService, times(1)).saveMessage(eq(1L), isNull(), isNull(), contains("转接"), eq("system"), eq("system"));
        verify(messagingTemplate, times(3)).convertAndSend(anyString(), any(Object.class));
    }

    @Test
    @DisplayName("测试会话转接 - 记录不存在")
    void testTransferSession_RecordNotFound() {
        when(transferRecordRepository.findById(999L)).thenReturn(Optional.empty());

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            customerServiceService.transferSession(999L, TEST_AGENT_ID, TEST_TARGET_AGENT_ID);
        });

        assertEquals("转接记录不存在", exception.getMessage());
        verify(transferRecordRepository, times(1)).findById(999L);
        verifyNoInteractions(agentStatusService, messageService);
    }

    @Test
    @DisplayName("测试会话转接 - 非当前接待客服")
    void testTransferSession_NotCurrentAgent() {
        TransferRecord record = createTransferRecord(1L, TEST_USER_ID, TEST_AGENT_ID, 1, "进行中");
        when(transferRecordRepository.findById(1L)).thenReturn(Optional.of(record));

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            customerServiceService.transferSession(1L, 999L, TEST_TARGET_AGENT_ID);
        });

        assertEquals("只有当前接待的客服可以转接会话", exception.getMessage());
        verify(transferRecordRepository, times(1)).findById(1L);
        verifyNoInteractions(agentStatusService, messageService);
    }

    @Test
    @DisplayName("测试会话转接 - 会话不在进行中")
    void testTransferSession_SessionNotActive() {
        TransferRecord completedRecord = createTransferRecord(1L, TEST_USER_ID, TEST_AGENT_ID, 2, "已完成");
        when(transferRecordRepository.findById(1L)).thenReturn(Optional.of(completedRecord));

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            customerServiceService.transferSession(1L, TEST_AGENT_ID, TEST_TARGET_AGENT_ID);
        });

        assertEquals("会话不在进行中，无法转接", exception.getMessage());
        verify(transferRecordRepository, times(1)).findById(1L);
        verifyNoInteractions(agentStatusService, messageService);
    }

    @Test
    @DisplayName("测试结束会话 - 成功")
    void testCompleteRequest_Success() {
        TransferRecord activeRecord = createTransferRecord(1L, TEST_USER_ID, TEST_AGENT_ID, 1, "进行中");
        when(transferRecordRepository.findById(1L)).thenReturn(Optional.of(activeRecord));
        when(transferRecordRepository.save(any(TransferRecord.class))).thenReturn(activeRecord);

        TransferRecord result = customerServiceService.completeRequest(1L, TEST_AGENT_ID);

        assertNotNull(result);
        assertEquals(2, activeRecord.getStatus());
        assertEquals("ended", activeRecord.getSessionStatus());
        
        verify(transferRecordRepository, times(1)).findById(1L);
        verify(transferRecordRepository, times(1)).save(activeRecord);
        verify(messagingTemplate, times(1)).convertAndSend(eq("/topic/user/" + TEST_USER_ID + "/service"), any(Object.class));
        verify(messagingTemplate, times(1)).convertAndSend(eq("/topic/agent/" + TEST_AGENT_ID + "/service"), any(Object.class));
    }

    @Test
    @DisplayName("测试结束会话 - 记录不存在")
    void testCompleteRequest_RecordNotFound() {
        when(transferRecordRepository.findById(999L)).thenReturn(Optional.empty());

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            customerServiceService.completeRequest(999L, TEST_AGENT_ID);
        });

        assertEquals("转接记录不存在", exception.getMessage());
        verify(transferRecordRepository, times(1)).findById(999L);
        verify(transferRecordRepository, never()).save(any(TransferRecord.class));
    }

    @Test
    @DisplayName("测试结束会话 - 非接单客服")
    void testCompleteRequest_NotAssignedAgent() {
        TransferRecord record = createTransferRecord(1L, TEST_USER_ID, TEST_AGENT_ID, 1, "进行中");
        when(transferRecordRepository.findById(1L)).thenReturn(Optional.of(record));

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            customerServiceService.completeRequest(1L, 999L);
        });

        assertEquals("只有接单的客服可以结束会话", exception.getMessage());
        verify(transferRecordRepository, times(1)).findById(1L);
        verify(transferRecordRepository, never()).save(any(TransferRecord.class));
    }

    @Test
    @DisplayName("测试用户离开会话 - 成功")
    void testUserLeaveSession_Success() {
        TransferRecord activeRecord = createTransferRecord(1L, TEST_USER_ID, TEST_AGENT_ID, 1, "进行中");
        when(transferRecordRepository.findById(1L)).thenReturn(Optional.of(activeRecord));
        when(transferRecordRepository.save(any(TransferRecord.class))).thenReturn(activeRecord);

        TransferRecord result = customerServiceService.userLeaveSession(1L, TEST_USER_ID);

        assertNotNull(result);
        assertEquals(2, activeRecord.getStatus());
        assertEquals("ended", activeRecord.getSessionStatus());
        
        verify(transferRecordRepository, times(1)).findById(1L);
        verify(transferRecordRepository, times(1)).save(activeRecord);
        verify(messagingTemplate, times(1)).convertAndSend(eq("/topic/agent/" + TEST_AGENT_ID + "/service"), any(Object.class));
        verify(messagingTemplate, times(1)).convertAndSend(eq("/topic/user/" + TEST_USER_ID + "/service"), any(Object.class));
    }

    @Test
    @DisplayName("测试用户离开会话 - 记录不存在")
    void testUserLeaveSession_RecordNotFound() {
        when(transferRecordRepository.findById(999L)).thenReturn(Optional.empty());

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            customerServiceService.userLeaveSession(999L, TEST_USER_ID);
        });

        assertEquals("转接记录不存在", exception.getMessage());
        verify(transferRecordRepository, times(1)).findById(999L);
    }

    @Test
    @DisplayName("测试用户离开会话 - 无权操作")
    void testUserLeaveSession_Unauthorized() {
        TransferRecord record = createTransferRecord(1L, TEST_USER_ID, TEST_AGENT_ID, 1, "进行中");
        when(transferRecordRepository.findById(1L)).thenReturn(Optional.of(record));

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            customerServiceService.userLeaveSession(1L, 999L);
        });

        assertEquals("无权操作此会话", exception.getMessage());
        verify(transferRecordRepository, times(1)).findById(1L);
    }

    @Test
    @DisplayName("测试用户离开会话 - 无客服时仍正常结束")
    void testUserLeaveSession_NoAgent() {
        TransferRecord pendingRecord = createTransferRecord(1L, TEST_USER_ID, null, 0, "待处理");
        when(transferRecordRepository.findById(1L)).thenReturn(Optional.of(pendingRecord));
        when(transferRecordRepository.save(any(TransferRecord.class))).thenReturn(pendingRecord);

        TransferRecord result = customerServiceService.userLeaveSession(1L, TEST_USER_ID);

        assertNotNull(result);
        assertEquals(2, pendingRecord.getStatus());
        assertEquals("ended", pendingRecord.getSessionStatus());
        
        verify(transferRecordRepository, times(1)).findById(1L);
        verify(transferRecordRepository, times(1)).save(pendingRecord);
        verify(messagingTemplate, never()).convertAndSend(startsWith("/topic/agent/"), any(Object.class));
        verify(messagingTemplate, times(1)).convertAndSend(eq("/topic/user/" + TEST_USER_ID + "/service"), any(Object.class));
    }

    @Test
    @DisplayName("测试获取待处理请求列表")
    void testGetPendingRequests() {
        List<TransferRecord> pendingRequests = Arrays.asList(
                createTransferRecord(1L, 100L, null, 0, "请求 1"),
                createTransferRecord(2L, 101L, null, 0, "请求 2"),
                createTransferRecord(3L, 102L, null, 0, "请求 3")
        );

        when(transferRecordRepository.findByStatus(0)).thenReturn(pendingRequests);

        List<TransferRecord> result = customerServiceService.getPendingRequests();

        assertNotNull(result);
        assertEquals(3, result.size());
        assertEquals(0, result.get(0).getStatus());
        assertEquals(0, result.get(1).getStatus());
        assertEquals(0, result.get(2).getStatus());
        
        verify(transferRecordRepository, times(1)).findByStatus(0);
    }

    @Test
    @DisplayName("测试获取待处理请求列表 - 空列表")
    void testGetPendingRequests_Empty() {
        when(transferRecordRepository.findByStatus(0)).thenReturn(Arrays.asList());

        List<TransferRecord> result = customerServiceService.getPendingRequests();

        assertNotNull(result);
        assertTrue(result.isEmpty());
        
        verify(transferRecordRepository, times(1)).findByStatus(0);
    }

    @Test
    @DisplayName("测试获取我的请求列表")
    void testGetMyRequests() {
        List<TransferRecord> myRequests = Arrays.asList(
                createTransferRecord(1L, 100L, TEST_AGENT_ID, 1, "进行中 1"),
                createTransferRecord(2L, 101L, TEST_AGENT_ID, 1, "进行中 2")
        );

        when(transferRecordRepository.findByToAgentIdAndStatusOrderByUpdatedAtDesc(TEST_AGENT_ID, 1))
                .thenReturn(myRequests);

        List<TransferRecord> result = customerServiceService.getMyRequests(TEST_AGENT_ID);

        assertNotNull(result);
        assertEquals(2, result.size());
        assertEquals(TEST_AGENT_ID, result.get(0).getToAgentId());
        assertEquals(1, result.get(0).getStatus());
        
        verify(transferRecordRepository, times(1))
                .findByToAgentIdAndStatusOrderByUpdatedAtDesc(TEST_AGENT_ID, 1);
    }

    @Test
    @DisplayName("测试获取我的请求列表 - 空列表")
    void testGetMyRequests_Empty() {
        when(transferRecordRepository.findByToAgentIdAndStatusOrderByUpdatedAtDesc(TEST_AGENT_ID, 1))
                .thenReturn(Arrays.asList());

        List<TransferRecord> result = customerServiceService.getMyRequests(TEST_AGENT_ID);

        assertNotNull(result);
        assertTrue(result.isEmpty());
        
        verify(transferRecordRepository, times(1))
                .findByToAgentIdAndStatusOrderByUpdatedAtDesc(TEST_AGENT_ID, 1);
    }

    @Test
    @DisplayName("测试获取历史请求列表")
    void testGetHistoryRequests() {
        List<TransferRecord> historyRequests = Arrays.asList(
                createTransferRecord(1L, 100L, TEST_AGENT_ID, 2, "已完成 1"),
                createTransferRecord(2L, 101L, TEST_AGENT_ID, 2, "已完成 2"),
                createTransferRecord(3L, 102L, TEST_AGENT_ID, 2, "已完成 3")
        );

        when(transferRecordRepository.findByToAgentIdAndStatusOrderByUpdatedAtDesc(TEST_AGENT_ID, 2))
                .thenReturn(historyRequests);

        List<TransferRecord> result = customerServiceService.getHistoryRequests(TEST_AGENT_ID);

        assertNotNull(result);
        assertEquals(3, result.size());
        assertEquals(TEST_AGENT_ID, result.get(0).getToAgentId());
        assertEquals(2, result.get(0).getStatus());
        
        verify(transferRecordRepository, times(1))
                .findByToAgentIdAndStatusOrderByUpdatedAtDesc(TEST_AGENT_ID, 2);
    }

    @Test
    @DisplayName("测试获取历史请求列表 - 空列表")
    void testGetHistoryRequests_Empty() {
        when(transferRecordRepository.findByToAgentIdAndStatusOrderByUpdatedAtDesc(TEST_AGENT_ID, 2))
                .thenReturn(Arrays.asList());

        List<TransferRecord> result = customerServiceService.getHistoryRequests(TEST_AGENT_ID);

        assertNotNull(result);
        assertTrue(result.isEmpty());
        
        verify(transferRecordRepository, times(1))
                .findByToAgentIdAndStatusOrderByUpdatedAtDesc(TEST_AGENT_ID, 2);
    }

    @Test
    @DisplayName("测试更新转接记录")
    void testUpdateTransferRecord() {
        TransferRecord updatedRecord = createTransferRecord(1L, TEST_USER_ID, TEST_AGENT_ID, 1, "更新原因");
        when(transferRecordRepository.save(any(TransferRecord.class))).thenReturn(updatedRecord);

        TransferRecord result = customerServiceService.updateTransferRecord(updatedRecord);

        assertNotNull(result);
        assertEquals(updatedRecord.getId(), result.getId());
        
        verify(transferRecordRepository, times(1)).save(updatedRecord);
    }

    private TransferRecord createTransferRecord(Long id, Long userId, Long agentId, Integer status, String reason) {
        TransferRecord record = new TransferRecord();
        record.setId(id);
        record.setUserId(userId);
        record.setToAgentId(agentId);
        record.setStatus(status);
        record.setReason(reason);
        record.setSessionStatus(status == 1 ? "active" : "waiting");
        record.setCreatedAt(LocalDateTime.now());
        record.setUpdatedAt(LocalDateTime.now());
        return record;
    }
}
