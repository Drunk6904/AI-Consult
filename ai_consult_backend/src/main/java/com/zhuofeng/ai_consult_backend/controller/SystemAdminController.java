package com.zhuofeng.ai_consult_backend.controller;

import com.zhuofeng.ai_consult_backend.vo.ApiResponse;
import com.zhuofeng.ai_consult_backend.service.DatabaseResetService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/**
 * 系统管理控制器
 * 提供系统级管理功能（危险操作）
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/admin/system")
@PreAuthorize("hasRole('SUPER_ADMIN')")
public class SystemAdminController {

    private final DatabaseResetService databaseResetService;

    public SystemAdminController(DatabaseResetService databaseResetService) {
        this.databaseResetService = databaseResetService;
    }

    /**
     * 重置数据库（危险操作）
     * 需要 SUPER_ADMIN 权限
     */
    @PostMapping("/reset-database")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ApiResponse<Void> resetDatabase(@RequestBody ResetDatabaseRequest request) {
        log.warn("⚠️  收到数据库重置请求，操作人：{}", request.getOperator());
        
        // 验证确认令牌
        if (request.getConfirmToken() == null || !request.getConfirmToken().equals("CONFIRM_RESET")) {
            return ApiResponse.badRequest("请提供确认令牌：CONFIRM_RESET");
        }
        
        try {
            // 执行数据库重置
            databaseResetService.resetDatabase();
            
            log.info("✅ 数据库重置成功，操作人：{}", request.getOperator());
            return ApiResponse.success(null);
        } catch (Exception e) {
            log.error("❌ 数据库重置失败：{}", e.getMessage(), e);
            return ApiResponse.error(500, "数据库重置失败：" + e.getMessage());
        }
    }

    /**
     * 获取数据库状态信息
     */
    @GetMapping("/status")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    public ApiResponse<DatabaseStatus> getDatabaseStatus() {
        try {
            DatabaseStatus status = new DatabaseStatus();
            status.setTablesExist(checkTablesExist());
            status.setUserCount(getUserCount());
            status.setMessage("数据库状态正常");
            
            return ApiResponse.success(status);
        } catch (Exception e) {
            return ApiResponse.error(500, "获取数据库状态失败：" + e.getMessage());
        }
    }

    /**
     * 检查表是否存在
     */
    private boolean checkTablesExist() {
        try {
            Integer count = databaseResetService.getJdbcTemplate()
                .queryForObject("SELECT COUNT(*) FROM users", Integer.class);
            return count != null && count >= 0;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * 获取用户数量
     */
    private Long getUserCount() {
        try {
            return databaseResetService.getJdbcTemplate()
                .queryForObject("SELECT COUNT(*) FROM users", Long.class);
        } catch (Exception e) {
            return 0L;
        }
    }

    /**
     * 重置数据库请求 DTO
     */
    @lombok.Data
    @lombok.AllArgsConstructor
    @lombok.NoArgsConstructor
    public static class ResetDatabaseRequest {
        /**
         * 操作人（用于日志记录）
         */
        private String operator;
        
        /**
         * 确认令牌（必须为 "CONFIRM_RESET"）
         */
        private String confirmToken;
    }

    /**
     * 数据库状态 DTO
     */
    @lombok.Data
    @lombok.AllArgsConstructor
    @lombok.NoArgsConstructor
    public static class DatabaseStatus {
        /**
         * 表是否存在
         */
        private boolean tablesExist;
        
        /**
         * 用户数量
         */
        private Long userCount;
        
        /**
         * 状态消息
         */
        private String message;
    }
}
