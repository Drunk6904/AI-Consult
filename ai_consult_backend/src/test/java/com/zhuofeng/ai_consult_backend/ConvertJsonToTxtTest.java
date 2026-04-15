package com.zhuofeng.ai_consult_backend;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.zhuofeng.ai_consult_backend.service.chunker.JsonToTextChunkerService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;

@SpringBootApplication
public class ConvertJsonToTxtTest {

    @Autowired
    private JsonToTextChunkerService jsonToTextChunkerService;

    public static void main(String[] args) {
        SpringApplication app = new SpringApplication(ConvertJsonToTxtTest.class);
        app.run(args);
    }

    @Bean
    public CommandLineRunner run() {
        return args -> {
            try {
                // 源文件路径
                String sourceJsonPath = "d:\\work_projects\\training\\ai_customer_service_WD-C-011\\02_code\\Ai-Consult\\ai_consult_backend\\cleaned_documents\\0b425b96-7a35-4df2-9883-761b76a953d8_cleaned.json";
                
                System.out.println("========================================");
                System.out.println("开始转换 JSON 到 TXT 格式");
                System.out.println("源文件：" + sourceJsonPath);
                System.out.println("========================================");
                
                // 读取 JSON 文件
                File jsonFile = new File(sourceJsonPath);
                if (!jsonFile.exists()) {
                    System.err.println("源文件不存在：" + sourceJsonPath);
                    return;
                }
                
                String jsonContent = Files.readString(jsonFile.toPath());
                System.out.println("JSON 文件大小：" + jsonContent.length() + " 字符");
                
                // 转换为 TXT
                String txtFilePath = jsonToTextChunkerService.convertJsonToTxt(jsonContent);
                System.out.println("TXT 文件已生成：" + txtFilePath);
                
                // 读取并打印 TXT 内容
                String txtContent = Files.readString(Paths.get(txtFilePath));
                System.out.println("\n========================================");
                System.out.println("TXT 文件内容预览:");
                System.out.println("========================================");
                System.out.println(txtContent);
                
                // 复制到源目录
                String destPath = "d:\\work_projects\\training\\ai_customer_service_WD-C-011\\02_code\\Ai-Consult\\ai_consult_backend\\cleaned_documents\\0b425b96-7a35-4df2-9883-761b76a953d8_cleaned.txt";
                Path sourcePath = Paths.get(txtFilePath);
                Path destFilePath = Paths.get(destPath);
                Files.copy(sourcePath, destFilePath, StandardCopyOption.REPLACE_EXISTING);
                
                System.out.println("\n========================================");
                System.out.println("文件已复制到：" + destPath);
                System.out.println("========================================");
                
                // 进行分块测试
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
                
                // 保存分块后的文件
                String chunkedFilePath = jsonToTextChunkerService.saveChunksToTempFile(chunks);
                System.out.println("\n分块文件已保存：" + chunkedFilePath);
                
            } catch (Exception e) {
                System.err.println("转换失败：" + e.getMessage());
                e.printStackTrace();
            }
        };
    }
}
