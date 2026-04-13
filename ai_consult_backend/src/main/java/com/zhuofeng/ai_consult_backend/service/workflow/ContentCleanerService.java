package com.zhuofeng.ai_consult_backend.service.workflow;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zhuofeng.ai_consult_backend.service.LLMConfigService;
import com.zhuofeng.ai_consult_backend.service.chunker.TextChunkerService;
import com.zhuofeng.ai_consult_backend.service.llm.LLMClient;
import com.zhuofeng.ai_consult_backend.service.llm.LLMClientFactory;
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

    private static final int CLEANING_CHUNK_SIZE = 3000;
    private static final int CLEANING_OVERLAP_SIZE = 500;

    private static final String OUTLINE_PLACEHOLDER = "{{OUTLINE_PLACEHOLDER}}";
    private static final String CONTENT_PLACEHOLDER = "{{CONTENT_PLACEHOLDER}}";

    private static final String CLEANING_SYSTEM_PROMPT_TEMPLATE = """
        你是一个专业数据清洗及标注工程师；
        请先阅读并理解本文档的全部大纲，
        <文本大纲>为：{{OUTLINE_PLACEHOLDER}}
        再按照以下规则处理文本，
        <文本内容>为： {{CONTENT_PLACEHOLDER}}

        一、数据清洗：
        1. 提取结构化正文
        2. 过滤噪声内容，移除页眉/页脚、广告、版权声明、乱码、空白行、无效数据行、重复段落、html标签(比如<br>、段落序号数字(1,2,3...)
        3. 自动合并碎片化段落（<80字符且无标点）
        4. 识别并标记专业术语
        5. 如果文本内容为没有任何含义的符号和html标签，这段内容直接清除不需要输出

        二、数据标注：
        1. 动态分段机制
          - 基础段长： 200~250字节，允许学术类扩展至450字节
          - 对话类强制分段规则：每3论对话必须拆分段落
          - 保留逻辑标记符：如"首先/其次/最后"等序列次需要在通一段落

        2.  标签tags构成

        标题： 标题1/标题2/标题3/标题4/标题5/等（从大纲和本段文字前1000字内搜索，获取分段标题）

        关键词： 关键词1/关键词2/关键词3/关键词4/关键词5/关键词6/关键词7/关键词8/关键词9/关键词10/专业术语等（从文段获取10个以上关键词与元数据，同时要加上识别到的专业术语）

        3. 特殊处理
        冲突解决机制
           - 当相邻段落标签重复率>60%，触发智能合并
           - 语义断裂检测：使用<gap>标记逻辑跳跃点

        4. 示例：
        输入段落：
        "除非谷歌和 OpenAI 改变态度,选择和开源社区合作,否则将被后者替代",据彭博 和 SemiAnalysis 报道,4 月初,谷歌工程师 Luke Sernau 发文称,在人工智能大语言模 型(Large Language Models,LLM,以下简称"大模型")赛道,谷歌和 ChatGPT 的推 出方 OpenAI 都没有护城河,开源社区正在赢得竞赛。
        这一论调让公众对"年初 Meta 开源大模型 LLaMA 后,大模型大量出现"现象的关注推 向了高潮,资本市场也在关注大公司闭源超大模型和开源大模型谁能赢得竞争,在"模 型""算力""数据"三大关键要素中,大模型未来竞争格局如何,模型小了是否就不再 需要大量算力,数据在其中又扮演了什么角色?……本报告试图剖析这波开源大模型风 潮的共同点,回顾开源标杆 Linux 的发展史,回答以上问题,展望大模型的未来。

        期望输出下面这样格式的内容：
        {
           "segment_01":{
               "text": "谷歌工程师Luke Sernau认为，谷歌和OpenAI在AI大模型领域缺乏护城河，开源社区（如Meta的LLaMA）正逐渐占据优势。这一观点引发了对闭源与开源模型竞争格局的讨论，涉及模型、算力、数据三大要素的未来影响。报告通过分析开源大模型风潮的共同点，并类比Linux的发展历史，探讨了开源模式是否将主导AI领域，以及小模型、算力需求和数据角色的演变趋势。",
               "tags": ["开源大模型","AI竞争","MetaLLaMA","闭源VS开源"]
           }
        }

        注意：
        1. text是原文部分，不允许修改和扩展，直接使用格式清洗之后的原文内容
        2. 标签tags里面要列出所有的标题，识别内容后，标题参考<文本大纲>，
           生成时，不需要带上层级序号
        3. 如果是有条文类的文档，比如规则、法律类等文档，tags里面需要标明是第几章，第几条
        4. tags除了上述外，还要再从文段获取10个左右关键词
        5. tags内容放在一行，关键词用英文双引号""包围，用英文逗号分割即可
        """;

    private final TextChunkerService textChunkerService;
    private final LLMClientFactory llmClientFactory;
    private final LLMConfigService llmConfigService;
    private final ObjectMapper objectMapper;

    @Autowired
    public ContentCleanerService(TextChunkerService textChunkerService, LLMClientFactory llmClientFactory, LLMConfigService llmConfigService, ObjectMapper objectMapper) {
        this.textChunkerService = textChunkerService;
        this.llmClientFactory = llmClientFactory;
        this.llmConfigService = llmConfigService;
        this.objectMapper = objectMapper;
    }

    public Mono<Map<String, Object>> cleanContent(String content, String outline) {
        return cleanContent(content, outline, null);
    }

    public Mono<Map<String, Object>> cleanContent(String content, String outline, java.util.function.Consumer<ProgressInfo> progressCallback) {
        log.info("开始清洗文档内容，内容长度: {} 字符", content.length());

        List<String> chunks = textChunkerService.chunkText(content, CLEANING_CHUNK_SIZE, CLEANING_OVERLAP_SIZE);
        log.info("将文档分为 {} 个切片进行清洗", chunks.size());

        int parallelCount = llmConfigService.getLlmParallelCount();
        log.info("LLM并行数量: {}", parallelCount);

        AtomicInteger processedCount = new AtomicInteger(0);
        int totalCount = chunks.size();

        return Flux.fromIterable(chunks)
                .flatMap(chunk -> {
                    int current = processedCount.incrementAndGet();
                    Mono<Map<String, Object>> result = cleanChunk(chunk, outline);
                    if (progressCallback != null) {
                        result = result.doOnSuccess(s -> {
                            progressCallback.accept(new ProgressInfo("cleaning_content", current, totalCount));
                        });
                    }
                    return result;
                }, parallelCount)
                .collectList()
                .map(this::mergeCleanedResults)
                .doOnSuccess(result -> log.info("文档内容清洗完成"));
    }

    private Mono<Map<String, Object>> cleanChunk(String chunk, String outline) {
        log.debug("清洗切片，切片长度: {} 字符", chunk.length());
        String safeOutline = outline != null ? outline : "";
        String safeChunk = chunk != null ? chunk : "";
        String systemPrompt = CLEANING_SYSTEM_PROMPT_TEMPLATE
                .replace(OUTLINE_PLACEHOLDER, safeOutline)
                .replace(CONTENT_PLACEHOLDER, safeChunk);
        LLMClient llmClient = llmClientFactory.getCurrentLLMClient();

        return llmClient.chat(chunk, systemPrompt)
                .map(this::parseCleaningResult);
    }

    private Map<String, Object> parseCleaningResult(String llmResponse) {
        try {
            String jsonStr = extractJsonFromResponse(llmResponse);
            if (jsonStr != null && !jsonStr.isEmpty()) {
                return objectMapper.readValue(jsonStr, new TypeReference<Map<String, Object>>() {});
            }
        } catch (Exception e) {
            log.error("解析清洗结果失败: {}", e.getMessage());
        }

        Map<String, Object> fallback = new HashMap<>();
        Map<String, Object> segment = new HashMap<>();
        segment.put("text", llmResponse);
        segment.put("tags", new String[]{});
        fallback.put("segment_00", segment);
        return fallback;
    }

    private String extractJsonFromResponse(String response) {
        Pattern jsonPattern = Pattern.compile("\\{[\\s\\S]*\\}");
        Matcher matcher = jsonPattern.matcher(response);
        if (matcher.find()) {
            return matcher.group();
        }
        return null;
    }

    private Map<String, Object> mergeCleanedResults(List<Map<String, Object>> results) {
        log.info("合并清洗结果，共 {} 个结果片段", results.size());

        Map<String, Object> merged = new HashMap<>();
        int segmentIndex = 1;

        for (Map<String, Object> result : results) {
            for (Map.Entry<String, Object> entry : result.entrySet()) {
                String newKey = String.format("segment_%02d", segmentIndex++);
                merged.put(newKey, entry.getValue());
            }
        }

        return merged;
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