package com.zhuofeng.ai_consult_backend.controller;

import com.zhuofeng.ai_consult_backend.model.TransferRecord;
import com.zhuofeng.ai_consult_backend.model.User;
import com.zhuofeng.ai_consult_backend.service.CustomerServiceService;
import com.zhuofeng.ai_consult_backend.service.UserService;
import com.zhuofeng.ai_consult_backend.vo.ApiResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/customer-service")
public class CustomerServiceController {
    
    private final CustomerServiceService customerServiceService;
    private final UserService userService;
    
    public CustomerServiceController(CustomerServiceService customerServiceService, UserService userService) {
        this.customerServiceService = customerServiceService;
        this.userService = userService;
    }
    
    /**
     * 请求人工客服
     */
    @PostMapping("/request")
    public ResponseEntity<ApiResponse<?>> requestAgent(
            Authentication authentication,
            @RequestBody Map<String, String> request) {
        try {
            Long userId = getUserId(authentication);
            String reason = request.get("reason");
            
            TransferRecord record = customerServiceService.requestAgent(userId, reason);
            return ResponseEntity.ok(ApiResponse.success("请求已发送，等待客服接单", record));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }
    
    /**
     * 客服抢单
     */
    @PostMapping("/grab/{recordId}")
    public ResponseEntity<ApiResponse<?>> grabRequest(
            Authentication authentication,
            @PathVariable Long recordId) {
        try {
            Long agentId = getUserId(authentication);
            TransferRecord record = customerServiceService.grabRequest(recordId, agentId);
            return ResponseEntity.ok(ApiResponse.success("抢单成功", record));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }
    
    /**
     * 获取待处理请求列表（客服专用）
     */
    @GetMapping("/requests/pending")
    public ResponseEntity<ApiResponse<?>> getPendingRequests() {
        try {
            List<TransferRecord> requests = customerServiceService.getPendingRequests();
            return ResponseEntity.ok(ApiResponse.success(requests));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }
    
    /**
     * 获取用户的转接记录
     */
    @GetMapping("/records")
    public ResponseEntity<ApiResponse<?>> getUserRecords(Authentication authentication) {
        try {
            Long userId = getUserId(authentication);
            List<TransferRecord> records = customerServiceService.getUserRecords(userId);
            return ResponseEntity.ok(ApiResponse.success(records));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }
    
    private Long getUserId(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new RuntimeException("用户未登录");
        }
        
        // 从 Principal 获取用户名
        String username;
        Object principal = authentication.getPrincipal();
        
        if (principal instanceof User) {
            // 如果是 User 实体，直接返回 ID
            return ((User) principal).getId();
        } else if (principal instanceof org.springframework.security.core.userdetails.User) {
            // 如果是 Spring Security 的 UserDetails
            username = ((org.springframework.security.core.userdetails.User) principal).getUsername();
        } else {
            username = principal.toString();
        }
        
        // 通过用户名查询用户 ID
        User user = userService.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("用户不存在: " + username));
        return user.getId();
    }
}
