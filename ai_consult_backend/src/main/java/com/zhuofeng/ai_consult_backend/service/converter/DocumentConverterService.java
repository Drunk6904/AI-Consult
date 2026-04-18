package com.zhuofeng.ai_consult_backend.service.converter;

import lombok.extern.slf4j.Slf4j;
import org.apache.tika.Tika;
import org.apache.tika.metadata.Metadata;
import org.apache.tika.metadata.TikaCoreProperties;
import org.apache.tika.parser.AutoDetectParser;
import org.apache.tika.parser.ParseContext;
import org.apache.tika.parser.Parser;
import org.apache.tika.sax.BodyContentHandler;
import org.springframework.stereotype.Service;
import org.xml.sax.ContentHandler;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Slf4j
@Service
public class DocumentConverterService {

    private static final Set<String> SUPPORTED_EXTENSIONS = new HashSet<>(Arrays.asList(
            "pdf", "doc", "docx", "xls", "xlsx", "txt", "md", "rtf", "odt"
    ));

    private static final Set<String> EXCEL_EXTENSIONS = new HashSet<>(Arrays.asList("xls", "xlsx"));

    private static final Set<String> WORD_EXTENSIONS = new HashSet<>(Arrays.asList("doc", "docx"));

    private final Tika tika;
    private final Parser parser;
    private final ExcelToMarkdownConverter excelConverter;
    private final WordToMarkdownConverter wordConverter;
    private final PdfTableExtractor pdfTableExtractor;

    public DocumentConverterService() {
        this.tika = new Tika();
        this.parser = new AutoDetectParser();
        this.excelConverter = new ExcelToMarkdownConverter();
        this.wordConverter = new WordToMarkdownConverter();
        this.pdfTableExtractor = new PdfTableExtractor();
    }

    public String convertToMarkdown(String filePath) throws IOException {
        File file = new File(filePath);
        if (!file.exists()) {
            throw new IOException("File not found: " + filePath);
        }

        String extension = getFileExtension(file.getName());
        if (!SUPPORTED_EXTENSIONS.contains(extension.toLowerCase())) {
            throw new IOException("Unsupported file type: " + extension);
        }

        log.info("Converting document to Markdown: {}", filePath);

        if (WORD_EXTENSIONS.contains(extension.toLowerCase())) {
            String markdown = wordConverter.convertToMarkdown(filePath);
            log.info("Word document converted successfully: {}", filePath);
            return markdown;
        }

        if (EXCEL_EXTENSIONS.contains(extension.toLowerCase())) {
            String markdown = excelConverter.convertToMarkdown(filePath);
            log.info("Excel document converted successfully: {}", filePath);
            return markdown;
        }

        if ("pdf".equals(extension.toLowerCase())) {
            String markdown = extractPdfWithTables(file);
            log.info("PDF document converted successfully: {}", filePath);
            return markdown;
        }

        String rawText = extractTextWithTika(file);
        String markdown = formatToMarkdown(rawText);
        
        log.info("Document converted successfully: {}", filePath);
        return markdown;
    }

    private String extractPdfWithTables(File file) throws IOException {
        try {
            PdfTableExtractor.ExtractionResult result = pdfTableExtractor.extractTablesWithText(file);
            String content = result.getFullContent();

            if (content == null || content.trim().isEmpty()) {
                log.warn("PDF table extractor returned empty content, falling back to Tika for: {}", file.getName());
                return formatToMarkdown(extractTextWithTika(file));
            }

            log.info("PDF extracted with table detection: {} chars text, {} chars tables",
                    result.getTextContent().length(), result.getTableContent().length());

            return formatToMarkdown(content);
        } catch (Exception e) {
            log.warn("PDF table extraction failed, falling back to Tika for: {}", file.getName(), e);
            return formatToMarkdown(extractTextWithTika(file));
        }
    }

    private String extractTextWithTika(File file) throws IOException {
        try (InputStream stream = new FileInputStream(file)) {
            Metadata metadata = new Metadata();
            metadata.set(TikaCoreProperties.RESOURCE_NAME_KEY, file.getName());
            
            ContentHandler handler = new BodyContentHandler(-1);
            ParseContext context = new ParseContext();
            context.set(Parser.class, parser);
            
            parser.parse(stream, handler, metadata, context);
            
            String text = handler.toString();
            
            log.info("Extracted text length: {} characters", text.length());
            log.debug("Metadata: {}", Arrays.toString(metadata.names()));
            
            return text;
        } catch (Exception e) {
            log.error("Error extracting text with Tika", e);
            throw new IOException("Failed to extract text from document", e);
        }
    }

    private String formatToMarkdown(String rawText) {
        if (rawText == null || rawText.trim().isEmpty()) {
            return "";
        }

        String markdown = rawText;

        markdown = normalizeLineEndings(markdown);
        markdown = removeExtraBlankLines(markdown);
        markdown = formatHeadings(markdown);
        markdown = formatLists(markdown);
        markdown = formatCodeBlocks(markdown);
        markdown = preserveChinesePunctuation(markdown);

        return markdown.trim();
    }

    private String normalizeLineEndings(String text) {
        return text.replaceAll("\r\n", "\n")
                   .replaceAll("\r", "\n");
    }

    private String removeExtraBlankLines(String text) {
        return text.replaceAll("\\n{3,}", "\n\n");
    }

    private String formatHeadings(String text) {
        String[] lines = text.split("\n");
        StringBuilder result = new StringBuilder();
        int prevHeadingLevel = 0;
        boolean prevWasHeading = false;

        for (int i = 0; i < lines.length; i++) {
            String line = lines[i].trim();

            if (line.isEmpty()) {
                result.append("\n");
                prevWasHeading = false;
                continue;
            }

            int level = detectHeadingLevel(line, i, lines, prevHeadingLevel);
            if (level > 0) {
                if (prevWasHeading && level <= prevHeadingLevel) {
                    result.append(line).append("\n");
                    prevWasHeading = false;
                } else {
                    String prefix = "#".repeat(level);
                    result.append(prefix).append(" ").append(line).append("\n\n");
                    prevHeadingLevel = level;
                    prevWasHeading = true;
                }
            } else {
                result.append(line).append("\n");
                prevWasHeading = false;
            }
        }

        return result.toString();
    }

    private int detectHeadingLevel(String line, int index, String[] lines, int prevHeadingLevel) {
        if (line.length() > 100) return 0;
        if (line.startsWith("|")) return 0;
        if (line.startsWith("-") || line.startsWith("*")) return 0;
        if (line.matches("^\\d+$")) return 0;
        if (line.matches(".*[。！？].+")) return 0;

        if (line.matches("^第[一二三四五六七八九十百千0-9]+[章篇].*$")) return 1;

        if (line.matches("^第[一二三四五六七八九十百千0-9]+[节条].*$")) return 2;

        if (line.matches("^[一二三四五六七八九十]+[、].*$")) return 2;

        if (line.matches("^[（(][一二三四五六七八九十]+[）)].*$")) return 3;

        if (line.matches("^\\d+\\.\\d+\\.\\d+\\s.*$")) return 4;

        if (line.matches("^\\d+\\.\\d+\\s.*$")) return 3;

        if (line.matches("^\\d+\\.\\s.{2,}$")) return 3;

        if (line.matches("^[（(]\\d+[）)].*$")) return 4;

        if (line.matches("^[①②③④⑤⑥⑦⑧⑨⑩].*$")) return 4;

        if (index > 0 && index < lines.length - 1) {
            String prevLine = lines[index - 1].trim();
            String nextLine = lines[index + 1].trim();
            if (prevLine.isEmpty() && nextLine.isEmpty() && line.length() < 30) {
                if (line.matches("^[A-Z\\s]+$") || line.matches("^[A-Z][a-z]+(\\s[A-Z][a-z]+)*$")) {
                    return 1;
                }
                return 3;
            }
        }

        return 0;
    }

    private String formatLists(String text) {
        String[] lines = text.split("\n");
        StringBuilder result = new StringBuilder();

        for (String line : lines) {
            String trimmed = line.trim();
            
            if (trimmed.matches("^\\d+[、.].*$")) {
                Matcher matcher = Pattern.compile("^(\\d+)[、.](.*)$").matcher(trimmed);
                if (matcher.matches()) {
                    result.append(matcher.group(1)).append(". ").append(matcher.group(2).trim()).append("\n");
                    continue;
                }
            }

            if (trimmed.matches("^[●○◆■▪▸►].*$")) {
                result.append("- ").append(trimmed.substring(1).trim()).append("\n");
                continue;
            }

            result.append(line).append("\n");
        }

        return result.toString();
    }

    private String formatCodeBlocks(String text) {
        return text;
    }

    private String preserveChinesePunctuation(String text) {
        return text;
    }

    private String getFileExtension(String fileName) {
        if (fileName == null || !fileName.contains(".")) {
            return "";
        }
        return fileName.substring(fileName.lastIndexOf(".") + 1).toLowerCase();
    }

    public boolean isSupportedFile(String fileName) {
        String extension = getFileExtension(fileName);
        return SUPPORTED_EXTENSIONS.contains(extension.toLowerCase());
    }
}
