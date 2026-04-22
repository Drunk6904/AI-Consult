package com.zhuofeng.ai_consult_backend.controller;

import com.zhuofeng.ai_consult_backend.service.SystemConfigService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/admin/system")
public class SystemConfigController {
    
    private final SystemConfigService systemConfigService;
    
    public SystemConfigController(SystemConfigService systemConfigService) {
        this.systemConfigService = systemConfigService;
    }
    
    @GetMapping("/config")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN') or hasAuthority('system:config')")
    public ResponseEntity<Map<String, Object>> getConfigs() {
        Map<String, Object> response = new HashMap<>();
        try {
            Map<String, Object> configs = systemConfigService.getAllConfigs();
            response.put("code", 200);
            response.put("message", "success");
            response.put("data", configs);
            response.put("timestamp", System.currentTimeMillis());
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("code", 500);
            response.put("message", e.getMessage());
            response.put("timestamp", System.currentTimeMillis());
            return ResponseEntity.internalServerError().body(response);
        }
    }
    
    @PutMapping("/config")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN') or hasAuthority('system:config')")
    public ResponseEntity<Map<String, Object>> updateConfigs(@RequestBody Map<String, String> configs) {
        Map<String, Object> response = new HashMap<>();
        try {
            systemConfigService.updateConfigs(configs);
            response.put("code", 200);
            response.put("message", "配置更新成功");
            response.put("timestamp", System.currentTimeMillis());
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("code", 500);
            response.put("message", e.getMessage());
            response.put("timestamp", System.currentTimeMillis());
            return ResponseEntity.internalServerError().body(response);
        }
    }
    
    @PostMapping("/config/test-dify")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN') or hasAuthority('system:config')")
    public ResponseEntity<Map<String, Object>> testDifyConnection(@RequestBody Map<String, String> requestBody) {
        Map<String, Object> response = new HashMap<>();
        try {
            String apiUrl = requestBody.get("apiUrl");
            String apiKey = requestBody.get("apiKey");

            if (apiUrl == null || apiKey == null) {
                response.put("code", 400);
                response.put("message", "API URL 和 API Key 不能为空");
                response.put("timestamp", System.currentTimeMillis());
                return ResponseEntity.badRequest().body(response);
            }

            WebClient testClient = WebClient.builder()
                .baseUrl(apiUrl)
                .defaultHeader("Authorization", "Bearer " + apiKey)
                .build();

            Mono<Map> result = testClient.get()
                .uri("/info")
                .retrieve()
                .bodyToMono(Map.class);

            Map<String, Object> difyInfo = result.block();

            response.put("code", 200);
            response.put("message", "Dify连接成功");
            response.put("data", difyInfo);
            response.put("timestamp", System.currentTimeMillis());
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("code", 500);
            response.put("message", "Dify连接失败: " + e.getMessage());
            response.put("timestamp", System.currentTimeMillis());
            return ResponseEntity.internalServerError().body(response);
        }
    }

    @GetMapping("/config/defaults")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN') or hasAuthority('system:config')")
    public ResponseEntity<Map<String, Object>> getDefaultConfigs() {
        Map<String, Object> response = new HashMap<>();
        try {
            Map<String, String> defaults = systemConfigService.getDefaultConfigs();
            response.put("code", 200);
            response.put("message", "success");
            response.put("data", defaults);
            response.put("timestamp", System.currentTimeMillis());
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("code", 500);
            response.put("message", e.getMessage());
            response.put("timestamp", System.currentTimeMillis());
            return ResponseEntity.internalServerError().body(response);
        }
    }

    @PostMapping("/config/reset")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN') or hasAuthority('system:config')")
    public ResponseEntity<Map<String, Object>> resetToDefaults() {
        Map<String, Object> response = new HashMap<>();
        try {
            systemConfigService.resetToDefaults();
            response.put("code", 200);
            response.put("message", "配置已恢复到默认值");
            response.put("timestamp", System.currentTimeMillis());
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("code", 500);
            response.put("message", e.getMessage());
            response.put("timestamp", System.currentTimeMillis());
            return ResponseEntity.internalServerError().body(response);
        }
    }
}
