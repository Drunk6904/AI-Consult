package com.zhuofeng.ai_consult_backend.config;

import com.zhuofeng.ai_consult_backend.filter.JwtAuthenticationFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;

    public SecurityConfig(JwtAuthenticationFilter jwtAuthenticationFilter) {
        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .cors(cors -> cors
                        .configurationSource(request -> {
                            org.springframework.web.cors.CorsConfiguration config = new org.springframework.web.cors.CorsConfiguration();
                            config.setAllowedOriginPatterns(
                                    java.util.Arrays.asList("http://localhost:*", "http://127.0.0.1:*"));
                            config.setAllowedMethods(
                                    java.util.Arrays.asList("GET", "POST", "PUT", "DELETE", "OPTIONS"));
                            config.setAllowedHeaders(java.util.Arrays.asList("*"));
                            config.setAllowCredentials(true);
                            config.setMaxAge(3600L);
                            return config;
                        }))
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        // 公开接口
                        .requestMatchers("/api/v1/auth/**").permitAll()
                        .requestMatchers("/api/health/**").permitAll()
                        .requestMatchers("/api/v1/health/**").permitAll()
                        // WebSocket 端点
                        .requestMatchers("/ws/**").permitAll()
                        // 聊天接口允许未注册用户访问
                        .requestMatchers("/api/v1/chat/**").permitAll()
                        // 工作流接口允许未注册用户访问
                        .requestMatchers("/api/v1/workflow/**").permitAll()
                        // 客服接口需要认证
                        .requestMatchers("/api/v1/customer-service/**").authenticated()
                        // 需要认证的接口
                        .requestMatchers("/api/v1/roles/**").authenticated()
                        .requestMatchers("/api/v1/permissions/**").authenticated()
                        .requestMatchers("/api/v1/users/**").authenticated()
                        // 知识库接口需要认证
                        .requestMatchers("/api/v1/knowledge/**").authenticated()
                        // 文档处理接口需要认证
                        .requestMatchers("/api/v1/document-process/**").authenticated()
                        // 订单接口允许认证用户访问
                        .requestMatchers("/api/v1/orders/**").permitAll()
                        // 服务记录接口允许认证用户访问
                        .requestMatchers("/api/v1/service-records/**").permitAll()
                        // 其他接口需要认证
                        .anyRequest().authenticated())
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
