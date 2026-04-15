package com.zhuofeng.ai_consult_backend.service.chunker;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import jakarta.annotation.PostConstruct;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
public class JsonToTextChunkerService {

    private static final ObjectMapper objectMapper = new ObjectMapper();

    // 分段标识符（从配置文件读取）
    private String parentDelimiter;
    private String childDelimiter;

    // 默认配置
    private int maxTokens;
    private int overlap;

    @Value("${dify.chunking.parent_delimiter:$@@@$}")
    public void setParentDelimiter(String parentDelimiter) {
        this.parentDelimiter = parentDelimiter;
    }

    @Value("${dify.chunking.child_delimiter:$@$}")
    public void setChildDelimiter(String childDelimiter) {
        this.childDelimiter = childDelimiter;
    }

    @Value("${dify.chunking.max_tokens:1024}")
    public void setMaxTokens(int maxTokens) {
        this.maxTokens = maxTokens;
    }

    @Value("${dify.chunking.overlap:50}")
    public void setOverlap(int overlap) {
        this.overlap = overlap;
    }

    @PostConstruct
    public void init() {
        log.info("JsonToTextChunkerService 初始化完成，父分隔符：{}, 子分隔符：{}, maxTokens: {}, overlap: {}",
                parentDelimiter, childDelimiter, maxTokens, overlap);
    }

    /**
     * 将 JSON 文件转换为带分隔符的 TXT 格式
     * 
     * @param jsonFile JSON 文件
     * @return TXT 文件路径
     */
    public String convertJsonToTxt(File jsonFile) throws IOException {
        String jsonContent = Files.readString(jsonFile.toPath());
        return convertJsonToTxt(jsonContent);
    }

    /**
     * 将 JSON 字符串转换为带分隔符的 TXT 格式
     * 
     * @param jsonContent JSON 内容
     * @return TXT 文件路径
     */
    public String convertJsonToTxt(String jsonContent) throws IOException {
        log.info("开始将 JSON 转换为 TXT 格式");

        try {
            JsonNode rootNode = objectMapper.readTree(jsonContent);
            StringBuilder txtContent = new StringBuilder();

            // 遍历 JSON 中的所有字段
            if (rootNode.isObject()) {
                rootNode.fields().forEachRemaining(entry -> {
                    String key = entry.getKey();
                    JsonNode value = entry.getValue();

                    // 添加段落标题
                    txtContent.append("【").append(key).append("】\n\n");

                    // 递归处理内容
                    processNode(value, txtContent, 0);

                    // 添加父块分隔符
                    txtContent.append(parentDelimiter).append("\n\n");
                });
            }

            // 保存到临时文件
            Path tempFile = Files.createTempFile("dify_upload_", ".txt");
            Files.writeString(tempFile, txtContent.toString());
            log.info("TXT 文件已生成：{}", tempFile);

            return tempFile.toString();

        } catch (Exception e) {
            log.error("JSON 转 TXT 失败", e);
            throw new IOException("Failed to convert JSON to TXT", e);
        }
    }

    /**
     * 递归处理 JSON 节点
     */
    private void processNode(JsonNode node, StringBuilder content, int depth) {
        if (node == null) {
            return;
        }

        if (node.isTextual()) {
            // 文本节点
            String text = node.asText();
            content.append(formatTextWithDelimiters(text, depth));
            content.append("\n\n");
        } else if (node.isObject()) {
            // 对象节点
            node.fields().forEachRemaining(entry -> {
                String key = entry.getKey();
                JsonNode value = entry.getValue();

                // 添加子块分隔符和键名
                if (depth > 0) {
                    content.append(childDelimiter).append(" ");
                }
                content.append(key).append(": ");

                processNode(value, content, depth + 1);
            });
        } else if (node.isArray()) {
            // 数组节点
            node.forEach(item -> {
                content.append("- ");
                processNode(item, content, depth + 1);
            });
        } else if (node.isNumber()) {
            content.append(node.asText()).append("\n\n");
        } else if (node.isBoolean()) {
            content.append(node.asBoolean() ? "是" : "否").append("\n\n");
        }
    }

    /**
     * 格式化文本，添加适当的分隔符
     */
    private String formatTextWithDelimiters(String text, int depth) {
        if (text == null || text.isEmpty()) {
            return "";
        }

        // 清理文本
        text = text.trim();

        // 移除已有的分隔符
        // 需要转义正则表达式中的特殊字符
        String escapedParent = java.util.regex.Pattern.quote(parentDelimiter);
        String escapedChild = java.util.regex.Pattern.quote(childDelimiter);
        text = text.replaceAll(escapedParent, "");
        text = text.replaceAll(escapedChild, "");

        // 根据深度添加子块分隔符
        if (depth > 0 && !text.startsWith(childDelimiter)) {
            // 在段落内部使用子块分隔符
            text = addChildDelimiters(text);
        }

        return text;
    }

    /**
     * 在文本内部添加子块分隔符
     */
    private String addChildDelimiters(String text) {
        // 按句子分割
        String[] sentences = text.split("(?<=[。！？.!?])\\s*");
        StringBuilder result = new StringBuilder();

        for (int i = 0; i < sentences.length; i++) {
            String sentence = sentences[i].trim();
            if (!sentence.isEmpty()) {
                if (i > 0) {
                    result.append(" ").append(childDelimiter).append(" ");
                }
                result.append(sentence);
            }
        }

        return result.toString();
    }

    /**
     * 将 TXT 文件按分隔符分块
     * 
     * @param txtFilePath TXT 文件路径
     * @param maxTokens   最大 token 数
     * @param overlap     重叠 token 数
     * @return 文本块列表
     */
    public List<String> chunkTxtFile(String txtFilePath, int maxTokens, int overlap) throws IOException {
        log.info("开始分块 TXT 文件：{}, maxTokens={}, overlap={}", txtFilePath, maxTokens, overlap);

        String content = Files.readString(Paths.get(txtFilePath));
        return chunkText(content, maxTokens, overlap);
    }

    /**
     * 按分隔符分块文本
     * 
     * @param text      文本内容
     * @param maxTokens 最大 token 数
     * @param overlap   重叠 token 数
     * @return 文本块列表
     */
    public List<String> chunkText(String text, int maxTokens, int overlap) {
        List<String> chunks = new ArrayList<>();

        if (text == null || text.isEmpty()) {
            return chunks;
        }

        // 首先按父块分隔符分割
        // 需要转义分隔符中的特殊字符
        String escapedParentDelimiter = java.util.regex.Pattern.quote(parentDelimiter);
        String[] parentBlocks = text.split(escapedParentDelimiter);

        for (String parentBlock : parentBlocks) {
            parentBlock = parentBlock.trim();
            if (parentBlock.isEmpty()) {
                continue;
            }

            // 如果父块超过最大长度，需要进一步分割
            if (estimateTokens(parentBlock) > maxTokens) {
                // 按子块分隔符进一步分割
                List<String> subChunks = splitByChildDelimiters(parentBlock, maxTokens, overlap);
                chunks.addAll(subChunks);
            } else {
                chunks.add(parentBlock);
            }
        }

        log.info("文本分块完成，共{}个块", chunks.size());
        return chunks;
    }

    /**
     * 按子块分隔符分割长文本
     */
    private List<String> splitByChildDelimiters(String text, int maxTokens, int overlap) {
        List<String> chunks = new ArrayList<>();

        // 按子块分隔符分割
        // 需要转义分隔符中的特殊字符
        String escapedChildDelimiter = java.util.regex.Pattern.quote(childDelimiter);
        String[] childBlocks = text.split(escapedChildDelimiter);
        StringBuilder currentChunk = new StringBuilder();

        for (String childBlock : childBlocks) {
            childBlock = childBlock.trim();
            if (childBlock.isEmpty()) {
                continue;
            }

            // 添加分隔符（除了第一个）
            if (currentChunk.length() > 0) {
                childBlock = childDelimiter + " " + childBlock;
            }

            if (currentChunk.length() + childBlock.length() <= maxTokens * 4) { // 简单估算：1 token ≈ 4 字符
                currentChunk.append(childBlock).append("\n");
            } else {
                // 当前块已满，保存并开始新块
                if (currentChunk.length() > 0) {
                    chunks.add(currentChunk.toString().trim());

                    // 添加重叠部分
                    if (overlap > 0 && currentChunk.length() > overlap * 4) {
                        String overlapText = extractOverlap(currentChunk.toString(), overlap);
                        currentChunk = new StringBuilder(overlapText);
                    } else {
                        currentChunk = new StringBuilder();
                    }
                }
                currentChunk.append(childBlock).append("\n");
            }
        }

        // 添加最后一个块
        if (currentChunk.length() > 0) {
            chunks.add(currentChunk.toString().trim());
        }

        return chunks;
    }

    /**
     * 提取重叠部分
     */
    private String extractOverlap(String text, int overlapTokens) {
        // 简单实现：取最后 overlapTokens 个字符
        int overlapChars = overlapTokens * 4;
        if (text.length() > overlapChars) {
            return text.substring(text.length() - overlapChars);
        }
        return text;
    }

    /**
     * 估算 token 数量（简单实现：按字符数估算）
     */
    private int estimateTokens(String text) {
        // 中文：1 token ≈ 1.5 字符
        // 英文：1 token ≈ 4 字符
        // 这里简单按 4 字符估算
        return text.length() / 4;
    }

    /**
     * 保存文本块到临时文件
     * 
     * @param chunks 文本块列表
     * @return 临时文件路径
     */
    public String saveChunksToTempFile(List<String> chunks) throws IOException {
        Path tempFile = Files.createTempFile("dify_chunks_", ".txt");

        StringBuilder content = new StringBuilder();
        for (int i = 0; i < chunks.size(); i++) {
            content.append("=== Chunk ").append(i + 1).append(" ===\n");
            content.append(chunks.get(i));
            content.append("\n").append(parentDelimiter).append("\n\n");
        }

        Files.writeString(tempFile, content.toString());
        log.info("文本块已保存到临时文件：{}", tempFile);

        return tempFile.toString();
    }
}
