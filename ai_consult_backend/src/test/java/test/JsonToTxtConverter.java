package test;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.regex.Pattern;

public class JsonToTxtConverter {
    
    private static final ObjectMapper objectMapper = new ObjectMapper();
    private static final String PARENT_DELIMITER = "$@@@$";
    private static final String CHILD_DELIMITER = "$@$";
    private static final int MAX_TOKENS = 1024;
    private static final int OVERLAP = 50;
    
    public static void main(String[] args) {
        try {
            String sourceJsonPath = "d:\\work_projects\\training\\ai_customer_service_WD-C-011\\02_code\\Ai-Consult\\ai_consult_backend\\cleaned_documents\\0b425b96-7a35-4df2-9883-761b76a953d8_cleaned.json";
            
            System.out.println("========================================");
            System.out.println("开始转换 JSON 到 TXT 格式");
            System.out.println("========================================");
            
            File jsonFile = new File(sourceJsonPath);
            if (!jsonFile.exists()) {
                System.err.println("源文件不存在：" + sourceJsonPath);
                return;
            }
            
            String jsonContent = Files.readString(jsonFile.toPath());
            System.out.println("JSON 文件大小：" + jsonContent.length() + " 字符");
            
            String txtFilePath = convertJsonToTxt(jsonContent);
            System.out.println("TXT 文件已生成：" + txtFilePath);
            
            String txtContent = Files.readString(Paths.get(txtFilePath));
            System.out.println("\n========================================");
            System.out.println("TXT 文件完整内容:");
            System.out.println("========================================");
            System.out.println(txtContent);
            
            String destPath = "d:\\work_projects\\training\\ai_customer_service_WD-C-011\\02_code\\Ai-Consult\\ai_consult_backend\\cleaned_documents\\0b425b96-7a35-4df2-9883-761b76a953d8_cleaned.txt";
            Path sourcePath = Paths.get(txtFilePath);
            Path destFilePath = Paths.get(destPath);
            Files.copy(sourcePath, destFilePath, StandardCopyOption.REPLACE_EXISTING);
            
            System.out.println("\n========================================");
            System.out.println("TXT 文件已保存到：" + destPath);
            System.out.println("========================================");
            
            List<String> chunks = chunkTxtFile(txtFilePath, MAX_TOKENS, OVERLAP);
            System.out.println("\n分块数量：" + chunks.size());
            
            for (int i = 0; i < chunks.size(); i++) {
                System.out.println("\n--- Chunk " + (i + 1) + " ---");
                System.out.println("长度：" + chunks.get(i).length() + " 字符");
                String preview = chunks.get(i).substring(0, Math.min(300, chunks.get(i).length()));
                System.out.println(preview);
                if (chunks.get(i).length() > 300) {
                    System.out.println("... (内容已截断)");
                }
            }
            
            String chunkedFilePath = saveChunksToTempFile(chunks);
            System.out.println("\n分块文件已保存：" + chunkedFilePath);
            
            System.out.println("\n========================================");
            System.out.println("转换完成！");
            System.out.println("========================================");
            
        } catch (Exception e) {
            System.err.println("转换失败：" + e.getMessage());
            e.printStackTrace();
        }
    }
    
    public static String convertJsonToTxt(String jsonContent) throws IOException {
        JsonNode rootNode = objectMapper.readTree(jsonContent);
        StringBuilder txtContent = new StringBuilder();
        
        if (rootNode.isObject()) {
            rootNode.fields().forEachRemaining(entry -> {
                String key = entry.getKey();
                JsonNode value = entry.getValue();
                
                txtContent.append("【").append(key).append("】\n\n");
                processNode(value, txtContent, 0);
                txtContent.append(PARENT_DELIMITER).append("\n\n");
            });
        }
        
        Path tempFile = Files.createTempFile("dify_upload_", ".txt");
        Files.writeString(tempFile, txtContent.toString());
        
        return tempFile.toString();
    }
    
    private static void processNode(JsonNode node, StringBuilder content, int depth) {
        if (node == null) return;
        
        if (node.isTextual()) {
            String text = node.asText();
            content.append(formatTextWithDelimiters(text, depth));
            content.append("\n\n");
        } else if (node.isObject()) {
            node.fields().forEachRemaining(entry -> {
                String key = entry.getKey();
                JsonNode value = entry.getValue();
                if (depth > 0) {
                    content.append(CHILD_DELIMITER).append(" ");
                }
                content.append(key).append(": ");
                processNode(value, content, depth + 1);
            });
        } else if (node.isArray()) {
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
    
    private static String formatTextWithDelimiters(String text, int depth) {
        if (text == null || text.isEmpty()) return "";
        
        text = text.trim();
        String escapedParent = Pattern.quote(PARENT_DELIMITER);
        String escapedChild = Pattern.quote(CHILD_DELIMITER);
        text = text.replaceAll(escapedParent, "");
        text = text.replaceAll(escapedChild, "");
        
        if (depth > 0 && !text.startsWith(CHILD_DELIMITER)) {
            text = addChildDelimiters(text);
        }
        
        return text;
    }
    
    private static String addChildDelimiters(String text) {
        String[] sentences = text.split("(?<=[。！？.!?])\\s*");
        StringBuilder result = new StringBuilder();
        
        for (int i = 0; i < sentences.length; i++) {
            String sentence = sentences[i].trim();
            if (!sentence.isEmpty()) {
                if (i > 0) {
                    result.append(" ").append(CHILD_DELIMITER).append(" ");
                }
                result.append(sentence);
            }
        }
        
        return result.toString();
    }
    
    public static List<String> chunkTxtFile(String txtFilePath, int maxTokens, int overlap) throws IOException {
        String content = Files.readString(Paths.get(txtFilePath));
        return chunkText(content, maxTokens, overlap);
    }
    
    public static List<String> chunkText(String text, int maxTokens, int overlap) {
        List<String> chunks = new ArrayList<>();
        if (text == null || text.isEmpty()) return chunks;
        
        String escapedParentDelimiter = Pattern.quote(PARENT_DELIMITER);
        String[] parentBlocks = text.split(escapedParentDelimiter);
        
        for (String parentBlock : parentBlocks) {
            parentBlock = parentBlock.trim();
            if (parentBlock.isEmpty()) continue;
            
            if (estimateTokens(parentBlock) > maxTokens) {
                List<String> subChunks = splitByChildDelimiters(parentBlock, maxTokens, overlap);
                chunks.addAll(subChunks);
            } else {
                chunks.add(parentBlock);
            }
        }
        
        return chunks;
    }
    
    private static List<String> splitByChildDelimiters(String text, int maxTokens, int overlap) {
        List<String> chunks = new ArrayList<>();
        String escapedChildDelimiter = Pattern.quote(CHILD_DELIMITER);
        String[] childBlocks = text.split(escapedChildDelimiter);
        StringBuilder currentChunk = new StringBuilder();
        
        for (String childBlock : childBlocks) {
            childBlock = childBlock.trim();
            if (childBlock.isEmpty()) continue;
            
            if (currentChunk.length() > 0) {
                childBlock = CHILD_DELIMITER + " " + childBlock;
            }
            
            if (currentChunk.length() + childBlock.length() <= maxTokens * 4) {
                currentChunk.append(childBlock).append("\n");
            } else {
                if (currentChunk.length() > 0) {
                    chunks.add(currentChunk.toString().trim());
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
        
        if (currentChunk.length() > 0) {
            chunks.add(currentChunk.toString().trim());
        }
        
        return chunks;
    }
    
    private static String extractOverlap(String text, int overlapTokens) {
        int overlapChars = overlapTokens * 4;
        if (text.length() > overlapChars) {
            return text.substring(text.length() - overlapChars);
        }
        return text;
    }
    
    private static int estimateTokens(String text) {
        return text.length() / 4;
    }
    
    public static String saveChunksToTempFile(List<String> chunks) throws IOException {
        Path tempFile = Files.createTempFile("dify_chunks_", ".txt");
        
        StringBuilder content = new StringBuilder();
        for (int i = 0; i < chunks.size(); i++) {
            content.append("=== Chunk ").append(i + 1).append(" ===\n");
            content.append(chunks.get(i));
            content.append("\n").append(PARENT_DELIMITER).append("\n\n");
        }
        
        Files.writeString(tempFile, content.toString());
        return tempFile.toString();
    }
}
