package com.zhuofeng.ai_consult_backend;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.zhuofeng.ai_consult_backend.service.chunker.JsonToTextChunkerService;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;

public class ConvertJsonToTxtTest {

    public static void main(String[] args) {
        try {
            JsonToTextChunkerService jsonToTextChunkerService = new JsonToTextChunkerService();
            
            String sourceJsonPath = "d:\\work_projects\\training\\ai_customer_service_WD-C-011\\02_code\\Ai-Consult\\ai_consult_backend\\cleaned_documents\\0b425b96-7a35-4df2-9883-761b76a953d8_cleaned.json";
            
            System.out.println("========================================");
            System.out.println("开始转换 JSON 到 TXT 格式");
            System.out.println("源文件：" + sourceJsonPath);
            System.out.println("========================================");
            
            File jsonFile = new File(sourceJsonPath);
            if (!jsonFile.exists()) {
                System.err.println("源文件不存在：" + sourceJsonPath);
                return;
            }
            
            String jsonContent = Files.readString(jsonFile.toPath());
            System.out.println("JSON 文件大小：" + jsonContent.length() + " 字符");
            
            String txtFilePath = jsonToTextChunkerService.convertJsonToTxt(jsonFile);
            System.out.println("TXT 文件已生成：" + txtFilePath);
            
            String txtContent = Files.readString(Paths.get(txtFilePath));
            System.out.println("\n========================================");
            System.out.println("TXT 文件内容预览:");
            System.out.println("========================================");
            System.out.println(txtContent);
            
            String destPath = "d:\\work_projects\\training\\ai_customer_service_WD-C-011\\02_code\\Ai-Consult\\ai_consult_backend\\cleaned_documents\\0b425b96-7a35-4df2-9883-761b76a953d8_cleaned.txt";
            Path sourcePath = Paths.get(txtFilePath);
            Path destFilePath = Paths.get(destPath);
            Files.copy(sourcePath, destFilePath, StandardCopyOption.REPLACE_EXISTING);
            
            System.out.println("\n========================================");
            System.out.println("文件已复制到：" + destPath);
            System.out.println("========================================");
            
            System.out.println("\n========================================");
            System.out.println("开始文本分块测试");
            System.out.println("========================================");
            
            java.util.List<String> chunks = jsonToTextChunkerService.chunkTxtFile(txtFilePath, 1024, 50);
            System.out.println("分块数量：" + chunks.size());
            
            for (int i = 0; i < chunks.size(); i++) {
                System.out.println("\n--- Chunk " + (i + 1) + " ---");
                System.out.println("长度：" + chunks.get(i).length() + " 字符");
                System.out.println(chunks.get(i).substring(0, Math.min(200, chunks.get(i).length())));
                if (chunks.get(i).length() > 200) {
                    System.out.println("...");
                }
            }
            
            String chunkedFilePath = jsonToTextChunkerService.saveChunksToTempFile(chunks);
            System.out.println("\n分块文件已保存：" + chunkedFilePath);
            
        } catch (Exception e) {
            System.err.println("转换失败：" + e.getMessage());
            e.printStackTrace();
        }
    }
}
