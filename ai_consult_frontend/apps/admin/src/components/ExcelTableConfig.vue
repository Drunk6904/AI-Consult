<template>
  <el-dialog
    v-model="visible"
    title="Excel表格配置"
    width="95%"
    top="3vh"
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
            <span>总行数: {{ currentSheet.rowCount }}</span>
            <span style="margin-left: 20px">总列数: {{ currentSheet.columnCount }}</span>
          </div>

          <div class="sub-tables-section">
            <div class="section-header">
              <h4>子表格配置</h4>
              <el-button type="primary" size="small" @click="addSubTable">
                <el-icon><Plus /></el-icon>
                添加子表格
              </el-button>
            </div>

            <div v-if="subTables.length === 0" class="empty-hint">
              请点击"添加子表格"按钮，划分Excel中的表格区域
            </div>

            <div v-for="(subTable, index) in subTables" :key="index" class="sub-table-item">
              <div class="sub-table-header">
                <span class="sub-table-title">子表格 {{ index + 1 }}</span>
                <el-button type="danger" link size="small" @click="removeSubTable(index)">
                  删除
                </el-button>
              </div>
              
              <el-form :model="subTable" label-width="100px" size="small" class="sub-table-form">
                <el-row :gutter="20">
                  <el-col :span="8">
                    <el-form-item label="表格名称">
                      <el-input v-model="subTable.name" placeholder="如：带宽规格表" />
                    </el-form-item>
                  </el-col>
                  <el-col :span="8">
                    <el-form-item label="起始行">
                      <el-input-number
                        v-model="subTable.startRow"
                        :min="0"
                        :max="Math.max(0, currentSheet.rowCount - 1)"
                        style="width: 100%"
                        @change="onStartRowChange(subTable)"
                      />
                    </el-form-item>
                  </el-col>
                  <el-col :span="8">
                    <el-form-item label="结束行">
                      <el-input-number
                        v-model="subTable.endRow"
                        :min="Math.max(0, subTable.startRow)"
                        :max="Math.max(0, currentSheet.rowCount - 1)"
                        style="width: 100%"
                      />
                      <el-checkbox
                        v-model="subTable.toEnd"
                        style="margin-left: 10px"
                        @change="handleToEndChange(subTable)"
                      >
                        到末尾
                      </el-checkbox>
                    </el-form-item>
                  </el-col>
                </el-row>
                
                <el-row :gutter="20">
                  <el-col :span="8">
                    <el-form-item label="表头行">
                      <el-input-number
                        v-model="subTable.headerRowIndex"
                        :min="Math.max(0, subTable.startRow)"
                        :max="Math.max(subTable.startRow, subTable.endRow)"
                        style="width: 100%"
                        @change="onHeaderRowChange(subTable)"
                      />
                    </el-form-item>
                  </el-col>
                  <el-col :span="8">
                    <el-form-item label="归属列">
                      <el-select v-model="subTable.categoryColumn" placeholder="选择归属列" style="width: 100%" clearable>
                        <el-option
                          v-for="col in currentSheet.columnCount"
                          :key="col - 1"
                          :label="getColumnLabel(col - 1, subTable.headerRowIndex)"
                          :value="col - 1"
                        />
                      </el-select>
                      <div class="form-hint">归属列的值将作为每条数据的分类标签</div>
                    </el-form-item>
                  </el-col>
                  <el-col :span="8">
                    <el-form-item label="数据起始行">
                      <el-input-number
                        v-model="subTable.dataStartRow"
                        :min="Math.max(0, subTable.headerRowIndex + 1)"
                        :max="Math.max(subTable.headerRowIndex + 1, subTable.endRow)"
                        style="width: 100%"
                      />
                    </el-form-item>
                  </el-col>
                </el-row>
              </el-form>

              <div class="column-config">
                <div class="column-config-header">
                  <span>列配置与预览</span>
                  <el-button type="primary" link size="small" @click="toggleColumnConfig(index)">
                    {{ subTable.showColumnConfig ? '收起' : '展开' }}
                  </el-button>
                </div>
                
                <div v-show="subTable.showColumnConfig" class="sub-table-preview-content">
                  <el-table
                    :data="getColumnConfigData(subTable)"
                    size="small"
                    border
                    max-height="200"
                  >
                    <el-table-column prop="index" label="列序号" width="80" />
                    <el-table-column prop="originalName" label="原始列名" />
                    <el-table-column label="自定义列名">
                      <template #default="{ row }">
                        <el-input
                          v-model="row.customName"
                          placeholder="留空使用原始列名"
                          size="small"
                          @change="updateColumnConfig(subTable, row)"
                        />
                      </template>
                    </el-table-column>
                    <el-table-column label="是否包含" width="80">
                      <template #default="{ row }">
                        <el-checkbox
                          v-model="row.included"
                          @change="updateColumnConfig(subTable, row)"
                        />
                      </template>
                    </el-table-column>
                  </el-table>
                  
                  <div class="sub-table-data-preview">
                    <div class="preview-title">子表格数据预览（行 {{ subTable.startRow }} - {{ subTable.toEnd ? '末尾' : subTable.endRow }}）</div>
                    <table class="excel-table sub-table-table">
                      <thead>
                        <tr>
                          <th class="row-header">#</th>
                          <th
                            v-for="col in getSubTableColumns(subTable)"
                            :key="col.index"
                            class="col-header"
                            :class="{ 'category-header': subTable.categoryColumn === col.index }"
                          >
                            {{ col.displayName }}
                          </th>
                        </tr>
                      </thead>
                      <tbody>
                        <tr
                          v-for="(row, rowIdx) in getSubTableRows(subTable)"
                          :key="rowIdx"
                          :class="{ 'header-row': rowIdx === 0 }"
                        >
                          <td class="row-header">{{ subTable.headerRowIndex + rowIdx }}</td>
                          <td
                            v-for="col in getSubTableColumns(subTable)"
                            :key="col.index"
                            :class="{ 'category-cell': subTable.categoryColumn === col.index }"
                          >
                            <div class="cell-content" :title="row[col.index]">
                              {{ row[col.index] || '&nbsp;' }}
                            </div>
                          </td>
                        </tr>
                      </tbody>
                    </table>
                  </div>
                </div>
              </div>
            </div>
          </div>

          <div class="excel-table-wrapper">
            <div class="preview-header">
              <span>完整表格预览</span>
              <span class="preview-hint">（高亮区域为已配置的子表格，点击子表格的"展开"查看详细预览）</span>
            </div>
            <table class="excel-table">
              <thead>
                <tr>
                  <th class="row-header">#</th>
                  <th
                    v-for="col in currentSheet.columnCount"
                    :key="col"
                    class="col-header"
                  >
                    列{{ col }}
                  </th>
                </tr>
              </thead>
              <tbody>
                <tr
                  v-for="(row, rowIndex) in allRows"
                  :key="rowIndex"
                  :class="getRowClass(rowIndex)"
                >
                  <td class="row-header">{{ rowIndex }}</td>
                  <td
                    v-for="(cell, colIndex) in row"
                    :key="colIndex"
                    :class="getCellClass(rowIndex, colIndex)"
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
import { ref, computed, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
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
const subTables = ref([])

const currentSheet = computed(() => {
  if (!excelData.value || !excelData.value.sheets) return null
  return excelData.value.sheets[currentSheetIndex.value]
})

const allRows = computed(() => {
  if (!currentSheet.value || !currentSheet.value.rows) return []
  return currentSheet.value.rows
})

watch(() => props.modelValue, async (val) => {
  if (val && props.taskId) {
    await loadExcelPreview()
  }
})

watch(currentSheetIndex, () => {
  loadSubTablesForSheet()
})

async function loadExcelPreview() {
  loading.value = true
  try {
    const response = await documentProcessApi.getExcelPreview(props.taskId)
    if (response.code === 200) {
      excelData.value = response.data
      
      if (response.data.tableConfig) {
        loadConfigFromData(response.data.tableConfig)
      } else {
        subTables.value = []
      }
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

function loadConfigFromData(config) {
  if (!config || !config.sheets) {
    subTables.value = []
    return
  }
  
  const sheetConfig = config.sheets.find(s => s.sheetIndex === currentSheetIndex.value)
  if (sheetConfig && sheetConfig.subTables) {
    const maxRow = (currentSheet.value?.rowCount || 1) - 1
    subTables.value = sheetConfig.subTables.map(st => {
      const startRow = Math.max(0, Math.min(st.startRow || 0, maxRow))
      const endRow = st.endRow === -1 || st.endRow >= maxRow ? maxRow : Math.max(startRow, Math.min(st.endRow, maxRow))
      const headerRowIndex = Math.max(startRow, Math.min(st.headerRowIndex || startRow, endRow))
      const dataStartRow = Math.max(headerRowIndex + 1, Math.min(st.dataStartRow || headerRowIndex + 1, endRow))
      
      return {
        ...st,
        startRow,
        endRow,
        toEnd: st.endRow === -1 || st.endRow >= maxRow,
        headerRowIndex,
        dataStartRow,
        showColumnConfig: false
      }
    })
  } else {
    subTables.value = []
  }
}

function loadSubTablesForSheet() {
  if (excelData.value?.tableConfig) {
    loadConfigFromData(excelData.value.tableConfig)
  } else {
    subTables.value = []
  }
}

function addSubTable() {
  if (!currentSheet.value) return
  
  const startRow = subTables.value.length > 0
    ? Math.max(...subTables.value.map(st => st.endRow === -1 ? currentSheet.value.rowCount - 1 : st.endRow)) + 1
    : 0
  
  const endRow = currentSheet.value.rowCount - 1
  const headerRowIndex = startRow
  
  subTables.value.push({
    name: `子表格${subTables.value.length + 1}`,
    startRow,
    endRow,
    toEnd: true,
    headerRowIndex,
    dataStartRow: headerRowIndex + 1,
    categoryColumn: null,
    columns: [],
    showColumnConfig: false
  })
  
  initColumnsForSubTable(subTables.value[subTables.value.length - 1])
}

function removeSubTable(index) {
  subTables.value.splice(index, 1)
}

function handleToEndChange(subTable) {
  if (subTable.toEnd && currentSheet.value) {
    subTable.endRow = currentSheet.value.rowCount - 1
  }
}

function onStartRowChange(subTable) {
  if (subTable.endRow < subTable.startRow) {
    subTable.endRow = subTable.startRow
  }
  if (subTable.headerRowIndex < subTable.startRow) {
    subTable.headerRowIndex = subTable.startRow
  }
  if (subTable.headerRowIndex > subTable.endRow) {
    subTable.headerRowIndex = subTable.endRow
  }
  if (subTable.dataStartRow <= subTable.headerRowIndex) {
    subTable.dataStartRow = subTable.headerRowIndex + 1
  }
}

function onHeaderRowChange(subTable) {
  if (subTable.dataStartRow <= subTable.headerRowIndex) {
    subTable.dataStartRow = subTable.headerRowIndex + 1
  }
  initColumnsForSubTable(subTable)
}

function initColumnsForSubTable(subTable) {
  if (!currentSheet.value || !currentSheet.value.rows) return
  
  const headerRow = currentSheet.value.rows[subTable.headerRowIndex]
  if (!headerRow) return
  
  subTable.columns = headerRow.map((cell, index) => ({
    index,
    originalName: cell.value || `列${index + 1}`,
    customName: '',
    included: true
  }))
}

function getColumnLabel(colIndex, headerRowIndex) {
  if (headerRowIndex >= 0 && currentSheet.value?.rows?.[headerRowIndex]) {
    const cell = currentSheet.value.rows[headerRowIndex][colIndex]
    return cell?.value || `列${colIndex + 1}`
  }
  return `列${colIndex + 1}`
}

function getColumnConfigData(subTable) {
  if (!subTable.columns || subTable.columns.length === 0) {
    initColumnsForSubTable(subTable)
  }
  return subTable.columns.map(col => ({
    index: col.index + 1,
    originalName: col.originalName,
    customName: col.customName || '',
    included: col.included
  }))
}

function updateColumnConfig(subTable, row) {
  const col = subTable.columns.find(c => c.index === row.index - 1)
  if (col) {
    col.customName = row.customName
    col.included = row.included
  }
}

function toggleColumnConfig(index) {
  subTables.value[index].showColumnConfig = !subTables.value[index].showColumnConfig
}

function getRowClass(rowIndex) {
  const classes = []
  
  subTables.value.forEach((st, idx) => {
    const endRow = st.toEnd ? (currentSheet.value?.rowCount || 0) - 1 : st.endRow
    if (rowIndex >= st.startRow && rowIndex <= endRow) {
      classes.push(`sub-table-${idx % 4}`)
      
      if (rowIndex === st.headerRowIndex) {
        classes.push('header-row')
      }
    }
  })
  
  return classes
}

function getCellClass(rowIndex, colIndex) {
  const classes = []
  
  subTables.value.forEach((st, idx) => {
    const endRow = st.toEnd ? (currentSheet.value?.rowCount || 0) - 1 : st.endRow
    if (rowIndex >= st.startRow && rowIndex <= endRow) {
      classes.push(`sub-table-${idx % 4}`)
      
      if (rowIndex === st.headerRowIndex) {
        classes.push('header-cell')
      }
      if (st.categoryColumn === colIndex) {
        classes.push('category-cell')
      }
    }
  })
  
  if (isMergedCell(rowIndex, colIndex)) {
    classes.push('merged-cell')
  }
  
  return classes
}

function getSubTableColumns(subTable) {
  if (!subTable.columns || subTable.columns.length === 0) {
    initColumnsForSubTable(subTable)
  }
  
  return subTable.columns
    .filter(col => col.included !== false)
    .map(col => ({
      index: col.index,
      displayName: col.customName || col.originalName || `列${col.index + 1}`
    }))
}

function getSubTableRows(subTable) {
  if (!currentSheet.value || !currentSheet.value.rows) return []
  
  const rows = currentSheet.value.rows
  const startRow = subTable.headerRowIndex
  const endRow = subTable.toEnd ? rows.length - 1 : Math.min(subTable.endRow, rows.length - 1)
  
  const result = []
  for (let i = startRow; i <= endRow; i++) {
    if (rows[i]) {
      result.push(rows[i].map(cell => cell.value || ''))
    }
  }
  
  return result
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
            subTables: subTables.value.map(st => ({
              name: st.name,
              startRow: st.startRow,
              endRow: st.toEnd ? -1 : st.endRow,
              headerRowIndex: st.headerRowIndex,
              dataStartRow: st.dataStartRow,
              categoryColumn: st.categoryColumn,
              columns: st.columns
            }))
          }
        }
        return {
          sheetIndex: index,
          sheetName: sheet.sheetName,
          subTables: []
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

.sub-tables-section {
  background: #f5f7fa;
  padding: 15px;
  border-radius: 4px;
  margin-bottom: 15px;
}

.section-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 15px;
}

.section-header h4 {
  margin: 0;
  font-size: 14px;
  color: #333;
}

.empty-hint {
  color: #999;
  text-align: center;
  padding: 20px;
  font-size: 14px;
}

.sub-table-item {
  background: #fff;
  border: 1px solid #e4e7ed;
  border-radius: 4px;
  padding: 15px;
  margin-bottom: 15px;
}

.sub-table-item:last-child {
  margin-bottom: 0;
}

.sub-table-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 15px;
  padding-bottom: 10px;
  border-bottom: 1px solid #ebeef5;
}

.sub-table-title {
  font-weight: bold;
  color: #409eff;
}

.sub-table-form {
  margin-bottom: 10px;
}

.form-hint {
  font-size: 12px;
  color: #999;
  margin-top: 5px;
}

.column-config {
  margin-top: 10px;
}

.column-config-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 10px;
  font-size: 13px;
  color: #666;
}

.sub-table-preview-content {
  background: #fafafa;
  padding: 15px;
  border-radius: 4px;
  margin-top: 10px;
}

.sub-table-data-preview {
  margin-top: 15px;
}

.preview-title {
  font-size: 13px;
  color: #666;
  margin-bottom: 10px;
  font-weight: bold;
}

.sub-table-table {
  background: #fff;
}

.sub-table-table .category-header {
  background: #fef0f0;
  border-left: 3px solid #f56c6c;
}

.excel-table-wrapper {
  border: 1px solid #ebeef5;
  border-radius: 4px;
  overflow: auto;
  max-height: 400px;
}

.preview-header {
  padding: 10px;
  background: #f5f7fa;
  border-bottom: 1px solid #ebeef5;
  font-size: 14px;
  font-weight: bold;
}

.preview-hint {
  font-weight: normal;
  color: #999;
  font-size: 12px;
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
  position: sticky;
  left: 0;
  z-index: 1;
}

.excel-table .col-header {
  background: #f5f7fa;
  font-weight: bold;
  position: sticky;
  top: 0;
  z-index: 2;
}

.excel-table .header-row {
  background: #ecf5ff;
}

.excel-table .header-cell {
  background: #c6e2ff;
  font-weight: bold;
}

.excel-table .category-cell {
  background: #fef0f0;
  border-left: 3px solid #f56c6c;
}

.excel-table .merged-cell {
  background: #fdf6ec;
}

.cell-content {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.excel-table .sub-table-0 {
  background: rgba(64, 158, 255, 0.05);
}

.excel-table .sub-table-1 {
  background: rgba(103, 194, 58, 0.05);
}

.excel-table .sub-table-2 {
  background: rgba(230, 162, 60, 0.05);
}

.excel-table .sub-table-3 {
  background: rgba(245, 108, 108, 0.05);
}

.dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
}
</style>
