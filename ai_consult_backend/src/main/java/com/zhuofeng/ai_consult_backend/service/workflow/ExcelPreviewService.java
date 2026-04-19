package com.zhuofeng.ai_consult_backend.service.workflow;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.zhuofeng.ai_consult_backend.model.DocumentProcessTask;
import com.zhuofeng.ai_consult_backend.repository.DocumentProcessTaskRepository;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellRangeAddress;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.*;

@Slf4j
@Service
public class ExcelPreviewService {

    private static final String DATE_FORMAT = "yyyy-MM-dd";
    private final DocumentProcessTaskRepository taskRepository;
    private final ObjectMapper objectMapper;

    @Autowired
    public ExcelPreviewService(DocumentProcessTaskRepository taskRepository, ObjectMapper objectMapper) {
        this.taskRepository = taskRepository;
        this.objectMapper = objectMapper;
    }

    public Map<String, Object> getExcelPreview(String taskId) throws IOException {
        log.info("获取Excel预览数据，任务ID: {}", taskId);

        DocumentProcessTask task = taskRepository.findByTaskId(taskId)
                .orElseThrow(() -> new IOException("Task not found: " + taskId));

        String filePath = task.getFilePath();
        if (filePath == null || !filePath.toLowerCase().matches(".*\\.(xlsx?|xls)$")) {
            throw new IOException("File is not an Excel file: " + filePath);
        }

        File file = new File(filePath);
        if (!file.exists()) {
            throw new IOException("File not found: " + filePath);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("taskId", taskId);
        result.put("fileName", task.getFileName());

        try (FileInputStream stream = new FileInputStream(file);
             Workbook workbook = WorkbookFactory.create(stream)) {

            int numberOfSheets = workbook.getNumberOfSheets();
            List<Map<String, Object>> sheets = new ArrayList<>();

            for (int sheetIdx = 0; sheetIdx < numberOfSheets; sheetIdx++) {
                Sheet sheet = workbook.getSheetAt(sheetIdx);
                String sheetName = sheet.getSheetName();

                Map<String, Object> sheetData = new LinkedHashMap<>();
                sheetData.put("sheetIndex", sheetIdx);
                sheetData.put("sheetName", sheetName);

                List<Map<String, Object>> mergedRegions = getMergedRegions(sheet);
                sheetData.put("mergedRegions", mergedRegions);

                List<List<Map<String, Object>>> rows = extractSheetData(sheet);
                sheetData.put("rows", rows);
                sheetData.put("rowCount", rows.size());

                if (!rows.isEmpty()) {
                    sheetData.put("columnCount", rows.get(0).size());
                } else {
                    sheetData.put("columnCount", 0);
                }

                sheets.add(sheetData);
            }

            result.put("sheets", sheets);
            result.put("sheetCount", numberOfSheets);

            if (task.getTableConfig() != null && !task.getTableConfig().isEmpty()) {
                result.put("tableConfig", objectMapper.readValue(task.getTableConfig(), Map.class));
            }

            log.info("Excel预览数据获取完成，共 {} 个Sheet", numberOfSheets);
            return result;
        }
    }

    public void saveTableConfig(String taskId, Map<String, Object> config) throws IOException {
        log.info("保存表格配置，任务ID: {}", taskId);

        DocumentProcessTask task = taskRepository.findByTaskId(taskId)
                .orElseThrow(() -> new IOException("Task not found: " + taskId));

        String configJson = objectMapper.writeValueAsString(config);
        task.setTableConfig(configJson);
        taskRepository.save(task);

        log.info("表格配置保存成功，任务ID: {}", taskId);
    }

    public Map<String, Object> getTableConfig(String taskId) throws IOException {
        DocumentProcessTask task = taskRepository.findByTaskId(taskId)
                .orElseThrow(() -> new IOException("Task not found: " + taskId));

        if (task.getTableConfig() == null || task.getTableConfig().isEmpty()) {
            return null;
        }

        return objectMapper.readValue(task.getTableConfig(), Map.class);
    }

    private List<Map<String, Object>> getMergedRegions(Sheet sheet) {
        List<Map<String, Object>> regions = new ArrayList<>();
        for (int i = 0; i < sheet.getNumMergedRegions(); i++) {
            CellRangeAddress range = sheet.getMergedRegion(i);
            Map<String, Object> region = new HashMap<>();
            region.put("startRow", range.getFirstRow());
            region.put("endRow", range.getLastRow());
            region.put("startCol", range.getFirstColumn());
            region.put("endCol", range.getLastColumn());
            regions.add(region);
        }
        return regions;
    }

    private List<List<Map<String, Object>>> extractSheetData(Sheet sheet) {
        List<List<Map<String, Object>>> rows = new ArrayList<>();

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

        for (int rowIdx = sheet.getFirstRowNum(); rowIdx <= sheet.getLastRowNum(); rowIdx++) {
            Row row = sheet.getRow(rowIdx);
            List<Map<String, Object>> rowData = new ArrayList<>();

            for (int col = 0; col < maxCols; col++) {
                Map<String, Object> cellData = new HashMap<>();
                cellData.put("row", rowIdx);
                cellData.put("col", col);

                if (row == null) {
                    cellData.put("value", "");
                    cellData.put("type", "blank");
                } else {
                    Cell cell = row.getCell(col);
                    if (cell == null) {
                        cellData.put("value", "");
                        cellData.put("type", "blank");
                    } else {
                        cellData.put("value", getCellValue(cell));
                        cellData.put("type", getCellTypeName(cell.getCellType()));
                    }
                }

                rowData.add(cellData);
            }

            rows.add(rowData);
        }

        return rows;
    }

    private String getCellTypeName(CellType type) {
        switch (type) {
            case STRING: return "string";
            case NUMERIC: return "numeric";
            case BOOLEAN: return "boolean";
            case FORMULA: return "formula";
            case BLANK: return "blank";
            default: return "unknown";
        }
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
            return cell.getCellFormula();
        }
    }
}
