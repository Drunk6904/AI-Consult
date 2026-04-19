package com.zhuofeng.ai_consult_backend.service;

import com.zhuofeng.ai_consult_backend.model.DocumentProcessTask;
import com.zhuofeng.ai_consult_backend.repository.DocumentProcessTaskRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Slf4j
@Service
public class TaskStatusService {

    private final DocumentProcessTaskRepository taskRepository;

    @Autowired
    public TaskStatusService(DocumentProcessTaskRepository taskRepository) {
        this.taskRepository = taskRepository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void updateTaskStatus(String taskId, String status, int progress, String message) {
        taskRepository.findByTaskId(taskId).ifPresent(task -> {
            task.setStatus(status);
            task.setProgress(progress);
            task.setProgressMessage(message);
            task.setUpdatedAt(LocalDateTime.now());
            taskRepository.save(task);
            if (message != null) {
                log.info("任务状态更新: 任务ID={}, 状态={}, 进度={}%, {}", taskId, status, progress, message);
            } else {
                log.info("任务状态更新: 任务ID={}, 状态={}, 进度={}%", taskId, status, progress);
            }
        });
    }
}
