package com.zhuofeng.ai_consult_backend.service.converter;

import lombok.extern.slf4j.Slf4j;
import org.apache.poi.hwpf.HWPFDocument;
import org.apache.poi.hwpf.usermodel.Paragraph;
import org.apache.poi.hwpf.usermodel.Range;
import org.apache.poi.hwpf.usermodel.Table;
import org.apache.poi.hwpf.usermodel.TableCell;
import org.apache.poi.hwpf.usermodel.TableRow;
import org.apache.poi.xwpf.usermodel.IBodyElement;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.apache.poi.xwpf.usermodel.XWPFRun;
import org.apache.poi.xwpf.usermodel.XWPFTable;
import org.apache.poi.xwpf.usermodel.XWPFTableCell;
import org.apache.poi.xwpf.usermodel.XWPFTableRow;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTNumPr;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTPPr;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
public class WordToMarkdownConverter {

    public String convertToMarkdown(String filePath) throws IOException {
        File file = new File(filePath);
        if (!file.exists()) {
            throw new IOException("File not found: " + filePath);
        }

        String fileName = file.getName().toLowerCase();
        if (fileName.endsWith(".docx")) {
            return convertDocx(file);
        } else if (fileName.endsWith(".doc")) {
            return convertDoc(file);
        } else {
            throw new IOException("Unsupported Word file type: " + fileName);
        }
    }

    private String convertDocx(File file) throws IOException {
        try (InputStream is = new FileInputStream(file);
             XWPFDocument document = new XWPFDocument(is)) {

            StringBuilder markdown = new StringBuilder();
            Map<Integer, Integer> numIdToCounter = new HashMap<>();

            for (IBodyElement element : document.getBodyElements()) {
                if (element instanceof XWPFParagraph) {
                    XWPFParagraph paragraph = (XWPFParagraph) element;
                    String paragraphMd = convertDocxParagraph(paragraph, numIdToCounter);
                    if (paragraphMd != null && !paragraphMd.isEmpty()) {
                        markdown.append(paragraphMd).append("\n\n");
                    }
                } else if (element instanceof XWPFTable) {
                    XWPFTable table = (XWPFTable) element;
                    String tableMd = convertDocxTable(table);
                    if (tableMd != null && !tableMd.isEmpty()) {
                        markdown.append(tableMd).append("\n\n");
                    }
                }
            }

            String result = markdown.toString().replaceAll("\\n{3,}", "\n\n").trim();
            log.info("DOCX converted to markdown, length: {} characters", result.length());
            return result;
        }
    }

    private String convertDocxParagraph(XWPFParagraph paragraph, Map<Integer, Integer> numIdToCounter) {
        String text = getParagraphText(paragraph);
        if (text.trim().isEmpty()) {
            return "";
        }

        String headingMd = detectDocxHeading(paragraph);
        if (headingMd != null) {
            return headingMd + " " + text.trim();
        }

        String listMd = detectDocxListItem(paragraph, numIdToCounter);
        if (listMd != null) {
            return listMd + " " + text.trim();
        }

        return text.trim();
    }

    private String getParagraphText(XWPFParagraph paragraph) {
        StringBuilder sb = new StringBuilder();
        for (XWPFRun run : paragraph.getRuns()) {
            String runText = run.getText(0);
            if (runText != null) {
                if (run.isBold()) {
                    sb.append("**").append(runText).append("**");
                } else if (run.isItalic()) {
                    sb.append("*").append(runText).append("*");
                } else {
                    sb.append(runText);
                }
            }
        }
        return sb.toString();
    }

    private String detectDocxHeading(XWPFParagraph paragraph) {
        String styleId = paragraph.getStyle();
        if (styleId != null) {
            String lowerStyle = styleId.toLowerCase();
            if (lowerStyle.contains("heading1") || lowerStyle.equals("1") || lowerStyle.equals("heading 1")) {
                return "#";
            }
            if (lowerStyle.contains("heading2") || lowerStyle.equals("2") || lowerStyle.equals("heading 2")) {
                return "##";
            }
            if (lowerStyle.contains("heading3") || lowerStyle.equals("3") || lowerStyle.equals("heading 3")) {
                return "###";
            }
            if (lowerStyle.contains("heading4") || lowerStyle.equals("4") || lowerStyle.equals("heading 4")) {
                return "####";
            }
        }

        CTPPr pPr = paragraph.getCTP().getPPr();
        if (pPr != null && pPr.isSetOutlineLvl()) {
            int level = pPr.getOutlineLvl().getVal().intValue();
            switch (level) {
                case 0: return "#";
                case 1: return "##";
                case 2: return "###";
                case 3: return "####";
                default: return "#";
            }
        }

        return null;
    }

    private String detectDocxListItem(XWPFParagraph paragraph, Map<Integer, Integer> numIdToCounter) {
        CTPPr pPr = paragraph.getCTP().getPPr();
        if (pPr == null || !pPr.isSetNumPr()) {
            return null;
        }

        CTNumPr numPr = pPr.getNumPr();
        if (numPr == null || !numPr.isSetNumId()) {
            return null;
        }

        int numId = numPr.getNumId().getVal().intValue();
        if (numId == 0) {
            return null;
        }

        String numFmt = paragraph.getNumFmt();
        int ilvl = numPr.isSetIlvl() ? numPr.getIlvl().getVal().intValue() : 0;

        String indent = "  ".repeat(ilvl);

        if ("bullet".equalsIgnoreCase(numFmt) || "none".equalsIgnoreCase(numFmt)) {
            return indent + "-";
        }

        if ("decimal".equalsIgnoreCase(numFmt)) {
            int counter = numIdToCounter.getOrDefault(numId, 0) + 1;
            numIdToCounter.put(numId, counter);
            return indent + counter + ".";
        }

        int counter = numIdToCounter.getOrDefault(numId, 0) + 1;
        numIdToCounter.put(numId, counter);
        return indent + counter + ".";
    }

    private String convertDocxTable(XWPFTable table) {
        List<XWPFTableRow> rows = table.getRows();
        if (rows.isEmpty()) {
            return "";
        }

        StringBuilder sb = new StringBuilder();

        int maxCols = 0;
        for (XWPFTableRow row : rows) {
            int cellCount = row.getTableCells().size();
            if (cellCount > maxCols) {
                maxCols = cellCount;
            }
        }

        if (maxCols == 0) {
            return "";
        }

        for (int i = 0; i < rows.size(); i++) {
            XWPFTableRow row = rows.get(i);
            List<XWPFTableCell> cells = row.getTableCells();

            sb.append("|");
            for (int j = 0; j < maxCols; j++) {
                if (j < cells.size()) {
                    XWPFTableCell cell = cells.get(j);
                    String cellText = getDocxCellText(cell).replace("|", "\\|").replace("\n", " ").trim();
                    sb.append(" ").append(cellText).append(" |");
                } else {
                    sb.append(" |");
                }
            }
            sb.append("\n");

            if (i == 0) {
                sb.append("|");
                for (int j = 0; j < maxCols; j++) {
                    sb.append(" --- |");
                }
                sb.append("\n");
            }
        }

        return sb.toString().trim();
    }

    private String getDocxCellText(XWPFTableCell cell) {
        StringBuilder sb = new StringBuilder();
        for (XWPFParagraph para : cell.getParagraphs()) {
            String text = getParagraphText(para);
            if (!sb.isEmpty() && !text.isEmpty()) {
                sb.append(" ");
            }
            sb.append(text);
        }
        return sb.toString();
    }

    private String convertDoc(File file) throws IOException {
        try (InputStream is = new FileInputStream(file);
             HWPFDocument document = new HWPFDocument(is)) {

            StringBuilder markdown = new StringBuilder();
            Range range = document.getRange();

            int numParagraphs = range.numParagraphs();
            int i = 0;
            int listCounter = 0;

            while (i < numParagraphs) {
                Paragraph paragraph = range.getParagraph(i);

                if (range.getTable(paragraph) != null) {
                    Table table = range.getTable(paragraph);
                    String tableMd = convertDocTable(table);
                    if (tableMd != null && !tableMd.isEmpty()) {
                        markdown.append(tableMd).append("\n\n");
                    }
                    i += table.numParagraphs();
                    listCounter = 0;
                    continue;
                }

                String text = paragraph.text().trim();
                if (text.isEmpty()) {
                    i++;
                    continue;
                }

                String headingMd = detectDocHeading(paragraph, document);
                if (headingMd != null) {
                    markdown.append(headingMd).append(" ").append(text).append("\n\n");
                    listCounter = 0;
                    i++;
                    continue;
                }

                String listMd = detectDocListItem(paragraph, document, listCounter);
                if (listMd != null) {
                    markdown.append(listMd).append(" ").append(text).append("\n\n");
                    i++;
                    continue;
                }

                markdown.append(text).append("\n\n");
                listCounter = 0;
                i++;
            }

            String result = markdown.toString().replaceAll("\\n{3,}", "\n\n").trim();
            log.info("DOC converted to markdown, length: {} characters", result.length());
            return result;
        }
    }

    private String detectDocHeading(Paragraph paragraph, HWPFDocument document) {
        int styleIndex = paragraph.getStyleIndex();
        if (styleIndex >= 0) {
            String styleName = document.getStyleSheet().getStyleDescription(styleIndex).getName();
            if (styleName != null) {
                String lowerStyle = styleName.toLowerCase();
                if (lowerStyle.contains("heading 1") || lowerStyle.equals("heading1")) {
                    return "#";
                }
                if (lowerStyle.contains("heading 2") || lowerStyle.equals("heading2")) {
                    return "##";
                }
                if (lowerStyle.contains("heading 3") || lowerStyle.equals("heading3")) {
                    return "###";
                }
                if (lowerStyle.contains("heading 4") || lowerStyle.equals("heading4")) {
                    return "####";
                }
            }
        }

        if (styleIndex >= 1 && styleIndex <= 4) {
            switch (styleIndex) {
                case 1: return "#";
                case 2: return "##";
                case 3: return "###";
                case 4: return "####";
            }
        }

        return null;
    }

    private String detectDocListItem(Paragraph paragraph, HWPFDocument document, int listCounter) {
        int styleIndex = paragraph.getStyleIndex();
        if (styleIndex >= 0) {
            String styleName = document.getStyleSheet().getStyleDescription(styleIndex).getName();
            if (styleName != null) {
                String lowerStyle = styleName.toLowerCase();
                if (lowerStyle.contains("list") || lowerStyle.contains("bullet") || lowerStyle.contains("lfo")) {
                    if (lowerStyle.contains("bullet")) {
                        return "-";
                    }
                    return (listCounter + 1) + ".";
                }
            }
        }

        String text = paragraph.text().trim();
        if (text.matches("^\\s*[•·\\-–—]\\s+.*$")) {
            return "-";
        }
        if (text.matches("^\\s*\\d+[.)]\\s+.*$")) {
            return (listCounter + 1) + ".";
        }

        return null;
    }

    private String convertDocTable(Table table) {
        int numRows = table.numRows();
        if (numRows == 0) {
            return "";
        }

        StringBuilder sb = new StringBuilder();

        int maxCols = 0;
        for (int r = 0; r < numRows; r++) {
            TableRow row = table.getRow(r);
            int numCells = row.numCells();
            if (numCells > maxCols) {
                maxCols = numCells;
            }
        }

        if (maxCols == 0) {
            return "";
        }

        for (int r = 0; r < numRows; r++) {
            TableRow row = table.getRow(r);
            sb.append("|");
            for (int c = 0; c < maxCols; c++) {
                if (c < row.numCells()) {
                    TableCell cell = row.getCell(c);
                    String cellText = cell.text().replace("|", "\\|").replace("\n", " ").trim();
                    sb.append(" ").append(cellText).append(" |");
                } else {
                    sb.append(" |");
                }
            }
            sb.append("\n");

            if (r == 0) {
                sb.append("|");
                for (int c = 0; c < maxCols; c++) {
                    sb.append(" --- |");
                }
                sb.append("\n");
            }
        }

        return sb.toString().trim();
    }
}
