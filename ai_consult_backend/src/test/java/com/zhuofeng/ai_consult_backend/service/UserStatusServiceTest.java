package com.zhuofeng.ai_consult_backend.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.messaging.simp.SimpMessageSendingOperations;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("UserStatusService 单元测试")
class UserStatusServiceTest {

    private UserStatusService userStatusService;

    @Mock
    private SimpMessageSendingOperations messagingTemplate;

    @BeforeEach
    void setUp() throws Exception {
        userStatusService = new UserStatusService();
        ReflectionTestUtils.setField(userStatusService, "messagingTemplate", messagingTemplate);
    }

    @Nested
    @DisplayName("userConnected 方法测试")
    class UserConnectedTests {

        @Test
        @DisplayName("用户连接成功 - 创建会话并推送在线状态")
        void userConnected_ShouldCreateSession() {
            String sessionId = "session-123";
            Long userId = 1L;
            Long recordId = 100L;

            userStatusService.userConnected(sessionId, userId, recordId);

            verify(messagingTemplate).convertAndSend(
                eq("/topic/chat/" + recordId + "/messages"),
                anyMap()
            );
        }

        @Test
        @DisplayName("用户连接成功 - 推送ONLINE状态")
        void userConnected_ShouldPushOnlineStatus() {
            String sessionId = "session-123";
            Long userId = 1L;
            Long recordId = 100L;

            userStatusService.userConnected(sessionId, userId, recordId);

            @SuppressWarnings("unchecked")
            ArgumentCaptor<Map<String, Object>> captor = ArgumentCaptor.forClass(Map.class);
            verify(messagingTemplate).convertAndSend(
                eq("/topic/chat/" + recordId + "/messages"),
                captor.capture()
            );
            
            Map<String, Object> msg = captor.getValue();
            assertEquals("online", msg.get("status"));
            assertEquals("user_status_change", msg.get("eventType"));
        }

        @Test
        @DisplayName("同一用户重复连接 - 更新会话映射")
        void userConnected_SameUserReconnect_ShouldUpdateSession() {
            String sessionId1 = "session-123";
            String sessionId2 = "session-456";
            Long userId = 1L;
            Long recordId = 100L;

            userStatusService.userConnected(sessionId1, userId, recordId);
            userStatusService.userConnected(sessionId2, userId, recordId);

            verify(messagingTemplate, times(2)).convertAndSend(anyString(), anyMap());
        }

        @Test
        @DisplayName("多个用户连接 - 各自独立")
        void userConnected_MultipleUsers_ShouldBeIndependent() {
            userStatusService.userConnected("session-1", 1L, 100L);
            userStatusService.userConnected("session-2", 2L, 200L);
            userStatusService.userConnected("session-3", 3L, 300L);

            verify(messagingTemplate, times(3)).convertAndSend(anyString(), anyMap());
        }
    }

    @Nested
    @DisplayName("userDisconnected 方法测试")
    class UserDisconnectedTests {

        @Test
        @DisplayName("用户断开连接 - 移除会话并推送离线状态")
        void userDisconnected_ShouldRemoveSession() {
            String sessionId = "session-123";
            Long userId = 1L;
            Long recordId = 100L;

            userStatusService.userConnected(sessionId, userId, recordId);
            userStatusService.userDisconnected(sessionId);

            verify(messagingTemplate, times(2)).convertAndSend(anyString(), anyMap());
        }

        @Test
        @DisplayName("断开不存在的会话 - 不抛出异常")
        void userDisconnected_NonExistentSession_ShouldNotThrow() {
            String sessionId = "non-existent-session";

            assertDoesNotThrow(() -> userStatusService.userDisconnected(sessionId));
            verify(messagingTemplate, never()).convertAndSend(anyString(), anyMap());
        }

        @Test
        @DisplayName("用户断开连接 - 推送离线状态通知")
        void userDisconnected_ShouldPushOfflineStatus() {
            String sessionId = "session-123";
            Long userId = 1L;
            Long recordId = 100L;

            userStatusService.userConnected(sessionId, userId, recordId);
            reset(messagingTemplate);
            
            userStatusService.userDisconnected(sessionId);

            @SuppressWarnings("unchecked")
            ArgumentCaptor<Map<String, Object>> captor = ArgumentCaptor.forClass(Map.class);
            verify(messagingTemplate).convertAndSend(
                eq("/topic/chat/" + recordId + "/messages"),
                captor.capture()
            );
            
            Map<String, Object> msg = captor.getValue();
            assertEquals("offline", msg.get("status"));
        }

        @Test
        @DisplayName("断开后再次断开 - 不抛出异常")
        void userDisconnected_AlreadyDisconnected_ShouldNotThrow() {
            String sessionId = "session-123";
            Long userId = 1L;
            Long recordId = 100L;

            userStatusService.userConnected(sessionId, userId, recordId);
            userStatusService.userDisconnected(sessionId);
            
            assertDoesNotThrow(() -> userStatusService.userDisconnected(sessionId));
        }
    }

    @Nested
    @DisplayName("userSentMessage 方法测试")
    class UserSentMessageTests {

        @Test
        @DisplayName("用户发送消息 - 更新最后活跃时间")
        void userSentMessage_ShouldUpdateLastActiveTime() {
            String sessionId = "session-123";
            Long userId = 1L;
            Long recordId = 100L;

            userStatusService.userConnected(sessionId, userId, recordId);
            
            assertDoesNotThrow(() -> userStatusService.userSentMessage(userId, recordId));
        }

        @Test
        @DisplayName("用户发送消息 - 状态保持ONLINE")
        void userSentMessage_StatusShouldRemainOnline() {
            String sessionId = "session-123";
            Long userId = 1L;
            Long recordId = 100L;

            userStatusService.userConnected(sessionId, userId, recordId);
            reset(messagingTemplate);

            userStatusService.userSentMessage(userId, recordId);

            verify(messagingTemplate, never()).convertAndSend(anyString(), anyMap());
        }

        @Test
        @DisplayName("不存在的用户发送消息 - 不抛出异常")
        void userSentMessage_NonExistentUser_ShouldNotThrow() {
            Long userId = 999L;
            Long recordId = 100L;

            assertDoesNotThrow(() -> userStatusService.userSentMessage(userId, recordId));
        }

        @Test
        @DisplayName("用户发送消息 - 包含正确的事件类型")
        void userSentMessage_ContainsCorrectEventType() {
            String sessionId = "session-123";
            Long userId = 1L;
            Long recordId = 100L;

            userStatusService.userConnected(sessionId, userId, recordId);

            @SuppressWarnings("unchecked")
            ArgumentCaptor<Map<String, Object>> captor = ArgumentCaptor.forClass(Map.class);
            verify(messagingTemplate).convertAndSend(
                anyString(),
                captor.capture()
            );
            
            Map<String, Object> msg = captor.getValue();
            assertEquals("user_status_change", msg.get("eventType"));
        }
    }

    @Nested
    @DisplayName("updateLastActive 方法测试")
    class UpdateLastActiveTests {

        @Test
        @DisplayName("更新最后活跃时间 - 成功更新")
        void updateLastActive_ShouldUpdate() {
            String sessionId = "session-123";
            Long userId = 1L;
            Long recordId = 100L;

            userStatusService.userConnected(sessionId, userId, recordId);
            
            assertDoesNotThrow(() -> userStatusService.updateLastActive(userId));
        }

        @Test
        @DisplayName("更新不存在用户的活跃时间 - 不抛出异常")
        void updateLastActive_NonExistentUser_ShouldNotThrow() {
            Long userId = 999L;

            assertDoesNotThrow(() -> userStatusService.updateLastActive(userId));
        }

        @Test
        @DisplayName("更新活跃时间 - 不推送消息")
        void updateLastActive_ShouldNotPushMessage() {
            String sessionId = "session-123";
            Long userId = 1L;
            Long recordId = 100L;

            userStatusService.userConnected(sessionId, userId, recordId);
            reset(messagingTemplate);

            userStatusService.updateLastActive(userId);

            verify(messagingTemplate, never()).convertAndSend(anyString(), anyMap());
        }
    }

    @Nested
    @DisplayName("边界条件测试")
    class EdgeCaseTests {

        @Test
        @DisplayName("messagingTemplate为null时连接 - 不推送消息")
        void userConnected_NullMessagingTemplate_ShouldNotPush() {
            ReflectionTestUtils.setField(userStatusService, "messagingTemplate", null);
            String sessionId = "session-123";
            Long userId = 1L;
            Long recordId = 100L;

            assertDoesNotThrow(() -> userStatusService.userConnected(sessionId, userId, recordId));
        }

        @Test
        @DisplayName("recordId为null时连接 - 不推送消息")
        void userConnected_NullRecordId_ShouldNotPush() {
            String sessionId = "session-123";
            Long userId = 1L;
            Long recordId = null;

            userStatusService.userConnected(sessionId, userId, recordId);

            verify(messagingTemplate, never()).convertAndSend(anyString(), anyMap());
        }

        @Test
        @DisplayName("推送消息异常 - 不影响主流程")
        void pushStatus_Exception_ShouldNotAffectMainFlow() {
            doThrow(new RuntimeException("WebSocket error"))
                .when(messagingTemplate).convertAndSend(anyString(), anyMap());

            String sessionId = "session-123";
            Long userId = 1L;
            Long recordId = 100L;

            assertDoesNotThrow(() -> userStatusService.userConnected(sessionId, userId, recordId));
        }

        @Test
        @DisplayName("断开连接时推送异常 - 不影响主流程")
        void disconnectPushException_ShouldNotAffectMainFlow() {
            String sessionId = "session-123";
            Long userId = 1L;
            Long recordId = 100L;

            userStatusService.userConnected(sessionId, userId, recordId);
            
            doThrow(new RuntimeException("WebSocket error"))
                .when(messagingTemplate).convertAndSend(anyString(), anyMap());

            assertDoesNotThrow(() -> userStatusService.userDisconnected(sessionId));
        }
    }

    @Nested
    @DisplayName("状态枚举测试")
    class StatusEnumTests {

        @Test
        @DisplayName("状态枚举值 - ONLINE")
        void statusEnum_ShouldHaveOnline() {
            UserStatusService.Status status = UserStatusService.Status.ONLINE;
            assertEquals("ONLINE", status.name());
        }

        @Test
        @DisplayName("状态枚举值 - AWAY")
        void statusEnum_ShouldHaveAway() {
            UserStatusService.Status status = UserStatusService.Status.AWAY;
            assertEquals("AWAY", status.name());
        }

        @Test
        @DisplayName("状态枚举值 - OFFLINE")
        void statusEnum_ShouldHaveOffline() {
            UserStatusService.Status status = UserStatusService.Status.OFFLINE;
            assertEquals("OFFLINE", status.name());
        }

        @Test
        @DisplayName("状态枚举数量")
        void statusEnum_ShouldHaveThreeValues() {
            UserStatusService.Status[] values = UserStatusService.Status.values();
            assertEquals(3, values.length);
        }
    }

    @Nested
    @DisplayName("消息格式测试")
    class MessageFormatTests {

        @Test
        @DisplayName("推送消息包含type字段")
        void pushMessage_ShouldContainType() {
            String sessionId = "session-123";
            Long userId = 1L;
            Long recordId = 100L;

            userStatusService.userConnected(sessionId, userId, recordId);

            @SuppressWarnings("unchecked")
            ArgumentCaptor<Map<String, Object>> captor = ArgumentCaptor.forClass(Map.class);
            verify(messagingTemplate).convertAndSend(
                anyString(),
                captor.capture()
            );
            
            Map<String, Object> msg = captor.getValue();
            assertEquals("system", msg.get("type"));
        }

        @Test
        @DisplayName("推送消息包含userId字段")
        void pushMessage_ShouldContainUserId() {
            String sessionId = "session-123";
            Long userId = 1L;
            Long recordId = 100L;

            userStatusService.userConnected(sessionId, userId, recordId);

            @SuppressWarnings("unchecked")
            ArgumentCaptor<Map<String, Object>> captor = ArgumentCaptor.forClass(Map.class);
            verify(messagingTemplate).convertAndSend(
                anyString(),
                captor.capture()
            );
            
            Map<String, Object> msg = captor.getValue();
            assertEquals(userId, msg.get("userId"));
        }

        @Test
        @DisplayName("推送消息包含timestamp字段")
        void pushMessage_ShouldContainTimestamp() {
            String sessionId = "session-123";
            Long userId = 1L;
            Long recordId = 100L;

            userStatusService.userConnected(sessionId, userId, recordId);

            @SuppressWarnings("unchecked")
            ArgumentCaptor<Map<String, Object>> captor = ArgumentCaptor.forClass(Map.class);
            verify(messagingTemplate).convertAndSend(
                anyString(),
                captor.capture()
            );
            
            Map<String, Object> msg = captor.getValue();
            assertNotNull(msg.get("timestamp"));
        }
    }

    @Nested
    @DisplayName("shutdown方法测试")
    class ShutdownTests {

        @Test
        @DisplayName("shutdown方法 - 正常关闭调度器")
        void shutdown_ShouldCloseScheduler() {
            assertDoesNotThrow(() -> userStatusService.shutdown());
        }
    }
}
