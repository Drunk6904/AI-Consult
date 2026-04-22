package com.zhuofeng.ai_consult_backend.service;

import com.zhuofeng.ai_consult_backend.dto.AnalyticsOverviewDTO;
import com.zhuofeng.ai_consult_backend.dto.HourlyDistributionDTO;
import com.zhuofeng.ai_consult_backend.dto.LowConfidenceQuestionDTO;
import com.zhuofeng.ai_consult_backend.dto.TopQuestionDTO;
import com.zhuofeng.ai_consult_backend.repository.ChatMessageRepository;
import com.zhuofeng.ai_consult_backend.repository.ChatSessionRepository;
import com.zhuofeng.ai_consult_backend.repository.TransferRecordRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import java.util.ArrayList;
import java.util.List;

@Service
public class AnalyticsService {

    @Autowired
    private ChatMessageRepository chatMessageRepository;

    @Autowired
    private ChatSessionRepository chatSessionRepository;

    @Autowired
    private TransferRecordRepository transferRecordRepository;

    @Autowired
    private EntityManager entityManager;

    public AnalyticsOverviewDTO getOverview() {
        Query totalQueriesQuery = entityManager.createNativeQuery(
            "SELECT COUNT(*) FROM chat_messages WHERE role = 'assistant'"
        );
        Long totalQueries = ((Number) totalQueriesQuery.getSingleResult()).longValue();

        Query uniqueUsersQuery = entityManager.createNativeQuery(
            "SELECT COUNT(DISTINCT user_id) FROM chat_sessions WHERE user_id IS NOT NULL"
        );
        Long uniqueUsers = ((Number) uniqueUsersQuery.getSingleResult()).longValue();

        Query avgConfidenceQuery = entityManager.createNativeQuery(
            "SELECT COALESCE(AVG(confidence), 0) FROM chat_messages WHERE role = 'assistant' AND confidence IS NOT NULL"
        );
        Double avgConfidenceRaw = ((Number) avgConfidenceQuery.getSingleResult()).doubleValue();
        Double avgConfidence = avgConfidenceRaw * 100;

        Query totalSessionsQuery = entityManager.createNativeQuery(
            "SELECT COUNT(*) FROM chat_sessions"
        );
        Long totalSessions = ((Number) totalSessionsQuery.getSingleResult()).longValue();

        Query transferCountQuery = entityManager.createNativeQuery(
            "SELECT COUNT(*) FROM transfer_records"
        );
        Long transferCount = ((Number) transferCountQuery.getSingleResult()).longValue();

        Double humanTransferRate = totalSessions > 0 
            ? (transferCount.doubleValue() / totalSessions.doubleValue()) * 100 
            : 0.0;

        return new AnalyticsOverviewDTO(totalQueries, uniqueUsers, avgConfidence, humanTransferRate);
    }

    public List<TopQuestionDTO> getTopQuestions(int limit) {
        Query query = entityManager.createNativeQuery(
            "SELECT content, COUNT(*) as cnt FROM chat_messages " +
            "WHERE role = 'user' AND content IS NOT NULL " +
            "GROUP BY content " +
            "ORDER BY cnt DESC " +
            "LIMIT :limit"
        );
        query.setParameter("limit", limit);

        @SuppressWarnings("unchecked")
        List<Object[]> results = query.getResultList();

        List<TopQuestionDTO> topQuestions = new ArrayList<>();
        for (Object[] row : results) {
            String question = (String) row[0];
            Long count = ((Number) row[1]).longValue();
            topQuestions.add(new TopQuestionDTO(question, count));
        }

        return topQuestions;
    }

    public List<LowConfidenceQuestionDTO> getLowConfidenceQuestions(double threshold) {
        Query query = entityManager.createNativeQuery(
            "SELECT u.content as question, AVG(a.confidence) as avg_conf, COUNT(*) as cnt " +
            "FROM chat_messages a " +
            "JOIN chat_messages u ON a.session_id = u.session_id " +
            "AND u.role = 'user' AND u.created_at < a.created_at " +
            "WHERE a.role = 'assistant' AND a.confidence IS NOT NULL AND a.confidence < :threshold " +
            "GROUP BY u.content " +
            "ORDER BY avg_conf ASC"
        );
        query.setParameter("threshold", threshold);

        @SuppressWarnings("unchecked")
        List<Object[]> results = query.getResultList();

        List<LowConfidenceQuestionDTO> lowConfidenceQuestions = new ArrayList<>();
        for (Object[] row : results) {
            String question = (String) row[0];
            Double avgConfidenceRaw = ((Number) row[1]).doubleValue();
            Double avgConfidence = avgConfidenceRaw * 100;
            Long count = ((Number) row[2]).longValue();
            lowConfidenceQuestions.add(new LowConfidenceQuestionDTO(question, avgConfidence, count));
        }

        return lowConfidenceQuestions;
    }

    public List<HourlyDistributionDTO> getHourlyDistribution() {
        Query query = entityManager.createNativeQuery(
            "SELECT EXTRACT(HOUR FROM created_at) as hour, COUNT(*) as cnt " +
            "FROM chat_messages " +
            "GROUP BY EXTRACT(HOUR FROM created_at) " +
            "ORDER BY hour"
        );

        @SuppressWarnings("unchecked")
        List<Object[]> results = query.getResultList();

        List<HourlyDistributionDTO> hourlyDistribution = new ArrayList<>();
        for (Object[] row : results) {
            Integer hour = ((Number) row[0]).intValue();
            Long messageCount = ((Number) row[1]).longValue();
            hourlyDistribution.add(new HourlyDistributionDTO(hour, messageCount));
        }

        return hourlyDistribution;
    }
}
