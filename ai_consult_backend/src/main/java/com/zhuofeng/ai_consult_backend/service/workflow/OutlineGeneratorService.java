package com.zhuofeng.ai_consult_backend.service.workflow;

import com.zhuofeng.ai_consult_backend.service.LLMConfigService;
import com.zhuofeng.ai_consult_backend.service.chunker.TextChunkerService;
import com.zhuofeng.ai_consult_backend.service.llm.LLMClient;
import com.zhuofeng.ai_consult_backend.service.llm.LLMClientFactory;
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

    private static final int OUTLINE_CHUNK_SIZE = 15000;
    private static final int OUTLINE_OVERLAP_SIZE = 500;

    private static final String OUTLINE_SYSTEM_PROMPT = """
        你是一名专业的文档分析师，擅长从技术文档/论文中提取结构化大纲。

        你的任务是：
        - 识别标题层级(H1-H6)
        - 统计章节分布与内容概要
        - 输出带缩进层级的摘要树

        任务执行步骤：
        1. 通读文档，标记所有标题（格式如#、##等）；
        2. 按缩进层级构建大纲树（H为一级，H2为二级，以此类推）
        3. 为每个章节生成1-2句内容摘要；
        4. 输出Markdown格式的层级列表，包含标题和摘要。
        例如
        输出格式：
        markdown
        - [标题层级] 标题文本
           摘要： 本节核心内容（100字以内）

        示例输入：
        # 引言
        ## 研究背景
        ### 行业现状
        ## 研究方法

        示例输出：
        - [H1]引言
           摘要：阐述研究背景与方法论
           - [H2] 研究背景
             摘要：分析行业现状与问题
             - [H3]行业现状
              摘要：描述当前市场数据
           - [H2] 研究方法
             摘要：说明实验设计与技术路线

        注：基于原文来设计，不允许补充内容，不允许扩写内容
        """;

    private final TextChunkerService textChunkerService;
    private final LLMClientFactory llmClientFactory;
    private final LLMConfigService llmConfigService;

    @Autowired
    public OutlineGeneratorService(TextChunkerService textChunkerService, LLMClientFactory llmClientFactory, LLMConfigService llmConfigService) {
        this.textChunkerService = textChunkerService;
        this.llmClientFactory = llmClientFactory;
        this.llmConfigService = llmConfigService;
    }

    public Mono<String> generateOutline(String content) {
        return generateOutline(content, null);
    }

    public Mono<String> generateOutline(String content, java.util.function.Consumer<ProgressInfo> progressCallback) {
        log.info("开始生成文档大纲，内容长度: {} 字符", content.length());

        List<String> chunks = textChunkerService.chunkText(content, OUTLINE_CHUNK_SIZE, OUTLINE_OVERLAP_SIZE);
        log.info("将文档分为 {} 个切片进行处理", chunks.size());

        int parallelCount = llmConfigService.getLlmParallelCount();
        log.info("LLM并行数量: {}", parallelCount);

        AtomicInteger processedCount = new AtomicInteger(0);
        int totalCount = chunks.size();

        return Flux.fromIterable(chunks)
                .flatMap(chunk -> {
                    int current = processedCount.incrementAndGet();
                    Mono<String> result = generateOutlineForChunk(chunk);
                    if (progressCallback != null) {
                        result = result.doOnSuccess(s -> {
                            progressCallback.accept(new ProgressInfo("generating_outline", current, totalCount));
                        });
                    }
                    return result;
                }, parallelCount)
                .collectList()
                .map(this::mergeAndDeduplicateOutlines)
                .doOnSuccess(outline -> log.info("文档大纲生成完成"));
    }

    private Mono<String> generateOutlineForChunk(String chunk) {
        log.debug("为切片生成大纲，切片长度: {} 字符", chunk.length());
        LLMClient llmClient = llmClientFactory.getCurrentLLMClient();
        return llmClient.chat(chunk, OUTLINE_SYSTEM_PROMPT);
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