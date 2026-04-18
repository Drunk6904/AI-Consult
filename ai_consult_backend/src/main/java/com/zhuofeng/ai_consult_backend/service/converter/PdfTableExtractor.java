package com.zhuofeng.ai_consult_backend.service.converter;

import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.pdfbox.text.TextPosition;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

@Slf4j
public class PdfTableExtractor {

    private static final float Y_TOLERANCE = 3.0f;
    private static final float X_GAP_THRESHOLD = 10.0f;
    private static final int MIN_TABLE_ROWS = 2;
    private static final float COLUMN_X_TOLERANCE = 5.0f;

    public ExtractionResult extractTablesWithText(File pdfFile) throws IOException {
        ExtractionResult result = new ExtractionResult();

        try (PDDocument document = PDDocument.load(pdfFile)) {
            if (document.getNumberOfPages() == 0) {
                return result;
            }

            for (int pageIndex = 0; pageIndex < document.getNumberOfPages(); pageIndex++) {
                TableDetectingStripper stripper = new TableDetectingStripper();
                stripper.setStartPage(pageIndex + 1);
                stripper.setEndPage(pageIndex + 1);
                stripper.getText(document);

                List<TextBlock> blocks = stripper.getTextBlocks();
                if (blocks.isEmpty()) {
                    continue;
                }

                List<TextBlock> sortedBlocks = new ArrayList<>(blocks);
                sortedBlocks.sort(Comparator.comparingDouble(TextBlock::getY).thenComparingDouble(TextBlock::getX));

                List<RowGroup> rows = groupIntoRows(sortedBlocks);
                List<TableRegion> tables = detectTables(rows);
                List<ContentSegment> segments = buildContentSegments(sortedBlocks, rows, tables);

                for (ContentSegment segment : segments) {
                    if (segment.isTable) {
                        result.appendTable(segment.content);
                    } else {
                        result.appendText(segment.content);
                    }
                }
            }
        } catch (IOException e) {
            log.error("Error extracting tables from PDF: {}", pdfFile.getName(), e);
            throw e;
        }

        return result;
    }

    private List<RowGroup> groupIntoRows(List<TextBlock> blocks) {
        List<RowGroup> rows = new ArrayList<>();
        if (blocks.isEmpty()) {
            return rows;
        }

        List<TextBlock> sorted = new ArrayList<>(blocks);
        sorted.sort(Comparator.comparingDouble(TextBlock::getY).thenComparingDouble(TextBlock::getX));

        RowGroup currentRow = new RowGroup(sorted.get(0).y);
        currentRow.blocks.add(sorted.get(0));

        for (int i = 1; i < sorted.size(); i++) {
            TextBlock block = sorted.get(i);
            if (Math.abs(block.y - currentRow.centerY) <= Y_TOLERANCE) {
                currentRow.blocks.add(block);
                float sum = 0;
                for (TextBlock b : currentRow.blocks) {
                    sum += b.y;
                }
                currentRow.centerY = sum / currentRow.blocks.size();
            } else {
                rows.add(currentRow);
                currentRow = new RowGroup(block.y);
                currentRow.blocks.add(block);
            }
        }
        rows.add(currentRow);

        for (RowGroup row : rows) {
            row.blocks.sort(Comparator.comparingDouble(TextBlock::getX));
        }

        return rows;
    }

    private List<TableRegion> detectTables(List<RowGroup> rows) {
        List<TableRegion> tables = new ArrayList<>();
        if (rows.size() < MIN_TABLE_ROWS) {
            return tables;
        }

        int i = 0;
        while (i < rows.size()) {
            int tableStart = -1;
            int tableEnd = -1;
            int columnCount = -1;

            for (int j = i; j < rows.size(); j++) {
                RowGroup row = rows.get(j);
                int cols = countColumns(row);

                if (cols >= 2) {
                    if (tableStart == -1) {
                        tableStart = j;
                        columnCount = cols;
                    } else if (Math.abs(cols - columnCount) <= 1) {
                        tableEnd = j;
                    } else {
                        break;
                    }
                } else {
                    break;
                }
            }

            if (tableStart != -1 && tableEnd != -1 && (tableEnd - tableStart + 1) >= MIN_TABLE_ROWS) {
                TableRegion table = new TableRegion();
                table.startRowIndex = tableStart;
                table.endRowIndex = tableEnd;
                table.columnCount = columnCount;
                tables.add(table);
                i = tableEnd + 1;
            } else {
                i++;
            }
        }

        return tables;
    }

    private int countColumns(RowGroup row) {
        if (row.blocks.size() <= 1) {
            return row.blocks.size();
        }

        List<TextBlock> sorted = new ArrayList<>(row.blocks);
        sorted.sort(Comparator.comparingDouble(TextBlock::getX));

        int columns = 1;
        for (int i = 1; i < sorted.size(); i++) {
            float prevEnd = sorted.get(i - 1).x + sorted.get(i - 1).width;
            float currStart = sorted.get(i).x;
            if (currStart - prevEnd > X_GAP_THRESHOLD) {
                columns++;
            }
        }

        return columns;
    }

    private List<ContentSegment> buildContentSegments(List<TextBlock> allBlocks, List<RowGroup> rows,
                                                      List<TableRegion> tables) {
        List<ContentSegment> segments = new ArrayList<>();

        if (tables.isEmpty()) {
            StringBuilder sb = new StringBuilder();
            for (RowGroup row : rows) {
                for (TextBlock block : row.blocks) {
                    sb.append(block.text);
                }
                sb.append("\n");
            }
            if (!sb.isEmpty()) {
                segments.add(new ContentSegment(sb.toString().trim(), false));
            }
            return segments;
        }

        int currentRowIndex = 0;
        for (TableRegion table : tables) {
            if (currentRowIndex < table.startRowIndex) {
                StringBuilder sb = new StringBuilder();
                for (int r = currentRowIndex; r < table.startRowIndex; r++) {
                    for (TextBlock block : rows.get(r).blocks) {
                        sb.append(block.text);
                    }
                    sb.append("\n");
                }
                String text = sb.toString().trim();
                if (!text.isEmpty()) {
                    segments.add(new ContentSegment(text, false));
                }
            }

            String markdownTable = buildMarkdownTable(rows, table);
            segments.add(new ContentSegment(markdownTable, true));

            currentRowIndex = table.endRowIndex + 1;
        }

        if (currentRowIndex < rows.size()) {
            StringBuilder sb = new StringBuilder();
            for (int r = currentRowIndex; r < rows.size(); r++) {
                for (TextBlock block : rows.get(r).blocks) {
                    sb.append(block.text);
                }
                sb.append("\n");
            }
            String text = sb.toString().trim();
            if (!text.isEmpty()) {
                segments.add(new ContentSegment(text, false));
            }
        }

        return segments;
    }

    private String buildMarkdownTable(List<RowGroup> rows, TableRegion table) {
        List<RowGroup> tableRows = rows.subList(table.startRowIndex, table.endRowIndex + 1);
        List<List<String>> columnBoundaries = determineColumnBoundaries(tableRows, table.columnCount);

        StringBuilder sb = new StringBuilder();

        for (int rowIdx = 0; rowIdx < tableRows.size(); rowIdx++) {
            RowGroup row = tableRows.get(rowIdx);
            List<String> cells = splitRowIntoCells(row, columnBoundaries);

            sb.append("| ");
            for (String cell : cells) {
                sb.append(cell.trim().replace("|", "\\|")).append(" | ");
            }
            sb.append("\n");

            if (rowIdx == 0) {
                sb.append("| ");
                for (int c = 0; c < cells.size(); c++) {
                    sb.append("--- | ");
                }
                sb.append("\n");
            }
        }

        return sb.toString().trim();
    }

    private List<List<String>> determineColumnBoundaries(List<RowGroup> tableRows, int columnCount) {
        List<Float> allXPositions = new ArrayList<>();
        for (RowGroup row : tableRows) {
            for (TextBlock block : row.blocks) {
                allXPositions.add(block.x);
            }
        }

        Collections.sort(allXPositions);

        List<List<Float>> clusters = new ArrayList<>();
        List<Float> currentCluster = new ArrayList<>();
        currentCluster.add(allXPositions.get(0));

        for (int i = 1; i < allXPositions.size(); i++) {
            if (allXPositions.get(i) - currentCluster.get(currentCluster.size() - 1) < COLUMN_X_TOLERANCE) {
                currentCluster.add(allXPositions.get(i));
            } else {
                clusters.add(currentCluster);
                currentCluster = new ArrayList<>();
                currentCluster.add(allXPositions.get(i));
            }
        }
        clusters.add(currentCluster);

        if (clusters.size() < columnCount) {
            while (clusters.size() < columnCount) {
                List<Float> lastCluster = clusters.get(clusters.size() - 1);
                float avg = (float) lastCluster.stream().mapToDouble(Float::doubleValue).average().orElse(0);
                List<Float> newCluster = new ArrayList<>();
                newCluster.add(avg + 100);
                clusters.add(newCluster);
            }
        }

        List<List<String>> boundaries = new ArrayList<>();
        for (int i = 0; i < clusters.size(); i++) {
            float start = (float) clusters.get(i).stream().mapToDouble(Float::doubleValue).average().orElse(0);
            float end;
            if (i + 1 < clusters.size()) {
                end = (float) clusters.get(i + 1).stream().mapToDouble(Float::doubleValue).average().orElse(start + 100);
            } else {
                end = Float.MAX_VALUE;
            }
            List<String> boundary = new ArrayList<>();
            boundary.add(String.valueOf(start));
            boundary.add(String.valueOf(end));
            boundaries.add(boundary);
        }

        return boundaries;
    }

    private List<String> splitRowIntoCells(RowGroup row, List<List<String>> columnBoundaries) {
        List<String> cells = new ArrayList<>();
        for (int i = 0; i < columnBoundaries.size(); i++) {
            cells.add("");
        }

        for (TextBlock block : row.blocks) {
            float blockCenter = block.x + block.width / 2;
            int bestCol = 0;
            float minDist = Float.MAX_VALUE;

            for (int col = 0; col < columnBoundaries.size(); col++) {
                float colStart = Float.parseFloat(columnBoundaries.get(col).get(0));
                float colEnd = Float.parseFloat(columnBoundaries.get(col).get(1));
                float colCenter = (colStart + Math.min(colEnd, blockCenter + 500)) / 2;
                float dist = Math.abs(blockCenter - colCenter);

                if (blockCenter >= colStart - COLUMN_X_TOLERANCE && blockCenter < colEnd + COLUMN_X_TOLERANCE) {
                    if (dist < minDist) {
                        minDist = dist;
                        bestCol = col;
                    }
                }
            }

            String current = cells.get(bestCol);
            if (!current.isEmpty() && !current.endsWith(" ")) {
                cells.set(bestCol, current + " " + block.text);
            } else {
                cells.set(bestCol, current + block.text);
            }
        }

        return cells;
    }

    static class TextBlock {
        final String text;
        final float x;
        final float y;
        final float width;
        final float height;

        TextBlock(String text, float x, float y, float width, float height) {
            this.text = text;
            this.x = x;
            this.y = y;
            this.width = width;
            this.height = height;
        }

        float getX() { return x; }
        float getY() { return y; }
    }

    static class RowGroup {
        float centerY;
        final List<TextBlock> blocks = new ArrayList<>();

        RowGroup(float centerY) {
            this.centerY = centerY;
        }
    }

    static class TableRegion {
        int startRowIndex;
        int endRowIndex;
        int columnCount;
    }

    static class ContentSegment {
        final String content;
        final boolean isTable;

        ContentSegment(String content, boolean isTable) {
            this.content = content;
            this.isTable = isTable;
        }
    }

    public static class ExtractionResult {
        private final StringBuilder textContent = new StringBuilder();
        private final StringBuilder tableContent = new StringBuilder();
        private final StringBuilder allContent = new StringBuilder();

        void appendText(String text) {
            if (!text.isEmpty()) {
                if (textContent.length() > 0) {
                    textContent.append("\n\n");
                }
                textContent.append(text);
                if (allContent.length() > 0) {
                    allContent.append("\n\n");
                }
                allContent.append(text);
            }
        }

        void appendTable(String markdownTable) {
            if (!markdownTable.isEmpty()) {
                if (tableContent.length() > 0) {
                    tableContent.append("\n\n");
                }
                tableContent.append(markdownTable);
                if (allContent.length() > 0) {
                    allContent.append("\n\n");
                }
                allContent.append(markdownTable);
            }
        }

        public String getTextContent() {
            return textContent.toString();
        }

        public String getTableContent() {
            return tableContent.toString();
        }

        public String getFullContent() {
            return allContent.toString();
        }
    }

    static class TableDetectingStripper extends PDFTextStripper {
        private final List<TextBlock> textBlocks = new ArrayList<>();

        TableDetectingStripper() throws IOException {
            super();
        }

        @Override
        protected void writeString(String text, List<TextPosition> textPositions) throws IOException {
            if (textPositions == null || textPositions.isEmpty()) {
                return;
            }

            float minX = Float.MAX_VALUE;
            float minY = Float.MAX_VALUE;
            float maxX = Float.MIN_VALUE;
            float maxY = Float.MIN_VALUE;

            for (TextPosition pos : textPositions) {
                if (pos.getX() < minX) minX = pos.getX();
                if (pos.getY() < minY) minY = pos.getY();
                if (pos.getX() + pos.getWidth() > maxX) maxX = pos.getX() + pos.getWidth();
                if (pos.getY() + pos.getHeight() > maxY) maxY = pos.getY() + pos.getHeight();
            }

            float width = maxX - minX;
            float height = maxY - minY;

            textBlocks.add(new TextBlock(text.trim(), minX, minY, width, height));
        }

        List<TextBlock> getTextBlocks() {
            return textBlocks;
        }
    }
}
