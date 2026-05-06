package com.zhuofeng.ai_consult_backend.controller;

import com.zhuofeng.ai_consult_backend.dto.*;
import com.zhuofeng.ai_consult_backend.service.AnalyticsService;
import com.zhuofeng.ai_consult_backend.service.QuestionClassificationTaskService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/analytics")
public class AnalyticsController {

    private final AnalyticsService analyticsService;
    private final QuestionClassificationTaskService classificationTaskService;

    public AnalyticsController(AnalyticsService analyticsService, 
                               QuestionClassificationTaskService classificationTaskService) {
        this.analyticsService = analyticsService;
        this.classificationTaskService = classificationTaskService;
    }

    @GetMapping("/overview")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    public ResponseEntity<Map<String, Object>> getOverview() {
        Map<String, Object> response = new HashMap<>();
        try {
            AnalyticsOverviewDTO data = analyticsService.getOverview();
            response.put("success", true);
            response.put("data", data);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.internalServerError().body(response);
        }
    }

    @GetMapping("/top-questions")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    public ResponseEntity<Map<String, Object>> getTopQuestions(
            @RequestParam(value = "limit", defaultValue = "10") int limit) {
        Map<String, Object> response = new HashMap<>();
        try {
            List<TopQuestionDTO> data = analyticsService.getTopQuestions(limit);
            response.put("success", true);
            response.put("data", data);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.internalServerError().body(response);
        }
    }

    @GetMapping("/categorized-questions")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    public ResponseEntity<Map<String, Object>> getCategorizedQuestions(
            @RequestParam(value = "limit", defaultValue = "10") int limit) {
        Map<String, Object> response = new HashMap<>();
        try {
            List<CategorizedQuestionsDTO> data = analyticsService.getCategorizedQuestions(limit);
            response.put("success", true);
            response.put("data", data);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.internalServerError().body(response);
        }
    }

    @GetMapping("/grouped-questions")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    public ResponseEntity<Map<String, Object>> getGroupedQuestions(
            @RequestParam(value = "limit", defaultValue = "10") int limit) {
        Map<String, Object> response = new HashMap<>();
        try {
            List<TopQuestionDTO> data = analyticsService.getSimilarQuestionsGrouped(limit);
            response.put("success", true);
            response.put("data", data);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.internalServerError().body(response);
        }
    }

    @GetMapping("/response-time")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    public ResponseEntity<Map<String, Object>> getResponseTimeStats() {
        Map<String, Object> response = new HashMap<>();
        try {
            ResponseTimeDTO data = analyticsService.getResponseTimeStats();
            response.put("success", true);
            response.put("data", data);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.internalServerError().body(response);
        }
    }

    @GetMapping("/session-length")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    public ResponseEntity<Map<String, Object>> getSessionLengthStats() {
        Map<String, Object> response = new HashMap<>();
        try {
            SessionLengthDTO data = analyticsService.getSessionLengthStats();
            response.put("success", true);
            response.put("data", data);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.internalServerError().body(response);
        }
    }

    @GetMapping("/low-confidence")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    public ResponseEntity<Map<String, Object>> getLowConfidenceQuestions(
            @RequestParam(value = "threshold", defaultValue = "0.7") double threshold) {
        Map<String, Object> response = new HashMap<>();
        try {
            List<LowConfidenceQuestionDTO> data = analyticsService.getLowConfidenceQuestions(threshold);
            response.put("success", true);
            response.put("data", data);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.internalServerError().body(response);
        }
    }

    @GetMapping("/hourly-distribution")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    public ResponseEntity<Map<String, Object>> getHourlyDistribution() {
        Map<String, Object> response = new HashMap<>();
        try {
            List<HourlyDistributionDTO> data = analyticsService.getHourlyDistribution();
            response.put("success", true);
            response.put("data", data);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.internalServerError().body(response);
        }
    }

    @GetMapping("/wordcloud")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    public ResponseEntity<Map<String, Object>> getWordCloud(
            @RequestParam(value = "limit", defaultValue = "50") int limit) {
        Map<String, Object> response = new HashMap<>();
        try {
            List<Map<String, Object>> data = analyticsService.getWordCloud(limit);
            response.put("success", true);
            response.put("data", data);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.internalServerError().body(response);
        }
    }

    @PostMapping("/classification/start")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    public ResponseEntity<Map<String, Object>> startClassification(
            @RequestParam(value = "limit", defaultValue = "100") int limit) {
        Map<String, Object> response = new HashMap<>();
        try {
            String taskId = classificationTaskService.startClassificationTask(limit);
            response.put("success", true);
            response.put("taskId", taskId);
            response.put("message", "分类任务已启动");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.internalServerError().body(response);
        }
    }

    @GetMapping("/classification/status/{taskId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    public ResponseEntity<Map<String, Object>> getClassificationStatus(@PathVariable String taskId) {
        Map<String, Object> response = new HashMap<>();
        try {
            QuestionClassificationTaskService.ClassificationTask task = classificationTaskService.getTaskStatus(taskId);
            if (task == null) {
                response.put("success", false);
                response.put("message", "任务不存在");
                return ResponseEntity.status(404).body(response);
            }
            
            Map<String, Object> statusData = new HashMap<>();
            statusData.put("taskId", task.getTaskId());
            statusData.put("status", task.getStatus().name());
            statusData.put("total", task.getTotal());
            statusData.put("processed", task.getProcessed());
            statusData.put("failed", task.getFailed());
            statusData.put("progress", task.getProgress());
            statusData.put("elapsedTime", task.getElapsedTime());
            
            if (task.getStatus() == QuestionClassificationTaskService.ClassificationTask.TaskStatus.COMPLETED) {
                statusData.put("result", task.getResult());
                statusData.put("classificationStats", task.getClassificationStats());
            }
            if (task.getErrorMessage() != null) {
                statusData.put("errorMessage", task.getErrorMessage());
            }
            
            response.put("success", true);
            response.put("data", statusData);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.internalServerError().body(response);
        }
    }

    @PostMapping("/classification/cancel/{taskId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    public ResponseEntity<Map<String, Object>> cancelClassification(@PathVariable String taskId) {
        Map<String, Object> response = new HashMap<>();
        try {
            classificationTaskService.cancelTask(taskId);
            response.put("success", true);
            response.put("message", "任务已取消");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.internalServerError().body(response);
        }
    }
}
