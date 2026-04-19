package com.zhuofeng.ai_consult_backend.service.workflow;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.zhuofeng.ai_consult_backend.service.chunker.JsonToTextChunkerService;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(classes = com.zhuofeng.ai_consult_backend.AiConsultBackendApplication.class)
class TableDataCleanerServiceTest {

    @Autowired
    private TableDataCleanerService tableDataCleanerService;

    @Autowired
    private JsonToTextChunkerService jsonToTextChunkerService;

    private File testExcelFile;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @BeforeEach
    void setUp() throws IOException {
        testExcelFile = createTestExcelFile();
    }

    @Test
    void testCleanExcelData() throws IOException {
        System.out.println("========================================");
        System.out.println("测试 Excel 表格数据清洗");
        System.out.println("测试文件：" + testExcelFile.getAbsolutePath());
        System.out.println("========================================");

        Map<String, Object> result = tableDataCleanerService.cleanExcelData(testExcelFile.getAbsolutePath());

        assertNotNull(result, "结果不应为空");
        assertFalse(result.isEmpty(), "结果不应为空 Map");

        System.out.println("\n生成的分段数量：" + result.size());
        System.out.println("\nJSON 内容：");
        String jsonContent = objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(result);
        System.out.println(jsonContent);

        for (Map.Entry<String, Object> entry : result.entrySet()) {
            String key = entry.getKey();
            assertTrue(key.startsWith("segment_"), "键名应以 segment_ 开头，实际为：" + key);

            @SuppressWarnings("unchecked")
            Map<String, Object> segment = (Map<String, Object>) entry.getValue();

            assertTrue(segment.containsKey("text"), "segment 应包含 text 字段");
            assertTrue(segment.containsKey("tags"), "segment 应包含 tags 字段");

            String text = (String) segment.get("text");
            assertNotNull(text, "text 不应为空");
            assertFalse(text.isEmpty(), "text 不应为空字符串");

            System.out.println("\n--- " + key + " ---");
            System.out.println("text: " + text);
            System.out.println("tags: " + segment.get("tags"));
        }
    }

    @Test
    void testConvertToJsonAndTxt() throws IOException {
        System.out.println("========================================");
        System.out.println("测试 Excel 转 JSON 再转 TXT");
        System.out.println("========================================");

        Map<String, Object> result = tableDataCleanerService.cleanExcelData(testExcelFile.getAbsolutePath());

        File tempJsonFile = File.createTempFile("test_excel_cleaned", ".json");
        try {
            String jsonContent = objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(result);
            Files.writeString(tempJsonFile.toPath(), jsonContent);

            System.out.println("\nJSON 文件已保存：" + tempJsonFile.getAbsolutePath());
            System.out.println("JSON 内容：");
            System.out.println(jsonContent);

            String txtFilePath = jsonToTextChunkerService.convertJsonToTxt(tempJsonFile);
            File txtFile = new File(txtFilePath);

            assertTrue(txtFile.exists(), "TXT 文件应该存在");

            String txtContent = Files.readString(txtFile.toPath());

            System.out.println("\n========================================");
            System.out.println("TXT 文件内容：");
            System.out.println("========================================");
            System.out.println(txtContent);

            assertTrue(txtContent.contains("&&&&"), "应该包含父块分隔符 &&&&");
            assertTrue(txtContent.contains("###"), "应该包含子块分隔符 ###");

            String[] segments = txtContent.split("&&&&");
            System.out.println("\n分段数量：" + (segments.length - 1));

            for (int i = 0; i < segments.length; i++) {
                if (!segments[i].trim().isEmpty()) {
                    System.out.println("\n--- Segment " + (i + 1) + " ---");
                    System.out.println(segments[i].trim());
                }
            }

        } finally {
            tempJsonFile.delete();
        }
    }

    @Test
    void testSegmentFormat() throws IOException {
        System.out.println("========================================");
        System.out.println("测试分段格式是否符合预期");
        System.out.println("========================================");

        Map<String, Object> result = tableDataCleanerService.cleanExcelData(testExcelFile.getAbsolutePath());

        for (Map.Entry<String, Object> entry : result.entrySet()) {
            @SuppressWarnings("unchecked")
            Map<String, Object> segment = (Map<String, Object>) entry.getValue();

            String text = (String) segment.get("text");

            assertTrue(text.contains(":"), "text 应包含 '列名: 值' 格式");

            String[] parts = text.split(", ");
            assertTrue(parts.length >= 2, "text 应包含至少两列数据");

            for (String part : parts) {
                assertTrue(part.contains(":"),
                    "每部分应为 '列名: 值' 格式，实际为：" + part);
            }

            System.out.println("验证通过：" + entry.getKey());
            System.out.println("  text: " + text);
        }
    }

    @Test
    void testTagsFormat() throws IOException {
        System.out.println("========================================");
        System.out.println("测试标签格式是否符合预期");
        System.out.println("========================================");

        Map<String, Object> result = tableDataCleanerService.cleanExcelData(testExcelFile.getAbsolutePath());

        for (Map.Entry<String, Object> entry : result.entrySet()) {
            @SuppressWarnings("unchecked")
            Map<String, Object> segment = (Map<String, Object>) entry.getValue();

            @SuppressWarnings("unchecked")
            java.util.List<String> tags = (java.util.List<String>) segment.get("tags");

            assertNotNull(tags, "tags 不应为空");
            assertFalse(tags.isEmpty(), "tags 不应为空列表");

            String sheetName = tags.get(0);
            assertNotNull(sheetName, "第一个标签应为 Sheet 名称");
            assertFalse(sheetName.isEmpty(), "Sheet 名称不应为空");

            System.out.println("验证通过：" + entry.getKey());
            System.out.println("  tags: " + tags);
        }
    }

    private File createTestExcelFile() throws IOException {
        Workbook workbook = new XSSFWorkbook();

        Sheet sheet1 = workbook.createSheet("产品报价单");

        Row headerRow = sheet1.createRow(0);
        headerRow.createCell(0).setCellValue("产品名称");
        headerRow.createCell(1).setCellValue("价格");
        headerRow.createCell(2).setCellValue("规格");
        headerRow.createCell(3).setCellValue("库存");

        Row row1 = sheet1.createRow(1);
        row1.createCell(0).setCellValue("产品A");
        row1.createCell(1).setCellValue("100元");
        row1.createCell(2).setCellValue("大");
        row1.createCell(3).setCellValue(50);

        Row row2 = sheet1.createRow(2);
        row2.createCell(0).setCellValue("产品B");
        row2.createCell(1).setCellValue("200元");
        row2.createCell(2).setCellValue("中");
        row2.createCell(3).setCellValue(30);

        Row row3 = sheet1.createRow(3);
        row3.createCell(0).setCellValue("产品C");
        row3.createCell(1).setCellValue("150元");
        row3.createCell(2).setCellValue("小");
        row3.createCell(3).setCellValue(100);

        Sheet sheet2 = workbook.createSheet("客户信息");

        Row headerRow2 = sheet2.createRow(0);
        headerRow2.createCell(0).setCellValue("客户名称");
        headerRow2.createCell(1).setCellValue("联系方式");
        headerRow2.createCell(2).setCellValue("地址");

        Row row4 = sheet2.createRow(1);
        row4.createCell(0).setCellValue("张三");
        row4.createCell(1).setCellValue("13800138000");
        row4.createCell(2).setCellValue("北京市朝阳区");

        Row row5 = sheet2.createRow(2);
        row5.createCell(0).setCellValue("李四");
        row5.createCell(1).setCellValue("13900139000");
        row5.createCell(2).setCellValue("上海市浦东新区");

        File tempFile = File.createTempFile("test_excel", ".xlsx");
        try (FileOutputStream fos = new FileOutputStream(tempFile)) {
            workbook.write(fos);
        }
        workbook.close();

        System.out.println("测试 Excel 文件已创建：" + tempFile.getAbsolutePath());
        return tempFile;
    }
}
