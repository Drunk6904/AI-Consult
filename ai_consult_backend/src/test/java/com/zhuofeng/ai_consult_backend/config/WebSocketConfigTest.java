package com.zhuofeng.ai_consult_backend.config;

import com.zhuofeng.ai_consult_backend.common.BaseTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@DisplayName("WebSocketConfig 单元测试")
class WebSocketConfigTest extends BaseTest {

    private WebSocketConfig webSocketConfig;
    private StompHandler stompHandler;

    @Override
    public void init() {
        stompHandler = mock(StompHandler.class);
        webSocketConfig = new WebSocketConfig(stompHandler);
    }

    @BeforeEach
    public void setUp() {
        stompHandler = mock(StompHandler.class);
        webSocketConfig = new WebSocketConfig(stompHandler);
    }

    @Test
    @DisplayName("测试消息代理配置")
    void testConfigureMessageBroker() {
        MessageBrokerRegistry registry = mock(MessageBrokerRegistry.class);

        webSocketConfig.configureMessageBroker(registry);

        verify(registry).enableSimpleBroker("/topic", "/queue");
        verify(registry).setApplicationDestinationPrefixes("/app");
        verify(registry).setUserDestinationPrefix("/user");
        verifyNoMoreInteractions(registry);
    }

    @Test
    @DisplayName("测试消息代理配置 - 验证路径正确性")
    void testConfigureMessageBroker_PathValidation() {
        MessageBrokerRegistry registry = mock(MessageBrokerRegistry.class);

        webSocketConfig.configureMessageBroker(registry);

        verify(registry).enableSimpleBroker(eq("/topic"), eq("/queue"));
        verify(registry).setApplicationDestinationPrefixes(eq("/app"));
        verify(registry).setUserDestinationPrefix(eq("/user"));
    }

    @Test
    @DisplayName("测试 WebSocketConfig 实例化")
    void testWebSocketConfig_Instantiation() {
        assertNotNull(webSocketConfig);
        assertTrue(webSocketConfig instanceof org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer);
    }

    @Test
    @DisplayName("测试配置类注解")
    void testConfigurationAnnotations() {
        assertTrue(webSocketConfig.getClass().isAnnotationPresent(org.springframework.context.annotation.Configuration.class));
        assertTrue(webSocketConfig.getClass().isAnnotationPresent(org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker.class));
    }
}
