package com.zhuofeng.ai_consult_backend.service.workflow;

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
public class TableDataCleanerService {

    private static final String DATE_FORMAT = "yyyy-MM-dd";

    public Map<String, Object> cleanExcelData(String filePath) throws IOException {
        log.info("开始清洗 Excel 表格数据: {}", filePath);

        File file = new File(filePath);
        if (!file.exists()) {
            throw new IOException("File not found: " + filePath);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        int segmentIndex = 1;

        try (InputStream stream = new FileInputStream(file);
             Workbook workbook = WorkbookFactory.create(stream)) {

            int numberOfSheets = workbook.getNumberOfSheets();

            for (int sheetIdx = 0; sheetIdx < numberOfSheets; sheetIdx++) {
                Sheet sheet = workbook.getSheetAt(sheetIdx);
                String sheetName = sheet.getSheetName();

                if (isSheetEmpty(sheet)) {
                    continue;
                }

                log.info("处理 Sheet: {}", sheetName);

                Set<String> mergedCellKeys = buildMergedCellKeys(sheet);
                Map<String, String> mergedCellValues = buildMergedCellValues(sheet);

                int maxCols = getMaxColumns(sheet);
                if (maxCols == 0) {
                    continue;
                }

                List<String> headers = new ArrayList<>();
                boolean headerProcessed = false;

                for (int rowIdx = sheet.getFirstRowNum(); rowIdx <= sheet.getLastRowNum(); rowIdx++) {
                    Row row = sheet.getRow(rowIdx);
                    if (row == null || isRowEmpty(row)) {
                        continue;
                    }

                    if (!headerProcessed) {
                        for (int col = 0; col < maxCols; col++) {
                            String key = rowIdx + "," + col;
                            String value;
                            if (mergedCellKeys.contains(key)) {
                                value = "";
                            } else if (mergedCellValues.containsKey(key)) {
                                value = mergedCellValues.get(key);
                            } else {
                                Cell cell = row.getCell(col);
                                value = getCellValue(cell);
                            }
                            headers.add(value != null ? value.trim() : "");
                        }
                        
                        for (int col = 0; col < headers.size(); col++) {
                            String header = headers.get(col);
                            if (header == null || header.isEmpty()) {
                                headers.set(col, "列" + (col + 1));
                            }
                        }
                        
                        headerProcessed = true;
                        continue;
                    }

                    List<String> textParts = new ArrayList<>();
                    List<String> tags = new ArrayList<>();

                    tags.add(sheetName);

                    for (int col = 0; col < maxCols; col++) {
                        String key = rowIdx + "," + col;
                        String value;
                        if (mergedCellKeys.contains(key)) {
                            value = "";
                        } else if (mergedCellValues.containsKey(key)) {
                            value = mergedCellValues.get(key);
                        } else {
                            Cell cell = row.getCell(col);
                            value = getCellValue(cell);
                        }

                        String header = col < headers.size() ? headers.get(col) : "列" + (col + 1);
                        String cleanValue = value != null ? value.trim() : "";

                        if (!cleanValue.isEmpty()) {
                            textParts.add(header + ": " + cleanValue);
                            tags.add(header + ":" + cleanValue);
                        }
                    }

                    if (!textParts.isEmpty()) {
                        String text = String.join(", ", textParts);

                        Map<String, Object> segment = new LinkedHashMap<>();
                        segment.put("text", text);
                        segment.put("tags", tags);

                        String segmentKey = "segment_" + String.format("%02d", segmentIndex++);
                        result.put(segmentKey, segment);
                    }
                }
            }

            log.info("Excel 表格数据清洗完成，共生成 {} 个分段", result.size());
            return result;

        } catch (Exception e) {
            log.error("Excel 表格数据清洗失败", e);
            throw new IOException("Failed to clean Excel data", e);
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
}
