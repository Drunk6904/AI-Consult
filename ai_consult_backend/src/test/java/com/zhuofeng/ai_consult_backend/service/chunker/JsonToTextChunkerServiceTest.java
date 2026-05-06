package com.zhuofeng.ai_consult_backend.service.chunker;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class JsonToTextChunkerServiceTest {

    @Autowired
    private JsonToTextChunkerService chunkerService;

    private String sampleJson;

    @BeforeEach
    void setUp() {
        sampleJson = """
                {
                    "segment_01": {
                        "标题": "人工智能发展报告",
                        "内容": "人工智能是当今科技领域最热门的话题之一。从深度学习到自然语言处理，AI 技术正在改变我们的生活。",
                        "关键词": "人工智能/深度学习/自然语言处理/机器学习/神经网络"
                    },
                    "segment_02": {
                        "标题": "大模型技术突破",
                        "内容": "近年来，大模型技术取得了突破性进展。GPT 系列、BERT 等模型在各项任务中表现出色。",
                        "关键词": "大模型/GPT/BERT/Transformer/预训练"
                    }
                }
                """;
    }

    @Test
    void testConvertJsonToTxt() throws IOException {
        // 创建临时 JSON 文件
        File tempJsonFile = File.createTempFile("test_segment", ".json");
        Files.writeString(tempJsonFile.toPath(), sampleJson);

        try {
            // 执行转换
            String txtFilePath = chunkerService.convertJsonToTxt(tempJsonFile);

            // 验证文件已创建
            assertNotNull(txtFilePath);
            File txtFile = new File(txtFilePath);
            assertTrue(txtFile.exists(), "TXT 文件应该存在");

            // 验证文件内容
            String content = Files.readString(txtFile.toPath());
            assertTrue(content.contains("&&&&"), "应该包含父块分隔符");
            assertTrue(content.contains("###"), "应该包含子块分隔符");
            assertTrue(content.contains("人工智能是当今科技领域最热门的话题之一"), "应该包含 segment_01 的内容");
            assertTrue(content.contains("大模型技术取得了突破性进展"), "应该包含 segment_02 的内容");

            System.out.println("生成的 TXT 内容:");
            System.out.println(content);
        } finally {
            // 清理临时文件
            tempJsonFile.delete();
        }
    }

    @Test
    void testChunkText() throws IOException {
        // 创建临时 JSON 文件
        File tempJsonFile = File.createTempFile("test_segment", ".json");
        Files.writeString(tempJsonFile.toPath(), sampleJson);

        try {
            // 先转换为 TXT
            String txtFilePath = chunkerService.convertJsonToTxt(tempJsonFile);

            // 执行分块
            List<String> chunks = chunkerService.chunkTxtFile(txtFilePath, 500, 50);

            // 验证分块结果
            assertNotNull(chunks);
            assertFalse(chunks.isEmpty(), "分块列表不应为空");

            System.out.println("分块数量：" + chunks.size());
            for (int i = 0; i < chunks.size(); i++) {
                System.out.println("=== Chunk " + (i + 1) + " ===");
                System.out.println(chunks.get(i));
                System.out.println();
            }
        } finally {
            tempJsonFile.delete();
        }
    }

    @Test
    void testDelimiters() throws IOException {
        // 创建临时 JSON 文件
        File tempJsonFile = File.createTempFile("test_segment", ".json");
        Files.writeString(tempJsonFile.toPath(), sampleJson);

        try {
            // 测试分隔符是否正确
            String txtFilePath = chunkerService.convertJsonToTxt(tempJsonFile);
            String content = Files.readString(Paths.get(txtFilePath));

            // 验证分隔符存在
            assertTrue(content.contains("&&&&"), "应包含父块分隔符 &&&&");
            assertTrue(content.contains("###"), "应包含子块分隔符 ###");

            // 验证分隔符用于分隔不同段落
            String[] parts = content.split("&&&&");
            assertTrue(parts.length >= 2, "应该至少有两个父块");
        } finally {
            tempJsonFile.delete();
        }
    }
}
