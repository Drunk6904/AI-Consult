package com.zhuofeng.ai_consult_backend.service;

import com.zhuofeng.ai_consult_backend.model.TransferRecord;
import com.zhuofeng.ai_consult_backend.repository.TransferRecordRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.messaging.simp.SimpMessagingTemplate;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("SessionTimeoutService 单元测试")
class SessionTimeoutServiceTest {

    @Mock
    private TransferRecordRepository transferRecordRepository;

    @Mock
    private CustomerServiceMessageService messageService;

    @Mock
    private SimpMessagingTemplate messagingTemplate;

    @InjectMocks
    private SessionTimeoutService timeoutService;

    @Captor
    private ArgumentCaptor<TransferRecord> recordCaptor;

    private TransferRecord activeSession;
    private TransferRecord waitingSession;
    private TransferRecord endedSession;

    @BeforeEach
    void setUp() {
        activeSession = new TransferRecord();
        activeSession.setId(1L);
        activeSession.setUserId(100L);
        activeSession.setToAgentId(200L);
        activeSession.setSessionStatus("active");
        activeSession.setLastMessageAt(LocalDateTime.now().minusMinutes(35));
        activeSession.setTimeoutMinutes(30);

        waitingSession = new TransferRecord();
        waitingSession.setId(2L);
        waitingSession.setUserId(101L);
        waitingSession.setToAgentId(201L);
        waitingSession.setSessionStatus("waiting");
        waitingSession.setLastMessageAt(LocalDateTime.now().minusMinutes(35));
        waitingSession.setTimeoutMinutes(30);

        endedSession = new TransferRecord();
        endedSession.setId(3L);
        endedSession.setUserId(102L);
        endedSession.setToAgentId(202L);
        endedSession.setSessionStatus("ended");
        endedSession.setLastMessageAt(LocalDateTime.now().minusMinutes(35));
        endedSession.setTimeoutMinutes(30);
    }

    @Test
    @DisplayName("测试 checkTimeoutSessions - 检测并关闭超时会话")
    void testCheckTimeoutSessions_CloseTimeoutSessions() {
        List<TransferRecord> allRecords = Arrays.asList(activeSession);

        when(transferRecordRepository.findAll()).thenReturn(allRecords);

        timeoutService.checkTimeoutSessions();

        verify(transferRecordRepository, times(1)).findAll();
        verify(transferRecordRepository, times(1)).save(recordCaptor.capture());

        TransferRecord savedRecord = recordCaptor.getValue();
        assertEquals("ended", savedRecord.getSessionStatus());
        assertEquals(1L, savedRecord.getId());
    }

    @Test
    @DisplayName("测试 checkTimeoutSessions - 多个超时会话")
    void testCheckTimeoutSessions_MultipleTimeoutSessions() {
        TransferRecord anotherTimeout = new TransferRecord();
        anotherTimeout.setId(4L);
        anotherTimeout.setUserId(103L);
        anotherTimeout.setToAgentId(203L);
        anotherTimeout.setSessionStatus("active");
        anotherTimeout.setLastMessageAt(LocalDateTime.now().minusMinutes(40));
        anotherTimeout.setTimeoutMinutes(30);

        List<TransferRecord> allRecords = Arrays.asList(activeSession, anotherTimeout);

        when(transferRecordRepository.findAll()).thenReturn(allRecords);

        timeoutService.checkTimeoutSessions();

        verify(transferRecordRepository, times(1)).findAll();
        verify(transferRecordRepository, times(2)).save(any(TransferRecord.class));
        verify(messageService, times(4)).saveMessage(
                anyLong(),
                isNull(),
                anyLong(),
                anyString(),
                anyString(),
                anyString()
        );
    }

    @Test
    @DisplayName("测试 checkTimeoutSessions - 未超时会话不会被关闭")
    void testCheckTimeoutSessions_NonTimeoutSessionsNotClosed() {
        TransferRecord recentSession = new TransferRecord();
        recentSession.setId(5L);
        recentSession.setUserId(104L);
        recentSession.setToAgentId(204L);
        recentSession.setSessionStatus("active");
        recentSession.setLastMessageAt(LocalDateTime.now().minusMinutes(10));
        recentSession.setTimeoutMinutes(30);

        List<TransferRecord> allRecords = Arrays.asList(recentSession);

        when(transferRecordRepository.findAll()).thenReturn(allRecords);

        timeoutService.checkTimeoutSessions();

        verify(transferRecordRepository, times(1)).findAll();
        verify(transferRecordRepository, never()).save(any(TransferRecord.class));
        verify(messageService, never()).saveMessage(
                anyLong(),
                any(),
                any(),
                anyString(),
                anyString(),
                anyString()
        );
    }

    @Test
    @DisplayName("测试 checkTimeoutSessions - waiting状态会话不会被处理")
    void testCheckTimeoutSessions_WaitingSessionsIgnored() {
        List<TransferRecord> allRecords = Arrays.asList(waitingSession);

        when(transferRecordRepository.findAll()).thenReturn(allRecords);

        timeoutService.checkTimeoutSessions();

        verify(transferRecordRepository, times(1)).findAll();
        verify(transferRecordRepository, never()).save(any(TransferRecord.class));
    }

    @Test
    @DisplayName("测试 checkTimeoutSessions - ended状态会话不会被处理")
    void testCheckTimeoutSessions_EndedSessionsIgnored() {
        List<TransferRecord> allRecords = Arrays.asList(endedSession);

        when(transferRecordRepository.findAll()).thenReturn(allRecords);

        timeoutService.checkTimeoutSessions();

        verify(transferRecordRepository, times(1)).findAll();
        verify(transferRecordRepository, never()).save(any(TransferRecord.class));
    }

    @Test
    @DisplayName("测试 checkTimeoutSessions - 混合状态会话只关闭超时的")
    void testCheckTimeoutSessions_MixedStates() {
        TransferRecord recentActive = new TransferRecord();
        recentActive.setId(6L);
        recentActive.setUserId(105L);
        recentActive.setToAgentId(205L);
        recentActive.setSessionStatus("active");
        recentActive.setLastMessageAt(LocalDateTime.now().minusMinutes(5));
        recentActive.setTimeoutMinutes(30);

        List<TransferRecord> allRecords = Arrays.asList(activeSession, recentActive, waitingSession);

        when(transferRecordRepository.findAll()).thenReturn(allRecords);

        timeoutService.checkTimeoutSessions();

        verify(transferRecordRepository, times(1)).findAll();
        verify(transferRecordRepository, times(1)).save(recordCaptor.capture());

        TransferRecord savedRecord = recordCaptor.getValue();
        assertEquals(1L, savedRecord.getId());
        assertEquals("ended", savedRecord.getSessionStatus());
    }

    @Test
    @DisplayName("测试 checkTimeoutSessions - last_message_at为null的会话被跳过")
    void testCheckTimeoutSessions_NullLastMessageAt() {
        TransferRecord nullLastMessage = new TransferRecord();
        nullLastMessage.setId(7L);
        nullLastMessage.setUserId(106L);
        nullLastMessage.setToAgentId(206L);
        nullLastMessage.setSessionStatus("active");
        nullLastMessage.setLastMessageAt(null);
        nullLastMessage.setTimeoutMinutes(30);

        List<TransferRecord> allRecords = Arrays.asList(nullLastMessage);

        when(transferRecordRepository.findAll()).thenReturn(allRecords);

        timeoutService.checkTimeoutSessions();

        verify(transferRecordRepository, times(1)).findAll();
        verify(transferRecordRepository, never()).save(any(TransferRecord.class));
    }

    @Test
    @DisplayName("测试 checkTimeoutSessions - 使用默认超时时间30分钟")
    void testCheckTimeoutSessions_DefaultTimeoutMinutes() {
        TransferRecord defaultTimeout = new TransferRecord();
        defaultTimeout.setId(8L);
        defaultTimeout.setUserId(107L);
        defaultTimeout.setToAgentId(207L);
        defaultTimeout.setSessionStatus("active");
        defaultTimeout.setLastMessageAt(LocalDateTime.now().minusMinutes(35));
        defaultTimeout.setTimeoutMinutes(null);

        List<TransferRecord> allRecords = Arrays.asList(defaultTimeout);

        when(transferRecordRepository.findAll()).thenReturn(allRecords);

        timeoutService.checkTimeoutSessions();

        verify(transferRecordRepository, times(1)).findAll();
        verify(transferRecordRepository, times(1)).save(recordCaptor.capture());

        TransferRecord savedRecord = recordCaptor.getValue();
        assertEquals("ended", savedRecord.getSessionStatus());
    }

    @Test
    @DisplayName("测试 checkTimeoutSessions - 自定义超时时间未到期")
    void testCheckTimeoutSessions_CustomTimeoutNotExpired() {
        TransferRecord customTimeout = new TransferRecord();
        customTimeout.setId(9L);
        customTimeout.setUserId(108L);
        customTimeout.setToAgentId(208L);
        customTimeout.setSessionStatus("active");
        customTimeout.setLastMessageAt(LocalDateTime.now().minusMinutes(50));
        customTimeout.setTimeoutMinutes(60);

        List<TransferRecord> allRecords = Arrays.asList(customTimeout);

        when(transferRecordRepository.findAll()).thenReturn(allRecords);

        timeoutService.checkTimeoutSessions();

        verify(transferRecordRepository, times(1)).findAll();
        verify(transferRecordRepository, never()).save(any(TransferRecord.class));
    }

    @Test
    @DisplayName("测试 checkTimeoutSessions - 自定义超时时间已到期")
    void testCheckTimeoutSessions_CustomTimeoutExpired() {
        TransferRecord customTimeout = new TransferRecord();
        customTimeout.setId(10L);
        customTimeout.setUserId(109L);
        customTimeout.setToAgentId(209L);
        customTimeout.setSessionStatus("active");
        customTimeout.setLastMessageAt(LocalDateTime.now().minusMinutes(70));
        customTimeout.setTimeoutMinutes(60);

        List<TransferRecord> allRecords = Arrays.asList(customTimeout);

        when(transferRecordRepository.findAll()).thenReturn(allRecords);

        timeoutService.checkTimeoutSessions();

        verify(transferRecordRepository, times(1)).findAll();
        verify(transferRecordRepository, times(1)).save(any(TransferRecord.class));
    }

    @Test
    @DisplayName("测试 closeSession - 系统消息创建和WebSocket推送")
    void testCloseSession_SystemMessageAndWebSocketPush() {
        List<TransferRecord> allRecords = Arrays.asList(activeSession);

        when(transferRecordRepository.findAll()).thenReturn(allRecords);

        timeoutService.checkTimeoutSessions();

        verify(messageService, times(1)).saveMessage(
                eq(1L),
                isNull(),
                eq(100L),
                eq("会话已因超时自动关闭"),
                eq("system"),
                eq("system_notice")
        );

        verify(messageService, times(1)).saveMessage(
                eq(1L),
                isNull(),
                eq(200L),
                eq("会话已因超时自动关闭"),
                eq("system"),
                eq("system_notice")
        );

        verify(messagingTemplate, atLeastOnce()).convertAndSend(anyString(), any(Object.class));
    }

    @Test
    @DisplayName("测试 closeSession - toAgentId为null时只发送用户消息")
    void testCloseSession_NullToAgentId() {
        TransferRecord noAgent = new TransferRecord();
        noAgent.setId(11L);
        noAgent.setUserId(110L);
        noAgent.setToAgentId(null);
        noAgent.setSessionStatus("active");
        noAgent.setLastMessageAt(LocalDateTime.now().minusMinutes(40));
        noAgent.setTimeoutMinutes(30);

        List<TransferRecord> allRecords = Arrays.asList(noAgent);

        when(transferRecordRepository.findAll()).thenReturn(allRecords);

        timeoutService.checkTimeoutSessions();

        verify(messageService, times(1)).saveMessage(
                eq(11L),
                isNull(),
                eq(110L),
                eq("会话已因超时自动关闭"),
                eq("system"),
                eq("system_notice")
        );

        verify(messageService, never()).saveMessage(
                eq(11L),
                isNull(),
                isNull(),
                anyString(),
                anyString(),
                anyString()
        );
    }

    @Test
    @DisplayName("测试 closeSession - WebSocket推送session_timeout消息")
    void testCloseSession_WebSocketSessionTimeoutMessage() {
        List<TransferRecord> allRecords = Arrays.asList(activeSession);

        when(transferRecordRepository.findAll()).thenReturn(allRecords);

        timeoutService.checkTimeoutSessions();

        verify(messagingTemplate, times(1)).convertAndSend(
                argThat(s -> s.equals("/topic/chat/1/messages")),
                any(Object.class)
        );
    }

    @Test
    @DisplayName("测试 closeSession - WebSocket推送session_ended给用户")
    void testCloseSession_WebSocketUserNotification() {
        List<TransferRecord> allRecords = Arrays.asList(activeSession);

        when(transferRecordRepository.findAll()).thenReturn(allRecords);

        timeoutService.checkTimeoutSessions();

        verify(messagingTemplate, times(1)).convertAndSend(
                argThat(s -> s.equals("/topic/user/100/service")),
                any(Object.class)
        );
    }

    @Test
    @DisplayName("测试 closeSession - WebSocket推送session_ended给客服")
    void testCloseSession_WebSocketAgentNotification() {
        List<TransferRecord> allRecords = Arrays.asList(activeSession);

        when(transferRecordRepository.findAll()).thenReturn(allRecords);

        timeoutService.checkTimeoutSessions();

        verify(messagingTemplate, times(1)).convertAndSend(
                argThat(s -> s.equals("/topic/user/200/service")),
                any(Object.class)
        );
    }

    @Test
    @DisplayName("测试 activateSession - waiting状态转为active")
    void testActivateSession_WaitingToActive() {
        TransferRecord waitingRecord = new TransferRecord();
        waitingRecord.setId(12L);
        waitingRecord.setUserId(111L);
        waitingRecord.setToAgentId(211L);
        waitingRecord.setSessionStatus("waiting");
        waitingRecord.setLastMessageAt(LocalDateTime.now().minusHours(1));

        when(transferRecordRepository.findById(12L)).thenReturn(java.util.Optional.of(waitingRecord));

        timeoutService.activateSession(12L);

        assertEquals("active", waitingRecord.getSessionStatus());
        assertNotNull(waitingRecord.getLastMessageAt());
        verify(transferRecordRepository, times(1)).save(waitingRecord);
    }

    @Test
    @DisplayName("测试 activateSession - 非waiting状态不变")
    void testActivateSession_NonWaitingUnchanged() {
        TransferRecord activeRecord = new TransferRecord();
        activeRecord.setId(13L);
        activeRecord.setUserId(112L);
        activeRecord.setToAgentId(212L);
        activeRecord.setSessionStatus("active");
        activeRecord.setLastMessageAt(LocalDateTime.now().minusHours(1));

        when(transferRecordRepository.findById(13L)).thenReturn(java.util.Optional.of(activeRecord));

        timeoutService.activateSession(13L);

        assertEquals("active", activeRecord.getSessionStatus());
        verify(transferRecordRepository, never()).save(any(TransferRecord.class));
    }

    @Test
    @DisplayName("测试 activateSession - 记录不存在抛出异常")
    void testActivateSession_RecordNotFound() {
        when(transferRecordRepository.findById(14L)).thenReturn(java.util.Optional.empty());

        assertThrows(RuntimeException.class, () -> timeoutService.activateSession(14L));
    }

    @Test
    @DisplayName("测试 checkTimeoutSessions - 空记录列表")
    void testCheckTimeoutSessions_EmptyRecords() {
        when(transferRecordRepository.findAll()).thenReturn(Arrays.asList());

        timeoutService.checkTimeoutSessions();

        verify(transferRecordRepository, times(1)).findAll();
        verify(transferRecordRepository, never()).save(any(TransferRecord.class));
    }
}
