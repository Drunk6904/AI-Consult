package com.zhuofeng.ai_consult_backend.service.workflow;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zhuofeng.ai_consult_backend.service.LLMConfigService;
import com.zhuofeng.ai_consult_backend.service.chunker.TextChunkerService;
import com.zhuofeng.ai_consult_backend.service.llm.LLMClient;
import com.zhuofeng.ai_consult_backend.service.llm.LLMClientFactory;
import com.zhuofeng.ai_consult_backend.service.prompt.PromptLoaderService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Slf4j
@Service
public class ContentCleanerService {

    private static final String CLEANING_PROMPT_NAME = "content_cleaner";
    private static final String OUTLINE_PLACEHOLDER = "{{OUTLINE_PLACEHOLDER}}";
    private static final String CONTENT_PLACEHOLDER = "{{CONTENT_PLACEHOLDER}}";

    private final TextChunkerService textChunkerService;
    private final LLMClientFactory llmClientFactory;
    private final LLMConfigService llmConfigService;
    private final ObjectMapper objectMapper;
    private final PromptLoaderService promptLoaderService;

    @Autowired
    public ContentCleanerService(TextChunkerService textChunkerService, 
                                 LLMClientFactory llmClientFactory, 
                                 LLMConfigService llmConfigService, 
                                 ObjectMapper objectMapper,
                                 PromptLoaderService promptLoaderService) {
        this.textChunkerService = textChunkerService;
        this.llmClientFactory = llmClientFactory;
        this.llmConfigService = llmConfigService;
        this.objectMapper = objectMapper;
        this.promptLoaderService = promptLoaderService;
    }

    public Mono<Map<String, Object>> cleanContent(String content, String outline) {
        return cleanContent(content, outline, null);
    }

    public Mono<Map<String, Object>> cleanContent(String content, String outline, java.util.function.Consumer<ProgressInfo> progressCallback) {
        log.info("开始清洗文档内容，内容长度：{} 字符", content.length());

        int contentChunkSize = llmConfigService.getChunkerContentSize();
        int contentOverlapSize = llmConfigService.getChunkerContentOverlap();
        log.info("使用分块配置：contentChunkSize={}, contentOverlapSize={}", contentChunkSize, contentOverlapSize);

        List<String> chunks = textChunkerService.chunkText(content, contentChunkSize, contentOverlapSize);
        log.info("将文档分为 {} 个切片进行清洗", chunks.size());

        int parallelCount = llmConfigService.getLlmParallelCount();
        log.info("LLM 并行数量：{}", parallelCount);

        AtomicInteger processedCount = new AtomicInteger(0);
        int totalCount = chunks.size();

        // 使用 concatMapInt 保持顺序，同时控制并发度
        return Flux.fromIterable(chunks)
                .concatMap(chunk -> {
                    int current = processedCount.incrementAndGet();
                    Mono<Map<String, Object>> result = cleanChunk(chunk, outline);
                    if (progressCallback != null) {
                        result = result.doOnSuccess(s -> {
                            progressCallback.accept(new ProgressInfo("cleaning_content", current, totalCount));
                        });
                    }
                    return result;
                }, parallelCount)  // 并发度参数
                .collectList()
                .map(this::mergeCleanedResults)
                .doOnSuccess(result -> log.info("文档内容清洗完成"));
    }

    private Mono<Map<String, Object>> cleanChunk(String chunk, String outline) {
        log.debug("清洗切片，切片长度：{} 字符", chunk.length());
        String safeOutline = outline != null ? outline : "";
        String safeChunk = chunk != null ? chunk : "";
        
        // 从配置文件加载提示词并替换占位符
        String systemPrompt = promptLoaderService.getPrompt(CLEANING_PROMPT_NAME);
        if (systemPrompt == null) {
            log.error("无法加载提示词：{}", CLEANING_PROMPT_NAME);
            return Mono.error(new RuntimeException("提示词加载失败"));
        }
        
        systemPrompt = systemPrompt
                .replace(OUTLINE_PLACEHOLDER, safeOutline)
                .replace(CONTENT_PLACEHOLDER, safeChunk);
        
        LLMClient llmClient = llmClientFactory.getCurrentLLMClient();

        return llmClient.chat(chunk, systemPrompt)
                .map(this::parseCleaningResult);
    }

    private Map<String, Object> parseCleaningResult(String cleanedContent) {
        try {
            // 先提取 JSON 内容（处理 markdown 代码块）
            String jsonContent = extractJsonFromMarkdown(cleanedContent);
            
            Map<String, Object> result = objectMapper.readValue(
                    jsonContent, 
                    new TypeReference<Map<String, Object>>() {}
            );
            return result;
        } catch (Exception e) {
            log.error("解析清洗结果失败，原始内容：{}", cleanedContent.substring(0, Math.min(200, cleanedContent.length())), e);
            Map<String, Object> fallbackResult = new HashMap<>();
            fallbackResult.put("raw_content", cleanedContent);
            return fallbackResult;
        }
    }

    /**
     * 从 markdown 代码块中提取 JSON 内容
     * 处理 ```json { ... } ``` 格式
     */
    private String extractJsonFromMarkdown(String content) {
        if (content == null || content.isEmpty()) {
            return content;
        }
        
        // 尝试匹配 ```json 代码块
        int jsonStart = content.indexOf("```json");
        if (jsonStart == -1) {
            // 如果没有 ```json，尝试匹配普通的 ```
            jsonStart = content.indexOf("```");
        }
        
        if (jsonStart != -1) {
            // 找到代码块开始位置，跳过标记
            int actualStart = content.indexOf("{", jsonStart);
            if (actualStart != -1) {
                // 找到对应的结束标记
                int jsonEnd = content.lastIndexOf("```");
                if (jsonEnd > actualStart) {
                    return content.substring(actualStart, jsonEnd).trim();
                } else {
                    // 如果没有结束标记，返回从 { 开始的所有内容
                    return content.substring(actualStart).trim();
                }
            }
        }
        
        // 如果没有找到代码块标记，直接返回原内容（假设本身就是 JSON）
        return content.trim();
    }

    private Map<String, Object> mergeCleanedResults(List<Map<String, Object>> results) {
        Map<String, Object> mergedResult = new HashMap<>();
        int segmentIndex = 1;

        for (Map<String, Object> result : results) {
            for (Map.Entry<String, Object> entry : result.entrySet()) {
                String newKey = "segment_" + String.format("%02d", segmentIndex++);
                mergedResult.put(newKey, entry.getValue());
            }
        }

        return mergedResult;
    }

    public static class ProgressInfo {
        private final String stage;
        private final int current;
        private final int total;

        public ProgressInfo(String stage, int current, int total) {
            this.stage = stage;
            this.current = current;
            this.total = total;
        }

        public String getStage() {
            return stage;
        }

        public int getCurrent() {
            return current;
        }

        public int getTotal() {
            return total;
        }

        public int getPercentage() {
            return total > 0 ? (current * 100 / total) : 0;
        }
    }
}
