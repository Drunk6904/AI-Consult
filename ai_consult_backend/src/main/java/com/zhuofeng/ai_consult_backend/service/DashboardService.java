package com.zhuofeng.ai_consult_backend.service;

import com.zhuofeng.ai_consult_backend.dto.DashboardStatsDTO;
import com.zhuofeng.ai_consult_backend.dto.RecentActivityDTO;
import com.zhuofeng.ai_consult_backend.repository.UserRepository;
import com.zhuofeng.ai_consult_backend.repository.ChatMessageRepository;
import com.zhuofeng.ai_consult_backend.repository.DocumentProcessTaskRepository;
import com.zhuofeng.ai_consult_backend.model.ChatMessage;
import com.zhuofeng.ai_consult_backend.model.DocumentProcessTask;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class DashboardService {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ChatMessageRepository chatMessageRepository;

    @Autowired
    private DocumentProcessTaskRepository documentProcessTaskRepository;

    @Autowired
    private EntityManager entityManager;

    public DashboardStatsDTO getStats() {
        Long userCount = userRepository.count();

        Query apiCallQuery = entityManager.createNativeQuery(
            "SELECT COUNT(*) FROM chat_messages WHERE role = 'assistant'"
        );
        Long apiCallCount = ((Number) apiCallQuery.getSingleResult()).longValue();

        Long documentCount = documentProcessTaskRepository.count();

        Query wordCountQuery = entityManager.createNativeQuery(
            "SELECT COALESCE(SUM(CHAR_LENGTH(content)), 0) FROM chat_messages WHERE role = 'assistant'"
        );
        Long totalWordCount = ((Number) wordCountQuery.getSingleResult()).longValue();

        Double userCountTrend = calculateUserCountTrend();
        Double apiCallCountTrend = calculateApiCallCountTrend();
        Double documentCountTrend = calculateDocumentCountTrend();

        return new DashboardStatsDTO(
            userCount, apiCallCount, documentCount, totalWordCount,
            userCountTrend, apiCallCountTrend, documentCountTrend, null
        );
    }

    private Double calculateUserCountTrend() {
        try {
            LocalDate today = LocalDate.now();
            LocalDate yesterday = today.minusDays(1);
            
            LocalDateTime todayStart = today.atStartOfDay();
            LocalDateTime todayEnd = today.plusDays(1).atStartOfDay();
            LocalDateTime yesterdayStart = yesterday.atStartOfDay();
            LocalDateTime yesterdayEnd = todayStart;

            Query todayQuery = entityManager.createNativeQuery(
                "SELECT COUNT(*) FROM users WHERE created_at >= ? AND created_at < ?"
            );
            todayQuery.setParameter(1, todayStart);
            todayQuery.setParameter(2, todayEnd);
            Long todayCount = ((Number) todayQuery.getSingleResult()).longValue();

            Query yesterdayQuery = entityManager.createNativeQuery(
                "SELECT COUNT(*) FROM users WHERE created_at >= ? AND created_at < ?"
            );
            yesterdayQuery.setParameter(1, yesterdayStart);
            yesterdayQuery.setParameter(2, yesterdayEnd);
            Long yesterdayCount = ((Number) yesterdayQuery.getSingleResult()).longValue();

            return calculateTrendPercentage(todayCount, yesterdayCount);
        } catch (Exception e) {
            return null;
        }
    }

    private Double calculateApiCallCountTrend() {
        try {
            LocalDate today = LocalDate.now();
            LocalDate yesterday = today.minusDays(1);
            
            LocalDateTime todayStart = today.atStartOfDay();
            LocalDateTime todayEnd = today.plusDays(1).atStartOfDay();
            LocalDateTime yesterdayStart = yesterday.atStartOfDay();
            LocalDateTime yesterdayEnd = todayStart;

            Query todayQuery = entityManager.createNativeQuery(
                "SELECT COUNT(*) FROM chat_messages WHERE role = 'assistant' AND created_at >= ? AND created_at < ?"
            );
            todayQuery.setParameter(1, todayStart);
            todayQuery.setParameter(2, todayEnd);
            Long todayCount = ((Number) todayQuery.getSingleResult()).longValue();

            Query yesterdayQuery = entityManager.createNativeQuery(
                "SELECT COUNT(*) FROM chat_messages WHERE role = 'assistant' AND created_at >= ? AND created_at < ?"
            );
            yesterdayQuery.setParameter(1, yesterdayStart);
            yesterdayQuery.setParameter(2, yesterdayEnd);
            Long yesterdayCount = ((Number) yesterdayQuery.getSingleResult()).longValue();

            return calculateTrendPercentage(todayCount, yesterdayCount);
        } catch (Exception e) {
            return null;
        }
    }

    private Double calculateDocumentCountTrend() {
        try {
            LocalDate today = LocalDate.now();
            LocalDate yesterday = today.minusDays(1);
            
            LocalDateTime todayStart = today.atStartOfDay();
            LocalDateTime todayEnd = today.plusDays(1).atStartOfDay();
            LocalDateTime yesterdayStart = yesterday.atStartOfDay();
            LocalDateTime yesterdayEnd = todayStart;

            Query todayQuery = entityManager.createNativeQuery(
                "SELECT COUNT(*) FROM document_process_task WHERE created_at >= ? AND created_at < ?"
            );
            todayQuery.setParameter(1, todayStart);
            todayQuery.setParameter(2, todayEnd);
            Long todayCount = ((Number) todayQuery.getSingleResult()).longValue();

            Query yesterdayQuery = entityManager.createNativeQuery(
                "SELECT COUNT(*) FROM document_process_task WHERE created_at >= ? AND created_at < ?"
            );
            yesterdayQuery.setParameter(1, yesterdayStart);
            yesterdayQuery.setParameter(2, yesterdayEnd);
            Long yesterdayCount = ((Number) yesterdayQuery.getSingleResult()).longValue();

            return calculateTrendPercentage(todayCount, yesterdayCount);
        } catch (Exception e) {
            return null;
        }
    }

    private Double calculateTrendPercentage(Long todayCount, Long yesterdayCount) {
        if (yesterdayCount == null || yesterdayCount == 0) {
            if (todayCount != null && todayCount > 0) {
                return 100.0;
            }
            return null;
        }
        if (todayCount == null) {
            return null;
        }
        return ((todayCount - yesterdayCount) * 100.0) / yesterdayCount;
    }

    public List<RecentActivityDTO> getRecentActivities(int limit) {
        List<RecentActivityDTO> activities = new ArrayList<>();

        List<DocumentProcessTask> recentDocs = documentProcessTaskRepository
            .findTop5ByOrderByCreatedAtDesc();

        for (DocumentProcessTask doc : recentDocs) {
            String type = "文档上传";
            String description = "上传了文档: " + doc.getFileName();
            if ("processed".equals(doc.getStatus())) {
                type = "文档处理";
                description = "处理完成: " + doc.getFileName();
            }
            activities.add(new RecentActivityDTO(doc.getCreatedAt(), type, description));
        }

        Query recentMessagesQuery = entityManager.createNativeQuery(
            "SELECT created_at, role, content FROM chat_messages " +
            "ORDER BY created_at DESC LIMIT :limit"
        );
        recentMessagesQuery.setParameter("limit", limit);

        @SuppressWarnings("unchecked")
        List<Object[]> messageResults = recentMessagesQuery.getResultList();

        for (Object[] row : messageResults) {
            java.sql.Timestamp timestamp = (java.sql.Timestamp) row[0];
            String role = (String) row[1];
            String content = (String) row[2];

            LocalDateTime time = timestamp.toLocalDateTime();
            String type = "user".equals(role) ? "用户提问" : "AI 回答";
            String description = content != null && content.length() > 50 
                ? content.substring(0, 50) + "..." 
                : (content != null ? content : "");

            activities.add(new RecentActivityDTO(time, type, description));
        }

        activities.sort((a, b) -> b.time().compareTo(a.time()));

        return activities.stream().limit(limit).toList();
    }
}
