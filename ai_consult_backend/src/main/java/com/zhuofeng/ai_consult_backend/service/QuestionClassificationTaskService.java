package com.zhuofeng.ai_consult_backend.service;

import com.zhuofeng.ai_consult_backend.dto.CategorizedQuestionsDTO;
import com.zhuofeng.ai_consult_backend.dto.QuestionClassificationDTO;
import com.zhuofeng.ai_consult_backend.model.MessageClassification;
import com.zhuofeng.ai_consult_backend.repository.MessageClassificationRepository;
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

    @Autowired
    private MessageClassificationRepository messageClassificationRepository;

    private static final Map<String, ClassificationTask> taskStore = new ConcurrentHashMap<>();

    public static class ClassificationTask {
        private String taskId;
        private TaskStatus status;
        private int total;
        private int processed;
        private int failed;
        private int skipped;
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
            this.skipped = 0;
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
        public int getSkipped() { return skipped; }
        public void incrementSkipped() { this.skipped++; }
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
            
            long alreadyClassified = messageClassificationRepository.countAll();
            
            Query query = entityManager.createNativeQuery(
                    "SELECT id, content FROM chat_messages " +
                            "WHERE role = 'user' AND content IS NOT NULL " +
                            "ORDER BY created_at DESC " +
                            "LIMIT :limit");
            query.setParameter("limit", limit);

            @SuppressWarnings("unchecked")
            List<Object[]> messages = query.getResultList();
            
            List<Object[]> unclassifiedMessages = messages.stream()
                    .filter(row -> {
                        Long msgId = ((Number) row[0]).longValue();
                        return !messageClassificationRepository.existsByMessageId(msgId);
                    })
                    .collect(Collectors.toList());

            task.setTotal(unclassifiedMessages.size());

            if (unclassifiedMessages.isEmpty()) {
                task.setResult(loadCategorizedFromDatabase());
                task.setStatus(ClassificationTask.TaskStatus.COMPLETED);
                task.setEndTime(System.currentTimeMillis());
                return;
            }

            Map<String, Long> categoryCount = new HashMap<>();
            Map<String, List<String>> categorySamples = new HashMap<>();

            for (Object[] row : unclassifiedMessages) {
                if (task.getStatus() == ClassificationTask.TaskStatus.CANCELLED) {
                    break;
                }
                
                Long messageId = ((Number) row[0]).longValue();
                String question = (String) row[1];
                
                try {
                    QuestionClassificationDTO classification = aiClassificationService.classifyQuestion(question);
                    String category = classification.getFullCategory();
                    
                    MessageClassification mc = new MessageClassification();
                    mc.setMessageId(messageId);
                    mc.setFullCategory(category);
                    mc.setCategoryLevel1(classification.getPrimaryCategory());
                    mc.setCategoryLevel2(classification.getSecondaryCategory());
                    mc.setConfidence(classification.getConfidence());
                    mc.setClassificationMethod("AI");
                    messageClassificationRepository.save(mc);
                    
                    categoryCount.merge(category, 1L, Long::sum);
                    categorySamples.computeIfAbsent(category, k -> new ArrayList<>());
                    if (categorySamples.get(category).size() < 3) {
                        categorySamples.get(category).add(question);
                    }
                    
                } catch (Exception e) {
                    task.incrementFailed();
                }
                
                task.incrementProcessed();
            }

            task.setResult(loadCategorizedFromDatabase());
            task.setClassificationStats(aiClassificationService.getStatistics());
            task.setStatus(ClassificationTask.TaskStatus.COMPLETED);
            task.setEndTime(System.currentTimeMillis());
            
        } catch (Exception e) {
            task.setStatus(ClassificationTask.TaskStatus.FAILED);
            task.setErrorMessage(e.getMessage());
            task.setEndTime(System.currentTimeMillis());
        }
    }

    private List<CategorizedQuestionsDTO> loadCategorizedFromDatabase() {
        long totalClassified = messageClassificationRepository.countAll();
        if (totalClassified == 0) {
            return Collections.emptyList();
        }
        
        Query query = entityManager.createNativeQuery(
                "SELECT c.full_category, COUNT(c.id) as cnt, " +
                "ARRAY_AGG(m.content ORDER BY RANDOM()) as samples " +
                "FROM message_classifications c " +
                "JOIN chat_messages m ON c.message_id = m.id " +
                "GROUP BY c.full_category " +
                "ORDER BY cnt DESC " +
                "LIMIT 20");
        
        @SuppressWarnings("unchecked")
        List<Object[]> results = query.getResultList();
        
        List<CategorizedQuestionsDTO> categorizedList = new ArrayList<>();
        for (Object[] row : results) {
            String category = (String) row[0];
            Long count = ((Number) row[1]).longValue();
            
            Object samplesObj = row[2];
            List<String> samples = new ArrayList<>();
            if (samplesObj instanceof Object[]) {
                for (Object s : (Object[]) samplesObj) {
                    if (s != null && samples.size() < 3) {
                        samples.add(s.toString());
                    }
                }
            } else if (samplesObj instanceof List) {
                for (Object s : (List<?>) samplesObj) {
                    if (s != null && samples.size() < 3) {
                        samples.add(s.toString());
                    }
                }
            }
            
            double percentage = totalClassified > 0 
                    ? (count.doubleValue() / totalClassified) * 100 
                    : 0.0;
            
            categorizedList.add(new CategorizedQuestionsDTO(
                    category,
                    count,
                    Math.round(percentage * 10.0) / 10.0,
                    samples
            ));
        }
        
        return categorizedList;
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

    public List<CategorizedQuestionsDTO> getCategorizedQuestionsFromDatabase(int limit) {
        List<CategorizedQuestionsDTO> result = loadCategorizedFromDatabase();
        return result.stream().limit(limit).collect(Collectors.toList());
    }
    
    public boolean hasClassifiedData() {
        return messageClassificationRepository.countAll() > 0;
    }
}
