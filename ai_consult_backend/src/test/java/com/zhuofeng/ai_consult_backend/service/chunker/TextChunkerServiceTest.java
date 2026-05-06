package com.zhuofeng.ai_consult_backend.service.chunker;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class TextChunkerServiceTest {

    @Autowired
    private TextChunkerService textChunkerService;

    @Test
    void testChunkTextWithEmptyString() {
        List<String> chunks = textChunkerService.chunkText("");
        assertTrue(chunks.isEmpty());
    }

    @Test
    void testChunkTextWithNull() {
        List<String> chunks = textChunkerService.chunkText(null);
        assertTrue(chunks.isEmpty());
    }

    @Test
    void testChunkTextWithDefaults() {
        String text = "这是一个测试段落。\n" +
                "这是第二个测试段落。这个段落稍微长一点，用来测试分块功能。\n" +
                "这是第三个测试段落。";
        
        List<String> chunks = textChunkerService.chunkText(text);
        assertFalse(chunks.isEmpty());
    }

    @Test
    void testChunkTextWithCustomSize() {
        String text = "这是第一个测试段落。这是一个比较短的段落。\n" +
                "这是第二个测试段落。这个段落稍微长一点，用来测试分块功能。我们希望这个段落能够和前一个段落一起被分到同一个块中。\n" +
                "这是第三个测试段落。";
        
        List<String> chunks = textChunkerService.chunkText(text, 200);
        assertFalse(chunks.isEmpty());
        assertTrue(chunks.size() >= 1);
    }

    @Test
    void testChunkTextWithOverlap() {
        String text = "段落一：这是第一个测试段落。\n" +
                "段落二：这是第二个测试段落。这个段落稍微长一点，用来测试分块功能。\n" +
                "段落三：这是第三个测试段落。\n" +
                "段落四：这是第四个测试段落，用来验证重叠功能是否正常工作。";
        
        List<String> chunks = textChunkerService.chunkText(text, 50, 20);
        assertFalse(chunks.isEmpty());
        assertTrue(chunks.size() >= 2);
    }

    @Test
    void testLongParagraphSplitting() {
        StringBuilder longText = new StringBuilder();
        for (int i = 0; i < 10; i++) {
            longText.append("这是一个很长的段落。");
            longText.append("它包含了很多句子。");
            longText.append("目的是测试段落超过chunkSize时的处理方式。");
        }
        
        List<String> chunks = textChunkerService.chunkText(longText.toString(), 100, 20);
        assertFalse(chunks.isEmpty());
        assertTrue(chunks.size() > 1);
    }

    @Test
    void testInvalidChunkSize() {
        String text = "这是一个测试段落。";
        List<String> chunks = textChunkerService.chunkText(text, -1, 10);
        assertFalse(chunks.isEmpty());
        assertEquals(1, chunks.size());
    }

    @Test
    void testOverlapLargerThanChunkSize() {
        String text = "这是第一个段落。\n这是第二个段落。\n这是第三个段落。";
        List<String> chunks = textChunkerService.chunkText(text, 50, 100);
        assertFalse(chunks.isEmpty());
    }
}
