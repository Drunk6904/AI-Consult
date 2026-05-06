package com.zhuofeng.ai_consult_backend.controller;

import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.handler.annotation.SendTo;
import org.springframework.messaging.simp.SimpMessageSendingOperations;
import org.springframework.messaging.simp.annotation.SubscribeMapping;
import org.springframework.stereotype.Controller;

import java.util.Map;

@Controller
public class WebSocketMessageController {
    
    private final SimpMessageSendingOperations messagingTemplate;
    
    public WebSocketMessageController(SimpMessageSendingOperations messagingTemplate) {
        this.messagingTemplate = messagingTemplate;
    }
    
    /**
     * 处理客户端发送的消息
     */
    @MessageMapping("/chat.sendMessage")
    @SendTo("/topic/public")
    public Map<String, Object> sendMessage(@Payload Map<String, Object> message) {
        return message;
    }
    
    /**
     * 处理用户加入聊天室
     */
    @MessageMapping("/chat.addUser")
    @SendTo("/topic/public")
    public Map<String, Object> addUser(@Payload Map<String, Object> user) {
        messagingTemplate.convertAndSend("/topic/public", (Object) Map.of(
            "type", "user_joined",
            "username", user.get("username")
        ));
        return user;
    }
    
    /**
     * 订阅公开聊天主题
     */
    @SubscribeMapping("/topic/public")
    public void subscribeToPublicTopic() {
        // 客户端订阅公开聊天主题
    }
}
