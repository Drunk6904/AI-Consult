package com.zhuofeng.ai_consult_backend.service.workflow;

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

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Slf4j
@Service
public class OutlineGeneratorService {

    private static final String OUTLINE_PROMPT_NAME = "outline_generator";

    private final TextChunkerService textChunkerService;
    private final LLMClientFactory llmClientFactory;
    private final LLMConfigService llmConfigService;
    private final PromptLoaderService promptLoaderService;

    @Autowired
    public OutlineGeneratorService(TextChunkerService textChunkerService,
            LLMClientFactory llmClientFactory,
            LLMConfigService llmConfigService,
            PromptLoaderService promptLoaderService) {
        this.textChunkerService = textChunkerService;
        this.llmClientFactory = llmClientFactory;
        this.llmConfigService = llmConfigService;
        this.promptLoaderService = promptLoaderService;
    }

    public Mono<String> generateOutline(String content) {
        return generateOutline(content, null);
    }

    public Mono<String> generateOutline(String content, java.util.function.Consumer<ProgressInfo> progressCallback) {
        log.info("开始生成文档大纲，内容长度: {} 字符", content.length());

        int outlineChunkSize = llmConfigService.getChunkerOutlineSize();
        int outlineOverlapSize = llmConfigService.getChunkerOutlineOverlap();
        log.info("使用分块配置：outlineChunkSize={}, outlineOverlapSize={}", outlineChunkSize, outlineOverlapSize);

        List<String> chunks = textChunkerService.chunkText(content, outlineChunkSize, outlineOverlapSize);
        log.info("将文档分为 {} 个切片进行处理", chunks.size());

        int parallelCount = llmConfigService.getLlmParallelCount();
        log.info("LLM并行数量: {}", parallelCount);

        AtomicInteger processedCount = new AtomicInteger(0);
        int totalCount = chunks.size();

        // 使用 concatMap 保持顺序，同时控制并发度
        return Flux.fromIterable(chunks)
                .concatMap(chunk -> {
                    int current = processedCount.incrementAndGet();
                    Mono<String> result = generateOutlineForChunk(chunk);
                    if (progressCallback != null) {
                        result = result.doOnSuccess(s -> {
                            progressCallback.accept(new ProgressInfo("generating_outline", current, totalCount));
                        });
                    }
                    return result;
                }, parallelCount) // 并发度参数
                .collectList()
                .map(this::mergeAndDeduplicateOutlines)
                .doOnSuccess(outline -> log.info("文档大纲生成完成"));
    }

    private Mono<String> generateOutlineForChunk(String chunk) {
        log.debug("为切片生成大纲，切片长度：{} 字符", chunk.length());
        String systemPrompt = promptLoaderService.getPrompt(OUTLINE_PROMPT_NAME);
        if (systemPrompt == null) {
            log.error("无法加载提示词：{}", OUTLINE_PROMPT_NAME);
            return Mono.error(new RuntimeException("提示词加载失败"));
        }

        LLMClient llmClient = llmClientFactory.getCurrentLLMClient();
        return llmClient.chat(chunk, systemPrompt);
    }

    private String mergeAndDeduplicateOutlines(List<String> outlines) {
        log.info("开始合并和去重大纲，共 {} 个大纲片段", outlines.size());

        Set<String> uniqueEntries = new TreeSet<>();
        Pattern outlinePattern = Pattern.compile("^\\s*-\\s*\\[H\\d+\\].*$", Pattern.MULTILINE);

        for (String outline : outlines) {
            Matcher matcher = outlinePattern.matcher(outline);
            while (matcher.find()) {
                String entry = matcher.group().trim();
                uniqueEntries.add(entry);
            }
        }

        StringBuilder mergedOutline = new StringBuilder();
        for (String entry : uniqueEntries) {
            mergedOutline.append(entry).append("\n");
        }

        return mergedOutline.toString();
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