<template>
  <el-dialog
    v-model="visible"
    title="Excel表格配置"
    width="90%"
    top="5vh"
    :close-on-click-modal="false"
    @close="handleClose"
  >
    <div v-loading="loading" class="excel-config-container">
      <div v-if="excelData" class="excel-preview">
        <div class="sheet-tabs">
          <el-radio-group v-model="currentSheetIndex" size="small">
            <el-radio-button
              v-for="(sheet, index) in excelData.sheets"
              :key="index"
              :label="index"
            >
              {{ sheet.sheetName }}
            </el-radio-button>
          </el-radio-group>
        </div>

        <div v-if="currentSheet" class="sheet-content">
          <div class="table-info">
            <span>行数: {{ currentSheet.rowCount }}</span>
            <span style="margin-left: 20px">列数: {{ currentSheet.columnCount }}</span>
          </div>

          <div class="table-config-section">
            <h4>表格配置</h4>
            <el-form :model="tableConfig" label-width="100px" size="small">
              <el-form-item label="表头行">
                <el-input-number
                  v-model="tableConfig.headerRowIndex"
                  :min="0"
                  :max="Math.max(0, currentSheet.rowCount - 1)"
                  @change="updatePreview"
                />
                <span class="hint">（从0开始计数）</span>
              </el-form-item>
              <el-form-item label="数据起始行">
                <el-input-number
                  v-model="tableConfig.dataStartRow"
                  :min="tableConfig.headerRowIndex + 1"
                  :max="Math.max(tableConfig.headerRowIndex + 1, currentSheet.rowCount - 1)"
                />
              </el-form-item>
              <el-form-item label="数据结束行">
                <el-input-number
                  v-model="tableConfig.dataEndRow"
                  :min="tableConfig.dataStartRow"
                  :max="currentSheet.rowCount - 1"
                />
                <el-button
                  type="primary"
                  link
                  @click="tableConfig.dataEndRow = currentSheet.rowCount - 1"
                >
                  设为最后一行
                </el-button>
              </el-form-item>
            </el-form>
          </div>

          <div class="excel-table-wrapper">
            <table class="excel-table">
              <thead>
                <tr>
                  <th class="row-header">#</th>
                  <th
                    v-for="col in currentSheet.columnCount"
                    :key="col"
                    class="col-header"
                    :class="{
                      'header-col': col - 1 === tableConfig.headerRowIndex,
                      'selected-col': isColumnSelected(col - 1)
                    }"
                  >
                    <div class="header-content">
                      <span>{{ getColumnHeader(col - 1) }}</span>
                      <el-checkbox
                        v-model="selectedColumns[col - 1]"
                        size="small"
                        @change="updateColumnConfig"
                      />
                    </div>
                  </th>
                </tr>
              </thead>
              <tbody>
                <tr
                  v-for="(row, rowIndex) in displayRows"
                  :key="rowIndex"
                  :class="{
                    'header-row': rowIndex === tableConfig.headerRowIndex,
                    'data-row': rowIndex >= tableConfig.dataStartRow && rowIndex <= tableConfig.dataEndRow,
                    'selected-row': rowIndex >= tableConfig.dataStartRow && rowIndex <= tableConfig.dataEndRow
                  }"
                >
                  <td class="row-header">{{ rowIndex }}</td>
                  <td
                    v-for="(cell, colIndex) in row"
                    :key="colIndex"
                    :class="{
                      'header-cell': rowIndex === tableConfig.headerRowIndex,
                      'merged-cell': isMergedCell(rowIndex, colIndex)
                    }"
                    :rowspan="getMergeRowspan(rowIndex, colIndex)"
                    :colspan="getMergeColspan(rowIndex, colIndex)"
                    v-show="shouldShowCell(rowIndex, colIndex)"
                  >
                    <div class="cell-content" :title="cell.value">
                      {{ cell.value || '&nbsp;' }}
                    </div>
                  </td>
                </tr>
              </tbody>
            </table>
          </div>

          <div class="column-config-section">
            <h4>列名配置</h4>
            <el-table :data="columnConfigTable" size="small" border>
              <el-table-column prop="index" label="列序号" width="80" />
              <el-table-column prop="originalName" label="原始列名" />
              <el-table-column label="自定义列名">
                <template #default="{ row }">
                  <el-input
                    v-model="row.customName"
                    placeholder="留空使用原始列名"
                    size="small"
                  />
                </template>
              </el-table-column>
              <el-table-column label="是否包含" width="100">
                <template #default="{ row }">
                  <el-checkbox v-model="row.included" />
                </template>
              </el-table-column>
            </el-table>
          </div>
        </div>
      </div>

      <el-empty v-else-if="!loading" description="暂无数据" />
    </div>

    <template #footer>
      <div class="dialog-footer">
        <el-button @click="handleClose">取消</el-button>
        <el-button type="primary" @click="handleSave" :loading="saving">
          保存配置
        </el-button>
        <el-button type="success" @click="handleSaveAndProcess" :loading="saving">
          保存并开始处理
        </el-button>
      </div>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, computed, watch, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { documentProcessApi } from '@/services/documentProcess'

const props = defineProps({
  modelValue: {
    type: Boolean,
    default: false
  },
  taskId: {
    type: String,
    default: ''
  }
})

const emit = defineEmits(['update:modelValue', 'saved', 'process'])

const visible = computed({
  get: () => props.modelValue,
  set: (val) => emit('update:modelValue', val)
})

const loading = ref(false)
const saving = ref(false)
const excelData = ref(null)
const currentSheetIndex = ref(0)
const selectedColumns = ref({})

const tableConfig = ref({
  headerRowIndex: 0,
  dataStartRow: 1,
  dataEndRow: 0,
  columns: []
})

const currentSheet = computed(() => {
  if (!excelData.value || !excelData.value.sheets) return null
  return excelData.value.sheets[currentSheetIndex.value]
})

const displayRows = computed(() => {
  if (!currentSheet.value || !currentSheet.value.rows) return []
  const maxDisplayRows = 50
  const rows = currentSheet.value.rows
  
  if (rows.length <= maxDisplayRows) {
    return rows
  }
  
  const headerRow = tableConfig.value.headerRowIndex
  const dataStart = tableConfig.value.dataStartRow
  const dataEnd = Math.min(tableConfig.value.dataEndRow, rows.length - 1)
  
  const displayRowsList = []
  
  if (headerRow < rows.length) {
    displayRowsList.push(rows[headerRow])
  }
  
  for (let i = Math.max(dataStart, headerRow + 1); i <= Math.min(dataEnd, dataStart + maxDisplayRows - 2); i++) {
    if (i < rows.length) {
      displayRowsList.push(rows[i])
    }
  }
  
  return displayRowsList
})

const columnConfigTable = computed(() => {
  if (!currentSheet.value || !currentSheet.value.rows) return []
  
  const headerRow = currentSheet.value.rows[tableConfig.value.headerRowIndex]
  if (!headerRow) return []
  
  return headerRow.map((cell, index) => ({
    index: index + 1,
    originalName: cell.value || `列${index + 1}`,
    customName: tableConfig.value.columns[index]?.customName || '',
    included: tableConfig.value.columns[index]?.included !== false
  }))
})

watch(() => props.modelValue, async (val) => {
  if (val && props.taskId) {
    await loadExcelPreview()
  }
})

watch(currentSheetIndex, () => {
  initTableConfig()
})

async function loadExcelPreview() {
  loading.value = true
  try {
    const response = await documentProcessApi.getExcelPreview(props.taskId)
    if (response.code === 200) {
      excelData.value = response.data
      
      if (response.data.tableConfig) {
        tableConfig.value = response.data.tableConfig
      } else {
        initTableConfig()
      }
      
      initSelectedColumns()
    } else {
      ElMessage.error(response.message || '获取Excel预览失败')
    }
  } catch (error) {
    console.error('获取Excel预览失败:', error)
    ElMessage.error('获取Excel预览失败: ' + error.message)
  } finally {
    loading.value = false
  }
}

function initTableConfig() {
  if (!currentSheet.value) return
  
  tableConfig.value = {
    headerRowIndex: 0,
    dataStartRow: 1,
    dataEndRow: currentSheet.value.rowCount - 1,
    columns: []
  }
  
  const headerRow = currentSheet.value.rows[0]
  if (headerRow) {
    tableConfig.value.columns = headerRow.map((cell, index) => ({
      originalName: cell.value || `列${index + 1}`,
      customName: '',
      included: true
    }))
  }
}

function initSelectedColumns() {
  selectedColumns.value = {}
  if (tableConfig.value.columns) {
    tableConfig.value.columns.forEach((col, index) => {
      selectedColumns.value[index] = col.included !== false
    })
  }
}

function updatePreview() {
  if (tableConfig.value.headerRowIndex >= tableConfig.value.dataStartRow) {
    tableConfig.value.dataStartRow = tableConfig.value.headerRowIndex + 1
  }
}

function updateColumnConfig() {
  tableConfig.value.columns = tableConfig.value.columns.map((col, index) => ({
    ...col,
    included: selectedColumns.value[index] !== false
  }))
}

function getColumnHeader(colIndex) {
  if (!tableConfig.value.columns[colIndex]) {
    return `列${colIndex + 1}`
  }
  const col = tableConfig.value.columns[colIndex]
  return col.customName || col.originalName || `列${colIndex + 1}`
}

function isColumnSelected(colIndex) {
  return selectedColumns.value[colIndex] !== false
}

function isMergedCell(rowIndex, colIndex) {
  if (!currentSheet.value || !currentSheet.value.mergedRegions) return false
  
  return currentSheet.value.mergedRegions.some(region => {
    return rowIndex >= region.startRow && rowIndex <= region.endRow &&
           colIndex >= region.startCol && colIndex <= region.endCol
  })
}

function getMergeRowspan(rowIndex, colIndex) {
  if (!currentSheet.value || !currentSheet.value.mergedRegions) return 1
  
  const region = currentSheet.value.mergedRegions.find(r => {
    return r.startRow === rowIndex && r.startCol === colIndex
  })
  
  return region ? region.endRow - region.startRow + 1 : 1
}

function getMergeColspan(rowIndex, colIndex) {
  if (!currentSheet.value || !currentSheet.value.mergedRegions) return 1
  
  const region = currentSheet.value.mergedRegions.find(r => {
    return r.startRow === rowIndex && r.startCol === colIndex
  })
  
  return region ? region.endCol - region.startCol + 1 : 1
}

function shouldShowCell(rowIndex, colIndex) {
  if (!currentSheet.value || !currentSheet.value.mergedRegions) return true
  
  return !currentSheet.value.mergedRegions.some(region => {
    return rowIndex >= region.startRow && rowIndex <= region.endRow &&
           colIndex >= region.startCol && colIndex <= region.endCol &&
           !(rowIndex === region.startRow && colIndex === region.startCol)
  })
}

async function handleSave() {
  saving.value = true
  try {
    const config = {
      sheets: excelData.value.sheets.map((sheet, index) => {
        if (index === currentSheetIndex.value) {
          return {
            sheetIndex: index,
            sheetName: sheet.sheetName,
            headerRowIndex: tableConfig.value.headerRowIndex,
            dataStartRow: tableConfig.value.dataStartRow,
            dataEndRow: tableConfig.value.dataEndRow,
            columns: columnConfigTable.value.map(col => ({
              originalName: col.originalName,
              customName: col.customName,
              included: col.included
            }))
          }
        }
        return {
          sheetIndex: index,
          sheetName: sheet.sheetName,
          headerRowIndex: 0,
          dataStartRow: 1,
          dataEndRow: sheet.rowCount - 1,
          columns: []
        }
      })
    }
    
    const response = await documentProcessApi.saveTableConfig(props.taskId, config)
    if (response.code === 200) {
      ElMessage.success('表格配置保存成功')
      emit('saved')
    } else {
      ElMessage.error(response.message || '保存失败')
    }
  } catch (error) {
    console.error('保存表格配置失败:', error)
    ElMessage.error('保存失败: ' + error.message)
  } finally {
    saving.value = false
  }
}

async function handleSaveAndProcess() {
  await handleSave()
  emit('process', props.taskId)
  visible.value = false
}

function handleClose() {
  visible.value = false
}
</script>

<style scoped>
.excel-config-container {
  min-height: 400px;
}

.sheet-tabs {
  margin-bottom: 15px;
}

.table-info {
  margin-bottom: 15px;
  color: #666;
  font-size: 14px;
}

.table-config-section {
  background: #f5f7fa;
  padding: 15px;
  border-radius: 4px;
  margin-bottom: 15px;
}

.table-config-section h4 {
  margin: 0 0 15px 0;
  font-size: 14px;
  color: #333;
}

.hint {
  color: #999;
  font-size: 12px;
  margin-left: 10px;
}

.excel-table-wrapper {
  overflow: auto;
  max-height: 400px;
  border: 1px solid #ebeef5;
  border-radius: 4px;
}

.excel-table {
  border-collapse: collapse;
  width: 100%;
  font-size: 12px;
}

.excel-table th,
.excel-table td {
  border: 1px solid #ebeef5;
  padding: 6px 10px;
  text-align: left;
  min-width: 80px;
  max-width: 200px;
}

.excel-table .row-header {
  background: #f5f7fa;
  font-weight: bold;
  text-align: center;
  min-width: 40px;
  max-width: 40px;
}

.excel-table .col-header {
  background: #f5f7fa;
  font-weight: bold;
}

.excel-table .col-header .header-content {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.excel-table .header-row {
  background: #ecf5ff;
}

.excel-table .header-cell {
  background: #ecf5ff;
  font-weight: bold;
}

.excel-table .data-row {
  background: #fff;
}

.excel-table .selected-row {
  background: #f0f9eb;
}

.excel-table .header-col {
  background: #c6e2ff !important;
}

.excel-table .selected-col {
  background: #e1f3d8 !important;
}

.excel-table .merged-cell {
  background: #fdf6ec;
}

.cell-content {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.column-config-section {
  margin-top: 20px;
}

.column-config-section h4 {
  margin: 0 0 15px 0;
  font-size: 14px;
  color: #333;
}

.dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
}
</style>
