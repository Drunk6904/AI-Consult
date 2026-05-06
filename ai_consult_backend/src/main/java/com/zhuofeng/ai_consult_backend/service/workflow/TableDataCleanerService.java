package com.zhuofeng.ai_consult_backend.service.workflow;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zhuofeng.ai_consult_backend.service.llm.LLMClient;
import com.zhuofeng.ai_consult_backend.service.llm.LLMClientFactory;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellRangeAddress;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Slf4j
@Service
public class TableDataCleanerService {

    private static final String DATE_FORMAT = "yyyy-MM-dd";
    private static final int MAX_ROWS_FOR_LLM_ANALYSIS = 5;
    private static final int MAX_DATA_ROWS_FOR_LLM_INFERENCE = 10;

    private final LLMClientFactory llmClientFactory;
    private final ObjectMapper objectMapper;

    @Autowired
    public TableDataCleanerService(LLMClientFactory llmClientFactory) {
        this.llmClientFactory = llmClientFactory;
        this.objectMapper = new ObjectMapper();
    }

    public Map<String, Object> cleanExcelData(String filePath) throws IOException {
        return cleanExcelData(filePath, null);
    }

    public Map<String, Object> cleanExcelData(String filePath, String tableConfigJson) throws IOException {
        log.info("开始清洗 Excel 表格数据: {}, 配置: {}", filePath, tableConfigJson != null ? "有配置" : "无配置");

        Map<String, Object> tableConfig = null;
        if (tableConfigJson != null && !tableConfigJson.isEmpty()) {
            try {
                tableConfig = objectMapper.readValue(tableConfigJson, Map.class);
                log.info("解析表格配置成功");
            } catch (Exception e) {
                log.warn("解析表格配置失败，使用默认逻辑: {}", e.getMessage());
            }
        }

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

                List<List<String>> allRows = extractAllRows(sheet, mergedCellKeys, mergedCellValues, maxCols);
                int[] originalRowIndices = getOriginalRowIndices(sheet);

                if (allRows.isEmpty()) {
                    continue;
                }

                log.info("提取到 {} 行数据，原始行号映射: {}", allRows.size(), Arrays.toString(originalRowIndices));

                Map<String, Object> sheetConfig = getSheetConfig(tableConfig, sheetIdx);

                if (sheetConfig != null && hasSubTables(sheetConfig)) {
                    log.info("使用子表格配置处理 Sheet: {}", sheetName);
                    segmentIndex = processSubTables(allRows, originalRowIndices, sheetName, sheetConfig, result, segmentIndex, maxCols);
                } else {
                    log.info("无子表格配置，使用自动检测处理 Sheet: {}", sheetName);
                    segmentIndex = processAutoDetect(allRows, sheetName, result, segmentIndex, maxCols);
                }
            }

            log.info("Excel 表格数据清洗完成，共生成 {} 个分段", result.size());
            return result;

        } catch (Exception e) {
            log.error("Excel 表格数据清洗失败", e);
            throw new IOException("Failed to clean Excel data", e);
        }
    }

    private int processSubTables(List<List<String>> allRows, int[] originalRowIndices, String sheetName,
            Map<String, Object> sheetConfig, Map<String, Object> result, int segmentIndex, int maxCols) {

        List<Map<String, Object>> subTables = getSubTables(sheetConfig);
        if (subTables == null || subTables.isEmpty()) {
            return segmentIndex;
        }

        for (Map<String, Object> subTable : subTables) {
            String subTableName = getStringConfig(subTable, "name", "未命名表格");
            int configStartRow = getIntConfig(subTable, "startRow", 0);
            int configEndRow = getIntConfig(subTable, "endRow", allRows.size() - 1);
            int configHeaderRowIndex = getIntConfig(subTable, "headerRowIndex", configStartRow);
            int configDataStartRow = getIntConfig(subTable, "dataStartRow", configHeaderRowIndex + 1);
            Integer categoryColumn = getIntegerConfig(subTable, "categoryColumn");

            int startRow = findRowIndex(originalRowIndices, configStartRow);
            int endRow = (configEndRow == -1) ? allRows.size() - 1 : findRowIndex(originalRowIndices, configEndRow);
            int headerRowIndex = findRowIndex(originalRowIndices, configHeaderRowIndex);
            int dataStartRow = findRowIndex(originalRowIndices, configDataStartRow);

            log.info("子表格配置 - 原始行号: startRow={}, endRow={}, headerRow={}, dataStartRow={}", 
                    configStartRow, configEndRow, configHeaderRowIndex, configDataStartRow);
            log.info("转换后索引 - startRow={}, endRow={}, headerRow={}, dataStartRow={}", 
                    startRow, endRow, headerRowIndex, dataStartRow);

            if (endRow == -1 || endRow >= allRows.size()) {
                endRow = allRows.size() - 1;
            }

            log.info("处理子表格: {}, 行范围: {}-{}, 表头行: {}, 归属列: {}", 
                    subTableName, startRow, endRow, headerRowIndex, categoryColumn);

            List<String> headers = new ArrayList<>();
            if (headerRowIndex < allRows.size()) {
                headers = new ArrayList<>(allRows.get(headerRowIndex));
            }
            log.info("原始表头行数据: {}", headers);

            List<Map<String, Object>> columnsConfig = getColumnsConfig(subTable);
            log.info("列配置数量: {}", columnsConfig != null ? columnsConfig.size() : 0);
            
            if (columnsConfig != null && !columnsConfig.isEmpty()) {
                for (Map<String, Object> colConfig : columnsConfig) {
                    int colIndex = getIntConfig(colConfig, "index", -1);
                    String customName = getStringConfig(colConfig, "customName", "");
                    String originalName = getStringConfig(colConfig, "originalName", "");
                    boolean included = getBooleanConfig(colConfig, "included", true);
                    log.info("列配置 - index: {}, originalName: '{}', customName: '{}', included: {}", 
                            colIndex, originalName, customName, included);
                    
                    if (colIndex >= 0 && colIndex < headers.size()) {
                        if (!customName.isEmpty()) {
                            log.info("将列 {} 的表头从 '{}' 改为 '{}'", colIndex, headers.get(colIndex), customName);
                            headers.set(colIndex, customName);
                        }
                    } else {
                        log.warn("列索引 {} 超出范围 (0-{})", colIndex, headers.size() - 1);
                    }
                }
            }
            log.info("最终表头: {}", headers);

            for (int i = 0; i < headers.size(); i++) {
                String header = headers.get(i);
                if (header == null || header.trim().isEmpty()) {
                    headers.set(i, "列" + (i + 1));
                }
            }

            Set<Integer> excludedColumns = new HashSet<>();
            if (columnsConfig != null) {
                for (Map<String, Object> colConfig : columnsConfig) {
                    int colIndex = getIntConfig(colConfig, "index", -1);
                    boolean included = getBooleanConfig(colConfig, "included", true);
                    if (colIndex >= 0 && !included) {
                        excludedColumns.add(colIndex);
                    }
                }
            }
            log.debug("排除的列: {}", excludedColumns);

            int processedRows = 0;
            for (int rowIdx = dataStartRow; rowIdx <= endRow && rowIdx < allRows.size(); rowIdx++) {
                List<String> row = allRows.get(rowIdx);

                List<String> textParts = new ArrayList<>();
                List<String> tags = new ArrayList<>();

                tags.add(sheetName);
                tags.add(subTableName);

                String categoryValue = null;
                if (categoryColumn != null && categoryColumn < row.size()) {
                    categoryValue = row.get(categoryColumn);
                    if (categoryValue != null && !categoryValue.trim().isEmpty()) {
                        tags.add(categoryValue);
                    }
                }

                for (int col = 0; col < maxCols; col++) {
                    if (excludedColumns.contains(col)) {
                        continue;
                    }

                    String value = col < row.size() ? row.get(col) : "";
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
                    processedRows++;
                }
            }
            log.info("子表格 {} 处理完成，共生成 {} 条数据", subTableName, processedRows);
        }

        return segmentIndex;
    }

    private int processAutoDetect(List<List<String>> allRows, String sheetName,
            Map<String, Object> result, int segmentIndex, int maxCols) {

        int headerRowIndex = detectHeaderRowIndex(allRows, sheetName);
        log.info("自动检测到表头行索引: {}", headerRowIndex);

        List<String> headers = new ArrayList<>();
        if (headerRowIndex < allRows.size()) {
            headers = new ArrayList<>(allRows.get(headerRowIndex));
        }

        boolean hasPlaceholderHeaders = headers.stream()
                .anyMatch(h -> h != null && h.startsWith("列") && h.matches("列\\d+"));

        if (hasPlaceholderHeaders) {
            List<List<String>> dataRows = allRows.subList(
                    Math.min(headerRowIndex + 1, allRows.size()),
                    allRows.size());
            headers = inferColumnNamesWithLLM(headers, dataRows, sheetName);
            log.info("LLM推断后的表头: {}", headers);
        }

        for (int i = 0; i < headers.size(); i++) {
            String header = headers.get(i);
            if (header == null || header.trim().isEmpty()) {
                headers.set(i, "列" + (i + 1));
            }
        }

        for (int rowIdx = headerRowIndex + 1; rowIdx < allRows.size(); rowIdx++) {
            List<String> row = allRows.get(rowIdx);

            List<String> textParts = new ArrayList<>();
            List<String> tags = new ArrayList<>();

            tags.add(sheetName);

            for (int col = 0; col < maxCols; col++) {
                String value = col < row.size() ? row.get(col) : "";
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

        return segmentIndex;
    }

    private List<List<String>> extractAllRows(Sheet sheet, Set<String> mergedCellKeys,
            Map<String, String> mergedCellValues, int maxCols) {
        List<List<String>> rows = new ArrayList<>();

        for (int rowIdx = sheet.getFirstRowNum(); rowIdx <= sheet.getLastRowNum(); rowIdx++) {
            Row row = sheet.getRow(rowIdx);
            if (row == null || isRowEmpty(row)) {
                continue;
            }

            List<String> rowData = new ArrayList<>();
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
                rowData.add(value != null ? value.trim() : "");
            }
            rows.add(rowData);
        }

        log.info("提取到 {} 行非空数据", rows.size());
        return rows;
    }

    private int[] getOriginalRowIndices(Sheet sheet) {
        List<Integer> indices = new ArrayList<>();
        for (int rowIdx = sheet.getFirstRowNum(); rowIdx <= sheet.getLastRowNum(); rowIdx++) {
            Row row = sheet.getRow(rowIdx);
            if (row != null && !isRowEmpty(row)) {
                indices.add(rowIdx);
            }
        }
        return indices.stream().mapToInt(Integer::intValue).toArray();
    }

    private int detectHeaderRowIndex(List<List<String>> allRows, String sheetName) {
        if (allRows.isEmpty()) {
            return 0;
        }

        try {
            LLMClient llmClient = llmClientFactory.getCurrentLLMClient();

            int rowsToAnalyze = Math.min(MAX_ROWS_FOR_LLM_ANALYSIS, allRows.size());
            StringBuilder rowsData = new StringBuilder();
            for (int i = 0; i < rowsToAnalyze; i++) {
                rowsData.append("第").append(i + 1).append("行: ");
                rowsData.append(String.join(" | ", allRows.get(i)));
                rowsData.append("\n");
            }

            String prompt = buildHeaderDetectionPrompt(rowsData.toString(), sheetName);

            String response = llmClient.chat(prompt).block();
            log.debug("LLM表头检测响应: {}", response);

            if (response != null && !response.isEmpty()) {
                Pattern pattern = Pattern.compile("header_row_index\\s*[:：]?\\s*(\\d+)");
                Matcher matcher = pattern.matcher(response);
                if (matcher.find()) {
                    int index = Integer.parseInt(matcher.group(1));
                    if (index >= 0 && index < allRows.size()) {
                        return index;
                    }
                }
            }
        } catch (Exception e) {
            log.warn("LLM表头检测失败，使用默认逻辑: {}", e.getMessage());
        }

        return detectHeaderRowHeuristically(allRows);
    }

    private String buildHeaderDetectionPrompt(String rowsData, String sheetName) {
        return String.format("""
                你是一个表格数据解析专家。请分析以下表格数据，识别哪一行是真正的表头行。

                表格名称: %s

                表格前几行数据:
                %s

                请注意：
                1. 第一行可能是文档标题或说明文字，不是表头
                2. 表头行通常包含列名，如"类型"、"名称"、"价格"、"参数"等
                3. 表头行的单元格内容通常较短，是名词或短语
                4. 数据行通常包含具体的数值或描述

                请直接返回表头行的索引（从0开始），格式如下：
                header_row_index: X

                只返回这一行，不要返回其他内容。
                """, sheetName, rowsData);
    }

    private int detectHeaderRowHeuristically(List<List<String>> allRows) {
        if (allRows.isEmpty()) {
            return 0;
        }

        for (int i = 0; i < allRows.size(); i++) {
            List<String> row = allRows.get(i);

            boolean looksLikeHeader = true;
            boolean hasNumericContent = false;
            int nonEmptyCount = 0;

            for (String cell : row) {
                if (cell != null && !cell.trim().isEmpty()) {
                    nonEmptyCount++;
                    if (cell.matches(".*\\d+.*")) {
                        hasNumericContent = true;
                    }
                    if (cell.length() > 30) {
                        looksLikeHeader = false;
                    }
                }
            }

            if (looksLikeHeader && !hasNumericContent && nonEmptyCount >= 2) {
                return i;
            }
        }

        return 0;
    }

    private List<String> inferColumnNamesWithLLM(List<String> currentHeaders, List<List<String>> dataRows,
            String sheetName) {
        if (dataRows == null || dataRows.isEmpty()) {
            return currentHeaders;
        }

        List<String> inferredHeaders = new ArrayList<>(currentHeaders);

        try {
            LLMClient llmClient = llmClientFactory.getCurrentLLMClient();

            int rowsToAnalyze = Math.min(MAX_DATA_ROWS_FOR_LLM_INFERENCE, dataRows.size());
            StringBuilder dataSample = new StringBuilder();
            for (int i = 0; i < rowsToAnalyze; i++) {
                dataSample.append("数据行").append(i + 1).append(": ");
                dataSample.append(String.join(" | ", dataRows.get(i)));
                dataSample.append("\n");
            }

            StringBuilder currentHeadersStr = new StringBuilder();
            for (int i = 0; i < currentHeaders.size(); i++) {
                currentHeadersStr.append(i + 1).append(". ").append(currentHeaders.get(i)).append("\n");
            }

            String prompt = buildColumnInferencePrompt(dataSample.toString(), currentHeadersStr.toString(), sheetName);

            String response = llmClient.chat(prompt).block();
            log.debug("LLM列名推断响应: {}", response);

            if (response != null && !response.isEmpty()) {
                inferredHeaders = parseInferredHeaders(response, currentHeaders.size());
            }
        } catch (Exception e) {
            log.warn("LLM列名推断失败，使用原始表头: {}", e.getMessage());
        }

        return inferredHeaders;
    }

    private String buildColumnInferencePrompt(String dataSample, String currentHeaders, String sheetName) {
        return String.format("""
                你是一个表格数据解析专家。请分析以下表格数据，推断每一列的实际列名。

                表格名称: %s

                当前列名（部分可能是占位符如"列1"、"列2"等）:
                %s

                数据样例:
                %s

                请根据数据内容推断每一列的实际列名。注意：
                1. 列名应该简洁明了，通常是名词
                2. 列名应该能准确描述该列数据的含义
                3. 如果当前列名已经是合适的，保持不变
                4. 列名不要包含特殊字符

                请以JSON数组格式返回所有列名，例如：
                ["列名1", "列名2", "列名3", ...]

                只返回JSON数组，不要返回其他内容。
                """, sheetName, currentHeaders, dataSample);
    }

    private List<String> parseInferredHeaders(String response, int expectedSize) {
        List<String> headers = new ArrayList<>();

        try {
            String jsonStr = response.trim();
            int startIdx = jsonStr.indexOf('[');
            int endIdx = jsonStr.lastIndexOf(']');

            if (startIdx != -1 && endIdx != -1 && endIdx > startIdx) {
                jsonStr = jsonStr.substring(startIdx, endIdx + 1);

                JsonNode jsonArray = objectMapper.readTree(jsonStr);
                if (jsonArray.isArray()) {
                    for (JsonNode node : jsonArray) {
                        headers.add(node.asText());
                    }
                }
            }
        } catch (Exception e) {
            log.warn("解析LLM响应失败: {}", e.getMessage());
        }

        while (headers.size() < expectedSize) {
            headers.add("列" + (headers.size() + 1));
        }

        return headers.subList(0, expectedSize);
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

    @SuppressWarnings("unchecked")
    private Map<String, Object> getSheetConfig(Map<String, Object> tableConfig, int sheetIndex) {
        if (tableConfig == null)
            return null;

        Object sheetsObj = tableConfig.get("sheets");
        if (sheetsObj instanceof List) {
            List<Map<String, Object>> sheets = (List<Map<String, Object>>) sheetsObj;
            for (Map<String, Object> sheet : sheets) {
                Object idx = sheet.get("sheetIndex");
                if (idx instanceof Number && ((Number) idx).intValue() == sheetIndex) {
                    return sheet;
                }
            }
        }
        return null;
    }

    @SuppressWarnings("unchecked")
    private boolean hasSubTables(Map<String, Object> sheetConfig) {
        Object subTablesObj = sheetConfig.get("subTables");
        if (subTablesObj instanceof List) {
            List<?> subTables = (List<?>) subTablesObj;
            return !subTables.isEmpty();
        }
        return false;
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> getSubTables(Map<String, Object> sheetConfig) {
        Object subTablesObj = sheetConfig.get("subTables");
        if (subTablesObj instanceof List) {
            return (List<Map<String, Object>>) subTablesObj;
        }
        return null;
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> getColumnsConfig(Map<String, Object> subTable) {
        Object columnsObj = subTable.get("columns");
        if (columnsObj instanceof List) {
            return (List<Map<String, Object>>) columnsObj;
        }
        return null;
    }

    private int getIntConfig(Map<String, Object> config, String key, int defaultValue) {
        Object value = config.get(key);
        if (value instanceof Number) {
            return ((Number) value).intValue();
        }
        return defaultValue;
    }

    private Integer getIntegerConfig(Map<String, Object> config, String key) {
        Object value = config.get(key);
        if (value instanceof Number) {
            return ((Number) value).intValue();
        }
        if (value == null) {
            return null;
        }
        return null;
    }

    private String getStringConfig(Map<String, Object> config, String key, String defaultValue) {
        Object value = config.get(key);
        if (value instanceof String) {
            return (String) value;
        }
        return defaultValue;
    }

    private boolean getBooleanConfig(Map<String, Object> config, String key, boolean defaultValue) {
        Object value = config.get(key);
        if (value instanceof Boolean) {
            return (Boolean) value;
        }
        return defaultValue;
    }

    private int findRowIndex(int[] originalRowIndices, int originalRowNum) {
        for (int i = 0; i < originalRowIndices.length; i++) {
            if (originalRowIndices[i] == originalRowNum) {
                return i;
            }
        }
        for (int i = 0; i < originalRowIndices.length; i++) {
            if (originalRowIndices[i] >= originalRowNum) {
                return i;
            }
        }
        return originalRowIndices.length > 0 ? originalRowIndices.length - 1 : 0;
    }
}
