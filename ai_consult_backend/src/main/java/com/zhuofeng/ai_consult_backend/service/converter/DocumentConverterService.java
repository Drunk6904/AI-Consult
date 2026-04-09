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
            "pdf", "doc", "docx", "txt", "rtf", "odt"
    ));

    private final Tika tika;
    private final Parser parser;

    public DocumentConverterService() {
        this.tika = new Tika();
        this.parser = new AutoDetectParser();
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
        
        String rawText = extractTextWithTika(file);
        String markdown = formatToMarkdown(rawText);
        
        log.info("Document converted successfully: {}", filePath);
        return markdown;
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

        for (int i = 0; i < lines.length; i++) {
            String line = lines[i].trim();
            
            if (line.isEmpty()) {
                result.append("\n");
                continue;
            }

            if (isLikelyHeading(line, i, lines)) {
                result.append("## ").append(line).append("\n\n");
            } else {
                result.append(line).append("\n");
            }
        }

        return result.toString();
    }

    private boolean isLikelyHeading(String line, int index, String[] lines) {
        if (line.length() > 100) {
            return false;
        }

        if (line.matches("^第[一二三四五六七八九十百千0-9]+[章节条篇].*$")) {
            return true;
        }

        if (line.matches("^\\d+\\.\\s.*$")) {
            return true;
        }

        if (line.matches("^[一二三四五六七八九十]+[、.].*$")) {
            return true;
        }

        if (index > 0 && index < lines.length - 1) {
            String prevLine = lines[index - 1].trim();
            String nextLine = lines[index + 1].trim();
            if (prevLine.isEmpty() && nextLine.isEmpty()) {
                return line.length() < 50;
            }
        }

        return false;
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
