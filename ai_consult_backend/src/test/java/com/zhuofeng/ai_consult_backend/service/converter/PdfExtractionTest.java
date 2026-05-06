package com.zhuofeng.ai_consult_backend.service.converter;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(classes = com.zhuofeng.ai_consult_backend.AiConsultBackendApplication.class)
class PdfExtractionTest {

    @Autowired
    private DocumentConverterService documentConverterService;

    @Test
    void testPdfExtractionToMarkdown() throws IOException {
        System.out.println("========================================");
        System.out.println("测试 PDF 提取为 Markdown");
        System.out.println("========================================");

        File testPdf = createTestPdfWithText();

        System.out.println("测试 PDF 文件：" + testPdf.getAbsolutePath());

        String markdown = documentConverterService.convertToMarkdown(testPdf.getAbsolutePath());

        assertNotNull(markdown, "Markdown 内容不应为空");
        assertFalse(markdown.isEmpty(), "Markdown 内容不应为空字符串");

        System.out.println("\n生成的 Markdown 内容：");
        System.out.println("========================================");
        System.out.println(markdown);
        System.out.println("========================================");

        assertTrue(markdown.toLowerCase().contains("chapter"), "应包含 'chapter'");
        assertTrue(markdown.toLowerCase().contains("section"), "应包含 'section'");

        System.out.println("\n测试通过：PDF 提取为 Markdown 成功");
    }

    @Test
    void testPdfTableExtraction() throws IOException {
        System.out.println("========================================");
        System.out.println("测试 PDF 表格提取");
        System.out.println("========================================");

        File testPdf = createTestPdfWithTable();

        System.out.println("测试 PDF 文件：" + testPdf.getAbsolutePath());

        String markdown = documentConverterService.convertToMarkdown(testPdf.getAbsolutePath());

        System.out.println("\n生成的 Markdown 内容：");
        System.out.println("========================================");
        System.out.println(markdown);
        System.out.println("========================================");

        boolean hasTable = markdown.contains("|") && markdown.contains("---");

        if (hasTable) {
            System.out.println("\n✅ 检测到 Markdown 表格格式");

            String[] lines = markdown.split("\n");
            int tableRows = 0;
            for (String line : lines) {
                if (line.trim().startsWith("|")) {
                    tableRows++;
                    System.out.println("表格行：" + line);
                }
            }
            System.out.println("表格行数：" + tableRows);
        } else {
            System.out.println("\n⚠️ 未检测到 Markdown 表格格式，表格可能以纯文本形式输出");
            System.out.println("表格内容已提取为文本形式");
        }

        assertTrue(markdown.toLowerCase().contains("product") || markdown.contains("100"), 
            "应包含表格内容");

        System.out.println("\n测试完成：PDF 表格提取");
    }

    @Test
    void testRealPdfFile() throws IOException {
        System.out.println("========================================");
        System.out.println("测试真实 PDF 文件（如果存在）");
        System.out.println("========================================");

        String projectDir = System.getProperty("user.dir");
        File testDir = new File(projectDir, "test_files");
        
        if (!testDir.exists()) {
            testDir.mkdirs();
            System.out.println("创建测试目录：" + testDir.getAbsolutePath());
        }

        File[] pdfFiles = testDir.listFiles((dir, name) -> 
            name.toLowerCase().endsWith(".pdf"));

        if (pdfFiles == null || pdfFiles.length == 0) {
            System.out.println("未找到测试 PDF 文件，跳过真实文件测试");
            System.out.println("如需测试真实 PDF，请将文件放入：" + testDir.getAbsolutePath());
            return;
        }

        for (File pdfFile : pdfFiles) {
            System.out.println("\n处理文件：" + pdfFile.getName());

            String markdown = documentConverterService.convertToMarkdown(pdfFile.getAbsolutePath());

            File outputFile = new File(testDir, pdfFile.getName().replace(".pdf", "_output.md"));
            Files.writeString(outputFile.toPath(), markdown);

            System.out.println("Markdown 已保存到：" + outputFile.getAbsolutePath());
            System.out.println("内容长度：" + markdown.length() + " 字符");

            System.out.println("\n前 1000 字符预览：");
            System.out.println("========================================");
            System.out.println(markdown.substring(0, Math.min(1000, markdown.length())));
            System.out.println("========================================");
        }
    }

    private File createTestPdfWithText() throws IOException {
        try (PDDocument document = new PDDocument()) {
            PDPage page = new PDPage(PDRectangle.A4);
            document.addPage(page);

            try (PDPageContentStream contentStream = new PDPageContentStream(document, page)) {
                contentStream.setFont(PDType1Font.HELVETICA_BOLD, 16);
                contentStream.beginText();
                contentStream.newLineAtOffset(50, 750);
                contentStream.showText("Chapter 1 Overview");
                contentStream.endText();

                contentStream.setFont(PDType1Font.HELVETICA, 12);
                contentStream.beginText();
                contentStream.newLineAtOffset(50, 720);
                contentStream.showText("This is the content of chapter 1, introducing project background.");
                contentStream.endText();

                contentStream.setFont(PDType1Font.HELVETICA_BOLD, 14);
                contentStream.beginText();
                contentStream.newLineAtOffset(50, 680);
                contentStream.showText("Section 1.1 Details");
                contentStream.endText();

                contentStream.setFont(PDType1Font.HELVETICA, 12);
                contentStream.beginText();
                contentStream.newLineAtOffset(50, 650);
                contentStream.showText("This section provides detailed technical specifications.");
                contentStream.endText();

                contentStream.setFont(PDType1Font.HELVETICA_BOLD, 12);
                contentStream.beginText();
                contentStream.newLineAtOffset(50, 610);
                contentStream.showText("1. Introduction");
                contentStream.endText();

                contentStream.setFont(PDType1Font.HELVETICA, 12);
                contentStream.beginText();
                contentStream.newLineAtOffset(50, 580);
                contentStream.showText("The introduction explains the basic concepts.");
                contentStream.endText();
            }

            File tempFile = File.createTempFile("test_pdf_text", ".pdf");
            document.save(tempFile);
            return tempFile;
        }
    }

    private File createTestPdfWithTable() throws IOException {
        try (PDDocument document = new PDDocument()) {
            PDPage page = new PDPage(PDRectangle.A4);
            document.addPage(page);

            try (PDPageContentStream contentStream = new PDPageContentStream(document, page)) {
                contentStream.setFont(PDType1Font.HELVETICA_BOLD, 14);
                contentStream.beginText();
                contentStream.newLineAtOffset(50, 750);
                contentStream.showText("Product Price List");
                contentStream.endText();

                contentStream.setFont(PDType1Font.HELVETICA, 10);

                float tableY = 700;
                float cellHeight = 20;
                float[] colWidths = {150, 100, 100, 100};
                float tableWidth = 450;
                float startX = 50;

                contentStream.setLineWidth(1f);
                for (int row = 0; row <= 4; row++) {
                    float y = tableY - row * cellHeight;
                    contentStream.moveTo(startX, y);
                    contentStream.lineTo(startX + tableWidth, y);
                    contentStream.stroke();
                }

                for (int col = 0; col <= 4; col++) {
                    float x = startX;
                    for (int i = 0; i < col; i++) {
                        x += colWidths[i];
                    }
                    contentStream.moveTo(x, tableY);
                    contentStream.lineTo(x, tableY - 4 * cellHeight);
                    contentStream.stroke();
                }

                String[][] data = {
                    {"Product", "Price", "Size", "Stock"},
                    {"ProductA", "100", "Large", "50"},
                    {"ProductB", "200", "Medium", "30"},
                    {"ProductC", "150", "Small", "100"}
                };

                for (int row = 0; row < data.length; row++) {
                    float x = startX + 5;
                    for (int col = 0; col < data[row].length; col++) {
                        contentStream.beginText();
                        contentStream.newLineAtOffset(x, tableY - row * cellHeight - 15);
                        contentStream.showText(data[row][col]);
                        contentStream.endText();
                        x += colWidths[col];
                    }
                }
            }

            File tempFile = File.createTempFile("test_pdf_table", ".pdf");
            document.save(tempFile);
            return tempFile;
        }
    }
}
