package com.zhuofeng.ai_consult_backend.service.converter;

import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellRangeAddress;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.text.SimpleDateFormat;
import java.util.*;

@Slf4j
@Service
public class ExcelToMarkdownConverter {

    private static final String DATE_FORMAT = "yyyy-MM-dd";

    public String convertToMarkdown(String filePath) throws IOException {
        File file = new File(filePath);
        if (!file.exists()) {
            throw new IOException("File not found: " + filePath);
        }

        log.info("Converting Excel file to Markdown: {}", filePath);

        try (InputStream stream = new FileInputStream(file);
             Workbook workbook = WorkbookFactory.create(stream)) {

            StringBuilder markdown = new StringBuilder();
            int numberOfSheets = workbook.getNumberOfSheets();

            for (int i = 0; i < numberOfSheets; i++) {
                Sheet sheet = workbook.getSheetAt(i);
                if (isSheetEmpty(sheet)) {
                    continue;
                }

                if (markdown.length() > 0) {
                    markdown.append("\n\n");
                }

                markdown.append("### ").append(sheet.getSheetName()).append("\n\n");
                appendSheetAsTable(markdown, sheet);
            }

            log.info("Excel file converted successfully: {}", filePath);
            return markdown.toString();
        } catch (Exception e) {
            log.error("Error converting Excel file to Markdown", e);
            throw new IOException("Failed to convert Excel file to Markdown", e);
        }
    }

    private boolean isSheetEmpty(Sheet sheet) {
        for (int i = sheet.getFirstRowNum(); i <= sheet.getLastRowNum(); i++) {
            Row row = sheet.getRow(i);
            if (row != null && !isRowEmpty(row)) {
                return false;
            }
        }
        return true;
    }

    private boolean isRowEmpty(Row row) {
        for (int i = row.getFirstCellNum(); i < row.getLastCellNum(); i++) {
            Cell cell = row.getCell(i);
            if (cell != null && cell.getCellType() != CellType.BLANK) {
                String value = getCellValue(cell);
                if (value != null && !value.trim().isEmpty()) {
                    return false;
                }
            }
        }
        return true;
    }

    private void appendSheetAsTable(StringBuilder markdown, Sheet sheet) {
        Set<String> mergedCellKeys = buildMergedCellKeys(sheet);
        Map<String, String> mergedCellValues = buildMergedCellValues(sheet);

        int maxCols = getMaxColumns(sheet);
        if (maxCols == 0) {
            return;
        }

        boolean headerWritten = false;
        for (int i = sheet.getFirstRowNum(); i <= sheet.getLastRowNum(); i++) {
            Row row = sheet.getRow(i);
            if (row == null || isRowEmpty(row)) {
                continue;
            }

            markdown.append("|");
            for (int col = 0; col < maxCols; col++) {
                String key = i + "," + col;
                String value;
                if (mergedCellKeys.contains(key)) {
                    value = "";
                } else if (mergedCellValues.containsKey(key)) {
                    value = mergedCellValues.get(key);
                } else {
                    Cell cell = row.getCell(col);
                    value = getCellValue(cell);
                }
                markdown.append(" ").append(escapeMarkdown(value != null ? value : "")).append(" |");
            }
            markdown.append("\n");

            if (!headerWritten) {
                markdown.append("|");
                for (int col = 0; col < maxCols; col++) {
                    markdown.append(" --- |");
                }
                markdown.append("\n");
                headerWritten = true;
            }
        }
    }

    private Set<String> buildMergedCellKeys(Sheet sheet) {
        Set<String> keys = new HashSet<>();
        for (int i = 0; i < sheet.getNumMergedRegions(); i++) {
            CellRangeAddress range = sheet.getMergedRegion(i);
            for (int row = range.getFirstRow(); row <= range.getLastRow(); row++) {
                for (int col = range.getFirstColumn(); col <= range.getLastColumn(); col++) {
                    if (row != range.getFirstRow() || col != range.getFirstColumn()) {
                        keys.add(row + "," + col);
                    }
                }
            }
        }
        return keys;
    }

    private Map<String, String> buildMergedCellValues(Sheet sheet) {
        Map<String, String> values = new HashMap<>();
        for (int i = 0; i < sheet.getNumMergedRegions(); i++) {
            CellRangeAddress range = sheet.getMergedRegion(i);
            Row row = sheet.getRow(range.getFirstRow());
            if (row != null) {
                Cell cell = row.getCell(range.getFirstColumn());
                String value = getCellValue(cell);
                values.put(range.getFirstRow() + "," + range.getFirstColumn(), value != null ? value : "");
            }
        }
        return values;
    }

    private int getMaxColumns(Sheet sheet) {
        int maxCols = 0;
        for (int i = sheet.getFirstRowNum(); i <= sheet.getLastRowNum(); i++) {
            Row row = sheet.getRow(i);
            if (row != null) {
                int lastCell = row.getLastCellNum();
                if (lastCell > maxCols) {
                    maxCols = lastCell;
                }
            }
        }
        return maxCols;
    }

    private String getCellValue(Cell cell) {
        if (cell == null) {
            return "";
        }

        switch (cell.getCellType()) {
            case STRING:
                return cell.getStringCellValue();
            case NUMERIC:
                if (DateUtil.isCellDateFormatted(cell)) {
                    Date date = cell.getDateCellValue();
                    if (date != null) {
                        return new SimpleDateFormat(DATE_FORMAT).format(date);
                    }
                    return "";
                }
                double numericValue = cell.getNumericCellValue();
                if (numericValue == Math.floor(numericValue) && !Double.isInfinite(numericValue)) {
                    return String.valueOf((long) numericValue);
                }
                return String.valueOf(numericValue);
            case BOOLEAN:
                return String.valueOf(cell.getBooleanCellValue());
            case FORMULA:
                return getFormulaCellValue(cell);
            case BLANK:
                return "";
            default:
                return "";
        }
    }

    private String getFormulaCellValue(Cell cell) {
        try {
            CellType cachedType = cell.getCachedFormulaResultType();
            switch (cachedType) {
                case STRING:
                    return cell.getStringCellValue();
                case NUMERIC:
                    double numericValue = cell.getNumericCellValue();
                    if (numericValue == Math.floor(numericValue) && !Double.isInfinite(numericValue)) {
                        return String.valueOf((long) numericValue);
                    }
                    return String.valueOf(numericValue);
                case BOOLEAN:
                    return String.valueOf(cell.getBooleanCellValue());
                default:
                    return cell.getCellFormula();
            }
        } catch (Exception e) {
            log.warn("Failed to evaluate formula cell, returning formula text");
            return cell.getCellFormula();
        }
    }

    private String escapeMarkdown(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("|", "\\|")
                    .replace("\n", " ")
                    .replace("\r", "");
    }
}
