package com.zhuofeng.ai_consult_backend.service;

import com.zhuofeng.ai_consult_backend.model.AgentStatus;
import com.zhuofeng.ai_consult_backend.repository.AgentStatusRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("AgentStatusService 单元测试")
class AgentStatusServiceTest {

    @Mock
    private AgentStatusRepository agentStatusRepository;

    @InjectMocks
    private AgentStatusService agentStatusService;

    private AgentStatus testAgentStatus;

    @BeforeEach
    void setUp() {
        testAgentStatus = new AgentStatus();
        testAgentStatus.setId(1L);
        testAgentStatus.setAgentId(100L);
        testAgentStatus.setStatus("ONLINE");
        testAgentStatus.setMaxConcurrent(5);
        testAgentStatus.setCurrentConcurrent(2);
        testAgentStatus.setLastActiveAt(LocalDateTime.now());
        testAgentStatus.setUpdatedAt(LocalDateTime.now());
    }

    @Test
    @DisplayName("测试更新状态 - 记录已存在")
    void testUpdateStatus_ExistingRecord() {
        when(agentStatusRepository.findByAgentId(100L)).thenReturn(Optional.of(testAgentStatus));
        when(agentStatusRepository.save(any(AgentStatus.class))).thenReturn(testAgentStatus);

        AgentStatus result = agentStatusService.updateStatus(100L, "OFFLINE");

        assertNotNull(result);
        assertEquals("OFFLINE", result.getStatus());
        assertEquals(100L, result.getAgentId());
        assertNotNull(result.getLastActiveAt());

        verify(agentStatusRepository, times(1)).findByAgentId(100L);
        verify(agentStatusRepository, times(1)).save(any(AgentStatus.class));
    }

    @Test
    @DisplayName("测试更新状态 - 记录不存在时自动创建")
    void testUpdateStatus_CreateNewRecord() {
        when(agentStatusRepository.findByAgentId(200L)).thenReturn(Optional.empty());
        when(agentStatusRepository.save(any(AgentStatus.class))).thenAnswer(invocation -> {
            AgentStatus saved = invocation.getArgument(0);
            saved.setId(2L);
            return saved;
        });

        AgentStatus result = agentStatusService.updateStatus(200L, "ONLINE");

        assertNotNull(result);
        assertEquals("ONLINE", result.getStatus());
        assertEquals(200L, result.getAgentId());
        assertEquals(5, result.getMaxConcurrent());
        assertEquals(0, result.getCurrentConcurrent());
        assertNotNull(result.getLastActiveAt());

        verify(agentStatusRepository, times(1)).findByAgentId(200L);
        verify(agentStatusRepository, times(1)).save(any(AgentStatus.class));
    }

    @Test
    @DisplayName("测试获取在线客服列表 - 有数据")
    void testGetOnlineAgents_WithData() {
        AgentStatus agent1 = createAgentStatus(1L, 100L, 2);
        AgentStatus agent2 = createAgentStatus(2L, 101L, 1);
        AgentStatus agent3 = createAgentStatus(3L, 102L, 3);

        List<AgentStatus> onlineAgents = Arrays.asList(agent1, agent2, agent3);

        when(agentStatusRepository.findByStatus("ONLINE")).thenReturn(onlineAgents);

        List<AgentStatus> result = agentStatusService.getOnlineAgents();

        assertNotNull(result);
        assertEquals(3, result.size());
        assertEquals("ONLINE", result.get(0).getStatus());
        assertEquals("ONLINE", result.get(1).getStatus());
        assertEquals("ONLINE", result.get(2).getStatus());

        verify(agentStatusRepository, times(1)).findByStatus("ONLINE");
    }

    @Test
    @DisplayName("测试获取在线客服列表 - 空列表")
    void testGetOnlineAgents_Empty() {
        when(agentStatusRepository.findByStatus("ONLINE")).thenReturn(Collections.emptyList());

        List<AgentStatus> result = agentStatusService.getOnlineAgents();

        assertNotNull(result);
        assertTrue(result.isEmpty());

        verify(agentStatusRepository, times(1)).findByStatus("ONLINE");
    }

    @Test
    @DisplayName("测试获取负载最低的客服 - 有数据")
    void testGetLeastBusyAgent_WithData() {
        AgentStatus agent1 = createAgentStatus(1L, 100L, 3);
        AgentStatus agent2 = createAgentStatus(2L, 101L, 1);
        AgentStatus agent3 = createAgentStatus(3L, 102L, 2);

        List<AgentStatus> onlineAgents = Arrays.asList(agent1, agent2, agent3);

        when(agentStatusRepository.findByStatusAndCurrentConcurrentLessThan("ONLINE", Integer.MAX_VALUE))
                .thenReturn(onlineAgents);

        Optional<AgentStatus> result = agentStatusService.getLeastBusyAgent();

        assertTrue(result.isPresent());
        assertEquals(101L, result.get().getAgentId());
        assertEquals(1, result.get().getCurrentConcurrent());

        verify(agentStatusRepository, times(1))
                .findByStatusAndCurrentConcurrentLessThan("ONLINE", Integer.MAX_VALUE);
    }

    @Test
    @DisplayName("测试获取负载最低的客服 - 无在线客服")
    void testGetLeastBusyAgent_NoOnlineAgents() {
        when(agentStatusRepository.findByStatusAndCurrentConcurrentLessThan("ONLINE", Integer.MAX_VALUE))
                .thenReturn(Collections.emptyList());

        Optional<AgentStatus> result = agentStatusService.getLeastBusyAgent();

        assertFalse(result.isPresent());

        verify(agentStatusRepository, times(1))
                .findByStatusAndCurrentConcurrentLessThan("ONLINE", Integer.MAX_VALUE);
    }

    @Test
    @DisplayName("测试增加并发数 - 记录存在")
    void testIncrementCurrentConcurrent_Existing() {
        when(agentStatusRepository.findByAgentId(100L)).thenReturn(Optional.of(testAgentStatus));
        when(agentStatusRepository.save(any(AgentStatus.class))).thenReturn(testAgentStatus);

        agentStatusService.incrementCurrentConcurrent(100L);

        assertEquals(3, testAgentStatus.getCurrentConcurrent());
        assertNotNull(testAgentStatus.getLastActiveAt());

        verify(agentStatusRepository, times(1)).findByAgentId(100L);
        verify(agentStatusRepository, times(1)).save(any(AgentStatus.class));
    }

    @Test
    @DisplayName("测试增加并发数 - 记录不存在")
    void testIncrementCurrentConcurrent_NotExisting() {
        when(agentStatusRepository.findByAgentId(200L)).thenReturn(Optional.empty());

        agentStatusService.incrementCurrentConcurrent(200L);

        verify(agentStatusRepository, times(1)).findByAgentId(200L);
        verify(agentStatusRepository, never()).save(any(AgentStatus.class));
    }

    @Test
    @DisplayName("测试减少并发数 - 并发数大于0")
    void testDecrementCurrentConcurrent_GreaterThanZero() {
        when(agentStatusRepository.findByAgentId(100L)).thenReturn(Optional.of(testAgentStatus));
        when(agentStatusRepository.save(any(AgentStatus.class))).thenReturn(testAgentStatus);

        agentStatusService.decrementCurrentConcurrent(100L);

        assertEquals(1, testAgentStatus.getCurrentConcurrent());
        assertNotNull(testAgentStatus.getLastActiveAt());

        verify(agentStatusRepository, times(1)).findByAgentId(100L);
        verify(agentStatusRepository, times(1)).save(any(AgentStatus.class));
    }

    @Test
    @DisplayName("测试减少并发数 - 并发数为0时不会减为负数")
    void testDecrementCurrentConcurrent_Zero() {
        testAgentStatus.setCurrentConcurrent(0);

        when(agentStatusRepository.findByAgentId(100L)).thenReturn(Optional.of(testAgentStatus));
        when(agentStatusRepository.save(any(AgentStatus.class))).thenReturn(testAgentStatus);

        agentStatusService.decrementCurrentConcurrent(100L);

        assertEquals(0, testAgentStatus.getCurrentConcurrent());
        assertNotNull(testAgentStatus.getLastActiveAt());

        verify(agentStatusRepository, times(1)).findByAgentId(100L);
        verify(agentStatusRepository, times(1)).save(any(AgentStatus.class));
    }

    @Test
    @DisplayName("测试减少并发数 - 记录不存在")
    void testDecrementCurrentConcurrent_NotExisting() {
        when(agentStatusRepository.findByAgentId(200L)).thenReturn(Optional.empty());

        agentStatusService.decrementCurrentConcurrent(200L);

        verify(agentStatusRepository, times(1)).findByAgentId(200L);
        verify(agentStatusRepository, never()).save(any(AgentStatus.class));
    }

    @Test
    @DisplayName("测试获取客服状态 - 记录存在")
    void testGetAgentStatus_Existing() {
        when(agentStatusRepository.findByAgentId(100L)).thenReturn(Optional.of(testAgentStatus));

        Optional<AgentStatus> result = agentStatusService.getAgentStatus(100L);

        assertTrue(result.isPresent());
        assertEquals(100L, result.get().getAgentId());
        assertEquals("ONLINE", result.get().getStatus());
        assertEquals(5, result.get().getMaxConcurrent());
        assertEquals(2, result.get().getCurrentConcurrent());

        verify(agentStatusRepository, times(1)).findByAgentId(100L);
    }

    @Test
    @DisplayName("测试获取客服状态 - 记录不存在")
    void testGetAgentStatus_NotExisting() {
        when(agentStatusRepository.findByAgentId(200L)).thenReturn(Optional.empty());

        Optional<AgentStatus> result = agentStatusService.getAgentStatus(200L);

        assertFalse(result.isPresent());

        verify(agentStatusRepository, times(1)).findByAgentId(200L);
    }

    private AgentStatus createAgentStatus(Long id, Long agentId, Integer currentConcurrent) {
        AgentStatus status = new AgentStatus();
        status.setId(id);
        status.setAgentId(agentId);
        status.setStatus("ONLINE");
        status.setMaxConcurrent(5);
        status.setCurrentConcurrent(currentConcurrent);
        status.setLastActiveAt(LocalDateTime.now());
        status.setUpdatedAt(LocalDateTime.now());
        return status;
    }
}
