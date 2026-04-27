package com.zhuofeng.ai_consult_backend.service;

import com.zhuofeng.ai_consult_backend.dto.CategorizedQuestionsDTO;
import com.zhuofeng.ai_consult_backend.dto.QuestionClassificationDTO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@Service
public class QuestionClassificationTaskService {

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private AIQuestionClassificationService aiClassificationService;

    private static final Map<String, ClassificationTask> taskStore = new ConcurrentHashMap<>();
    private static volatile List<CategorizedQuestionsDTO> lastSuccessfulResult = null;
    private static volatile Map<String, Integer> lastSuccessfulStats = null;

    public static class ClassificationTask {
        private String taskId;
        private TaskStatus status;
        private int total;
        private int processed;
        private int failed;
        private List<CategorizedQuestionsDTO> result;
        private String errorMessage;
        private long startTime;
        private long endTime;
        private Map<String, Integer> classificationStats;

        public enum TaskStatus {
            PENDING, RUNNING, COMPLETED, FAILED, CANCELLED
        }

        public ClassificationTask(String taskId) {
            this.taskId = taskId;
            this.status = TaskStatus.PENDING;
            this.total = 0;
            this.processed = 0;
            this.failed = 0;
            this.result = new ArrayList<>();
            this.startTime = System.currentTimeMillis();
            this.classificationStats = new HashMap<>();
        }

        public String getTaskId() { return taskId; }
        public TaskStatus getStatus() { return status; }
        public void setStatus(TaskStatus status) { this.status = status; }
        public int getTotal() { return total; }
        public void setTotal(int total) { this.total = total; }
        public int getProcessed() { return processed; }
        public void incrementProcessed() { this.processed++; }
        public int getFailed() { return failed; }
        public void incrementFailed() { this.failed++; }
        public List<CategorizedQuestionsDTO> getResult() { return result; }
        public void setResult(List<CategorizedQuestionsDTO> result) { this.result = result; }
        public String getErrorMessage() { return errorMessage; }
        public void setErrorMessage(String errorMessage) { this.errorMessage = errorMessage; }
        public long getStartTime() { return startTime; }
        public long getEndTime() { return endTime; }
        public void setEndTime(long endTime) { this.endTime = endTime; }
        public Map<String, Integer> getClassificationStats() { return classificationStats; }
        public void setClassificationStats(Map<String, Integer> stats) { this.classificationStats = stats; }
        
        public int getProgress() {
            if (total == 0) return 0;
            return (int) ((processed * 100.0) / total);
        }
        
        public long getElapsedTime() {
            long end = endTime > 0 ? endTime : System.currentTimeMillis();
            return (end - startTime) / 1000;
        }
    }

    public String startClassificationTask(int limit) {
        String taskId = UUID.randomUUID().toString().substring(0, 8);
        ClassificationTask task = new ClassificationTask(taskId);
        taskStore.put(taskId, task);
        
        executeClassificationAsync(taskId, limit);
        
        return taskId;
    }

    @Async
    public void executeClassificationAsync(String taskId, int limit) {
        ClassificationTask task = taskStore.get(taskId);
        if (task == null) return;
        
        try {
            task.setStatus(ClassificationTask.TaskStatus.RUNNING);
            
            Query countQuery = entityManager.createNativeQuery(
                    "SELECT COUNT(*) FROM chat_messages WHERE role = 'user' AND content IS NOT NULL");
            int totalCount = ((Number) countQuery.getSingleResult()).intValue();
            int queryLimit = Math.min(limit, totalCount);
            task.setTotal(queryLimit);
            
            Query query = entityManager.createNativeQuery(
                    "SELECT content FROM chat_messages " +
                            "WHERE role = 'user' AND content IS NOT NULL " +
                            "ORDER BY created_at DESC " +
                            "LIMIT :limit");
            query.setParameter("limit", queryLimit);

            @SuppressWarnings("unchecked")
            List<String> questions = query.getResultList();

            Map<String, Long> categoryCount = new HashMap<>();
            Map<String, List<String>> categorySamples = new HashMap<>();
            int batchSize = 10;
            int processedCount = 0;

            for (int i = 0; i < questions.size(); i++) {
                if (task.getStatus() == ClassificationTask.TaskStatus.CANCELLED) {
                    break;
                }
                
                String question = questions.get(i);
                try {
                    QuestionClassificationDTO classification = aiClassificationService.classifyQuestion(question);
                    String category = classification.getFullCategory();
                    
                    categoryCount.merge(category, 1L, Long::sum);
                    categorySamples.computeIfAbsent(category, k -> new ArrayList<>());
                    if (categorySamples.get(category).size() < 3) {
                        categorySamples.get(category).add(question);
                    }
                } catch (Exception e) {
                    task.incrementFailed();
                }
                
                task.incrementProcessed();
                processedCount++;
            }

            long totalQuestions = questions.size();
            List<CategorizedQuestionsDTO> result = categoryCount.entrySet().stream()
                    .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                    .limit(limit)
                    .map(entry -> {
                        double percentage = totalQuestions > 0
                                ? (entry.getValue().doubleValue() / totalQuestions) * 100
                                : 0.0;
                        
                        return new CategorizedQuestionsDTO(
                                entry.getKey(),
                                entry.getValue(),
                                Math.round(percentage * 10.0) / 10.0,
                                categorySamples.getOrDefault(entry.getKey(), Collections.emptyList()));
                    })
                    .collect(Collectors.toList());

            task.setResult(result);
            task.setClassificationStats(aiClassificationService.getStatistics());
            task.setStatus(ClassificationTask.TaskStatus.COMPLETED);
            task.setEndTime(System.currentTimeMillis());
            
            lastSuccessfulResult = result;
            lastSuccessfulStats = aiClassificationService.getStatistics();
            
        } catch (Exception e) {
            task.setStatus(ClassificationTask.TaskStatus.FAILED);
            task.setErrorMessage(e.getMessage());
            task.setEndTime(System.currentTimeMillis());
        }
    }

    public ClassificationTask getTaskStatus(String taskId) {
        return taskStore.get(taskId);
    }

    public void cancelTask(String taskId) {
        ClassificationTask task = taskStore.get(taskId);
        if (task != null && task.getStatus() == ClassificationTask.TaskStatus.RUNNING) {
            task.setStatus(ClassificationTask.TaskStatus.CANCELLED);
        }
    }

    public void cleanupOldTasks() {
        long cutoff = System.currentTimeMillis() - (30 * 60 * 1000);
        taskStore.entrySet().removeIf(entry -> 
            entry.getValue().getEndTime() > 0 && entry.getValue().getEndTime() < cutoff
        );
    }

    public List<CategorizedQuestionsDTO> getLastSuccessfulResult() {
        return lastSuccessfulResult;
    }
    
    public Map<String, Integer> getLastSuccessfulStats() {
        return lastSuccessfulStats;
    }
    
    public boolean hasSuccessfulResult() {
        return lastSuccessfulResult != null && !lastSuccessfulResult.isEmpty();
    }
}
