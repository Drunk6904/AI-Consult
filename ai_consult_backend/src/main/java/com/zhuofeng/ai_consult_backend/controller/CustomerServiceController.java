package com.zhuofeng.ai_consult_backend.controller;

import com.zhuofeng.ai_consult_backend.model.TransferRecord;
import com.zhuofeng.ai_consult_backend.service.CustomerServiceService;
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
    
    public CustomerServiceController(CustomerServiceService customerServiceService) {
        this.customerServiceService = customerServiceService;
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
        // TODO: 从 JWT token 中获取用户 ID
        // 这里暂时返回 1 作为示例
        return 1L;
    }
}
