package com.zhuofeng.ai_consult_backend.config;

import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.stereotype.Component;

import com.zhuofeng.ai_consult_backend.service.JwtService;

@Component
public class StompHandler implements ChannelInterceptor {

    private final JwtService jwtService;
    private final UserDetailsService userDetailsService;

    public StompHandler(JwtService jwtService, UserDetailsService userDetailsService) {
        this.jwtService = jwtService;
        this.userDetailsService = userDetailsService;
    }

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        
        System.out.println("========== [STOMP 拦截器入口] ==========");
        System.out.println("消息类型：" + (message != null ? message.getClass().getSimpleName() : "null"));
        
        if (accessor != null) {
            System.out.println("【STOMP 拦截器】命令：" + accessor.getCommand());
            System.out.println("【STOMP 拦截器】当前用户：" + accessor.getUser());
            
            if (StompCommand.CONNECT.equals(accessor.getCommand())) {
                System.out.println("【STOMP 拦截器】处理 CONNECT 命令");
                String authorizationHeader = accessor.getFirstNativeHeader("Authorization");
                System.out.println("【STOMP 拦截器】Authorization 头：" + (authorizationHeader != null ? "存在" : "不存在"));
                
                if (authorizationHeader != null && authorizationHeader.startsWith("Bearer ")) {
                    String token = authorizationHeader.substring(7);
                    String username = jwtService.extractUsername(token);
                    System.out.println("【STOMP 拦截器】提取的用户名：" + username);
                    
                    if (username != null && jwtService.validateToken(token, username)) {
                        UserDetails userDetails = userDetailsService.loadUserByUsername(username);
                        Authentication authentication = new UsernamePasswordAuthenticationToken(
                                userDetails, null, userDetails.getAuthorities());
                        accessor.setUser(authentication);
                        System.out.println("✓ STOMP 连接认证成功：用户=" + username);
                        System.out.println("✓ STOMP 用户已设置：" + accessor.getUser());
                        System.out.println("✓ 用户 Principal: " + authentication.getPrincipal());
                    } else {
                        System.out.println("✗ STOMP 连接认证失败：Token 无效，用户=" + username);
                    }
                } else {
                    System.out.println("✗ STOMP 连接认证失败：缺少 Authorization 头");
                }
            } else if (StompCommand.SUBSCRIBE.equals(accessor.getCommand())) {
                String destination = accessor.getDestination();
                System.out.println("【STOMP 拦截器】处理 SUBSCRIBE 命令，目标：" + destination);
                System.out.println("【STOMP 拦截器】当前用户 Principal: " + accessor.getUser());
            }
        } else {
            System.out.println("【STOMP 拦截器】accessor 为 null");
        }
        System.out.println("========================================");
        
        return message;
    }
}
