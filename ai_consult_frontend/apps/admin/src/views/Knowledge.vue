<template>
  <div class="knowledge">
    <div class="page-header">
      <h2>知识库管理</h2>
      <el-button type="primary" @click="showUploadDialog = true">
        <el-icon><Upload /></el-icon>
        上传文档
      </el-button>
    </div>
    
    <el-tabs v-model="activeMainTab" class="main-tabs">
      <el-tab-pane label="知识库文档" name="knowledge">
        <template #label>
          <span>
            <el-icon><Folder /></el-icon>
            知识库文档
          </span>
        </template>
        
        <el-tabs v-model="activeKnowledgeBase" @tab-change="loadDocuments" class="knowledge-tabs">
          <el-tab-pane 
            v-for="kb in knowledgeBases" 
            :key="kb.id" 
            :label="kb.name" 
            :name="kb.id"
          >
            <template #label>
              <span>
                <el-icon><Folder /></el-icon>
                {{ kb.name }} ({{ kb.document_count || 0 }})
              </span>
            </template>
          </el-tab-pane>
        </el-tabs>

        <el-card class="search-card">
          <el-form :inline="true">
            <el-form-item label="关键词">
              <el-input 
                v-model="searchForm.keyword" 
                placeholder="搜索文档标题" 
                clearable 
                @keyup.enter="handleSearch"
              />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" @click="handleSearch">
                <el-icon><Search /></el-icon>
                查询
              </el-button>
              <el-button @click="handleReset">重置</el-button>
            </el-form-item>
          </el-form>
        </el-card>
        
        <el-card class="table-card">
          <div class="table-toolbar">
            <span class="toolbar-info">共 {{ documents.length }} 个文档</span>
            <el-button 
              type="danger" 
              :disabled="selectedDocuments.length === 0"
              @click="handleBatchDelete"
            >
              <el-icon><Delete /></el-icon>
              批量删除 ({{ selectedDocuments.length }})
            </el-button>
          </div>

          <el-table 
            :data="filteredDocuments" 
            v-loading="loading" 
            style="width: 100%"
            @selection-change="handleSelectionChange"
          >
            <el-table-column type="selection" width="55" />
            <el-table-column prop="id" label="ID" width="280" show-overflow-tooltip />
            <el-table-column prop="name" label="文档名称" min-width="250" show-overflow-tooltip />
            <el-table-column prop="word_count" label="字数" width="100" />
            <el-table-column prop="indexing_status" label="状态" width="120">
              <template #default="{ row }">
                <el-tag :type="getIndexingStatusTag(row.indexing_status)">
                  {{ getIndexingStatusText(row.indexing_status) }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="created_at" label="创建时间" width="180">
              <template #default="{ row }">
                {{ formatTimestamp(row.created_at) }}
              </template>
            </el-table-column>
            <el-table-column label="操作" width="240" fixed="right">
              <template #default="{ row }">
                <el-button link type="primary" @click="viewDocumentDetail(row)">
                  <el-icon><Document /></el-icon>
                  详情
                </el-button>
                <el-button 
                  v-if="row.hasLocalFile" 
                  link 
                  type="primary" 
                  @click="viewLocalFile(row)"
                >
                  <el-icon><Folder /></el-icon>
                  本地文件
                </el-button>
                <el-button link type="danger" @click="handleDelete(row)">
                  <el-icon><Delete /></el-icon>
                  删除
                </el-button>
              </template>
            </el-table-column>
          </el-table>
          
          <el-pagination
            v-model:current-page="pagination.page"
            v-model:page-size="pagination.size"
            :total="filteredDocuments.length"
            :page-sizes="[10, 20, 50, 100]"
            layout="total, sizes, prev, pager, next, jumper"
            @size-change="handleSizeChange"
            @current-change="handlePageChange"
            class="pagination"
          />
        </el-card>
      </el-tab-pane>
      
      <el-tab-pane label="本地文档" name="local">
        <template #label>
          <span>
            <el-icon><Document /></el-icon>
            本地文档
            <el-badge v-if="allTasks.length > 0" :value="allTasks.length" class="tab-badge" />
          </span>
        </template>
        
        <el-card class="table-card">
          <div class="table-toolbar">
            <div class="toolbar-left">
              <el-select v-model="taskStatusFilter" placeholder="筛选状态" style="width: 150px" @change="handleTaskFilterChange">
                <el-option label="全部" value="all" />
                <el-option label="待处理" value="pending" />
                <el-option label="处理中" value="processing" />
                <el-option label="已处理" value="processed" />
                <el-option label="失败" value="failed" />
              </el-select>
              <el-input 
                v-model="localSearchKeyword" 
                placeholder="搜索文件名" 
                clearable 
                style="width: 200px; margin-left: 16px"
              >
                <template #prefix>
                  <el-icon><Search /></el-icon>
                </template>
              </el-input>
              <span class="toolbar-info" style="margin-left: 16px">共 {{ filteredLocalTasks.length }} 个文档</span>
            </div>
            <div class="toolbar-actions">
              <el-button 
                type="primary" 
                :disabled="selectedTaskIds.length === 0"
                @click="batchProcessTasks"
              >
                <el-icon><VideoPlay /></el-icon>
                批量处理 ({{ selectedTaskIds.length }})
              </el-button>
              <el-button 
                type="danger" 
                :disabled="selectedTaskIds.length === 0"
                @click="batchDeleteTasks"
              >
                <el-icon><Delete /></el-icon>
                批量删除 ({{ selectedTaskIds.length }})
              </el-button>
              <el-button @click="loadAllTasks">
                <el-icon><Refresh /></el-icon>
                刷新
              </el-button>
            </div>
          </div>

          <el-table 
            :data="paginatedLocalTasks" 
            v-loading="localLoading" 
            style="width: 100%"
            @selection-change="handleTaskSelectionChange"
          >
            <el-table-column type="selection" width="55" />
            <el-table-column prop="fileName" label="文件名称" min-width="180" show-overflow-tooltip />
            <el-table-column prop="fileType" label="类型" width="80">
              <template #default="{ row }">
                <el-tag size="small">{{ row.fileType?.toUpperCase() }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="fileSize" label="大小" width="100">
              <template #default="{ row }">
                {{ formatFileSize(row.fileSize) }}
              </template>
            </el-table-column>
            <el-table-column prop="status" label="状态" width="100">
              <template #default="{ row }">
                <el-tag :type="getTaskStatusTag(row.status)">
                  {{ getTaskStatusText(row.status) }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="progress" label="进度" width="130">
              <template #default="{ row }">
                <el-progress 
                  :percentage="row.progress || 0" 
                  :status="row.status === 'processed' ? 'success' : (row.status === 'failed' ? 'exception' : '')"
                  :stroke-width="10"
                />
              </template>
            </el-table-column>
            <el-table-column prop="targetKnowledgeBaseName" label="目标知识库" width="120">
              <template #default="{ row }">
                <span v-if="row.targetKnowledgeBaseName">{{ row.targetKnowledgeBaseName }}</span>
                <span v-else class="text-muted">未选择</span>
              </template>
            </el-table-column>
            <el-table-column prop="difyDocumentId" label="Dify" width="80">
              <template #default="{ row }">
                <el-tag v-if="row.difyDocumentId" type="success" size="small">已上传</el-tag>
                <el-tag v-else type="info" size="small">未上传</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="createdAt" label="上传时间" width="160">
              <template #default="{ row }">
                {{ formatDateTime(row.createdAt) }}
              </template>
            </el-table-column>
            <el-table-column label="操作" width="360" fixed="right">
              <template #default="{ row }">
                <el-button 
                  v-if="row.status === 'pending' && isExcelFile(row)" 
                  link 
                  type="warning" 
                  @click="openExcelConfig(row)"
                >
                  <el-icon><Setting /></el-icon>
                  配置
                </el-button>
                <el-button 
                  v-if="row.status === 'pending'" 
                  link 
                  type="primary" 
                  @click="startProcessTask(row)"
                >
                  <el-icon><VideoPlay /></el-icon>
                  处理
                </el-button>
                <el-button 
                  v-if="row.status === 'processing'" 
                  link 
                  type="info" 
                  disabled
                >
                  处理中...
                </el-button>
                <el-button 
                  v-if="(row.status === 'processed' || row.status === 'dify_uploaded' || row.status === 'uploaded') && !row.difyDocumentId" 
                  link 
                  type="success" 
                  @click="showUploadToDifyDialog(row)"
                >
                  <el-icon><Upload /></el-icon>
                  上传
                </el-button>
                <el-button 
                  v-if="row.difyDocumentId" 
                  link 
                  type="warning" 
                  @click="reuploadToDify(row)"
                >
                  <el-icon><Upload /></el-icon>
                  重新上传
                </el-button>
                <el-button 
                  v-if="row.difyDocumentId" 
                  link 
                  type="primary" 
                  @click="reprocessDifyDocument(row)"
                >
                  <el-icon><Refresh /></el-icon>
                  重新处理
                </el-button>
                <el-button 
                  v-if="row.difyDocumentId" 
                  link 
                  type="info" 
                  @click="checkDifyStatus(row)"
                >
                  <el-icon><View /></el-icon>
                  检查状态
                </el-button>
                <el-button 
                  v-if="row.status === 'processed' || row.status === 'dify_uploaded' || row.difyDocumentId" 
                  link 
                  type="success" 
                  @click="reprocessJsonToTxt(row)"
                >
                  <el-icon><Refresh /></el-icon>
                  重新处理JSON
                </el-button>
                <el-button link type="primary" @click="viewTaskDetail(row)">
                  <el-icon><Document /></el-icon>
                  详情
                </el-button>
                <el-button 
                  v-if="row.status === 'pending'" 
                  link 
                  type="warning" 
                  @click="openEditTaskDialog(row)"
                >
                  <el-icon><Edit /></el-icon>
                  编辑
                </el-button>
                <el-button link type="primary" @click="downloadTaskFile(row)">
                  <el-icon><Download /></el-icon>
                  下载
                </el-button>
                <el-button 
                  v-if="row.status === 'pending' || row.status === 'failed' || row.status === 'processed'" 
                  link 
                  type="danger" 
                  @click="deleteTask(row)"
                >
                  <el-icon><Delete /></el-icon>
                  删除
                </el-button>
              </template>
            </el-table-column>
          </el-table>
          
          <el-pagination
            v-model:current-page="localPagination.page"
            v-model:page-size="localPagination.size"
            :total="filteredLocalTasks.length"
            :page-sizes="[10, 20, 50, 100]"
            layout="total, sizes, prev, pager, next, jumper"
            @size-change="handleLocalSizeChange"
            @current-change="handleLocalPageChange"
            class="pagination"
          />
        </el-card>
      </el-tab-pane>
    </el-tabs>

    <el-dialog v-model="showEditTaskDialog" title="编辑任务" width="500px">
      <el-form label-width="100px">
        <el-form-item label="文件名">
          <el-input v-model="editTaskForm.fileName" placeholder="请输入文件名" />
        </el-form-item>
        <el-form-item label="目标知识库">
          <el-select v-model="editTaskForm.targetKnowledgeBaseId" placeholder="选择目标知识库" clearable style="width: 100%" @change="handleEditKnowledgeBaseChange">
            <el-option 
              v-for="kb in knowledgeBases" 
              :key="kb.id" 
              :label="kb.name" 
              :value="kb.id"
            />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showEditTaskDialog = false">取消</el-button>
        <el-button type="primary" :loading="editTaskLoading" @click="saveEditTask">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="showUploadDialog" title="上传文档" width="600px">
      <el-upload
        drag
        :auto-upload="false"
        :on-change="handleFileChange"
        :on-remove="handleFileRemove"
        :limit="1"
        accept=".pdf,.doc,.docx,.xls,.xlsx,.txt,.md,.rtf,.odt"
      >
        <el-icon class="el-icon--upload"><upload-filled /></el-icon>
        <div class="el-upload__text">
          将文件拖到此处，或<em>点击上传</em>
        </div>
        <template #tip>
          <div class="el-upload__tip">
            支持 PDF、DOC、DOCX、XLS、XLSX、TXT、Markdown、RTF、ODT 格式，文件大小不超过 100MB
          </div>
        </template>
      </el-upload>

      <el-divider />
      
      <div class="upload-options">
        <el-form-item label="目标知识库">
          <el-select v-model="uploadKnowledgeBaseId" placeholder="选择目标知识库（可选）" clearable style="width: 100%">
            <el-option 
              v-for="kb in knowledgeBases" 
              :key="kb.id" 
              :label="kb.name" 
              :value="kb.id"
            />
          </el-select>
          <div class="option-hint">处理完成后可修改</div>
        </el-form-item>
        
        <el-form-item>
          <el-checkbox v-model="autoProcess">自动开始处理</el-checkbox>
          <div class="option-hint">勾选后上传完成自动开始清洗处理</div>
        </el-form-item>
      </div>

      <template #footer>
        <el-button @click="showUploadDialog = false">取消</el-button>
        <el-button 
          type="primary" 
          :loading="uploading" 
          :disabled="!selectedFile"
          @click="handleUpload"
        >
          上传
        </el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="showDifyUploadDialog" title="上传到知识库" width="500px">
      <el-form label-width="100px">
        <el-form-item label="文档名称">
          <span>{{ currentUploadTask?.fileName }}</span>
        </el-form-item>
        <el-form-item label="选择知识库">
          <el-select v-model="difyUploadKnowledgeBaseId" placeholder="请选择知识库" style="width: 100%">
            <el-option 
              v-for="kb in knowledgeBases" 
              :key="kb.id" 
              :label="kb.name" 
              :value="kb.id"
            />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showDifyUploadDialog = false">取消</el-button>
        <el-button 
          type="primary" 
          :loading="difyUploading" 
          :disabled="!difyUploadKnowledgeBaseId"
          @click="uploadToDify"
        >
          确认上传
        </el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="showFileViewDialog" title="查看本地文件" width="80%">
      <div v-if="currentViewFile" class="file-viewer">
        <div v-if="currentViewFile.hasLocalFile" class="file-content">
          <iframe 
            v-if="isPdfFile(currentViewFile)" 
            :src="getLocalFileUrl(currentViewFile)" 
            width="100%" 
            height="600px"
          />
          <pre v-else-if="isTextFile(currentViewFile)" class="text-viewer">{{ localFileContent }}</pre>
          <div v-else class="file-info">
            <el-alert 
              title="文件预览" 
              type="info" 
              :closable="false"
              show-icon
            >
              <p>该文件类型不支持直接预览，请下载查看</p>
              <el-button type="primary" @click="downloadLocalFile">下载文件</el-button>
            </el-alert>
          </div>
        </div>
        <div v-else class="no-file">
          <el-empty description="本地没有该文件" />
        </div>
      </div>
    </el-dialog>

    <el-dialog 
      v-model="showDetailDialog" 
      :title="`文档详情 - ${currentDetail?.name || ''}`" 
      width="900px"
      destroy-on-close
    >
      <div v-if="currentDetail" v-loading="detailLoading" class="document-detail">
        <el-descriptions :column="2" border size="small">
          <el-descriptions-item label="文档 ID">{{ currentDetail.id }}</el-descriptions-item>
          <el-descriptions-item label="文档名称">{{ currentDetail.name }}</el-descriptions-item>
          <el-descriptions-item label="字数">{{ currentDetail.word_count }}</el-descriptions-item>
          <el-descriptions-item label="命中次数">{{ currentDetail.hit_count }}</el-descriptions-item>
          <el-descriptions-item label="状态">
            <el-tag :type="getIndexingStatusTag(currentDetail.indexing_status)">
              {{ getIndexingStatusText(currentDetail.indexing_status) }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="创建时间">{{ formatTimestamp(currentDetail.created_at) }}</el-descriptions-item>
        </el-descriptions>

        <el-divider content-position="left">分段管理</el-divider>
        
        <div class="segment-toolbar">
          <el-button type="primary" @click="openAddSegmentDialog">
            <el-icon><Plus /></el-icon>
            新增分段
          </el-button>
          <el-input 
            v-model="segmentSearchKeyword" 
            placeholder="搜索分段内容..." 
            clearable
            style="width: 300px; margin-left: 16px;"
          >
            <template #prefix>
              <el-icon><Search /></el-icon>
            </template>
          </el-input>
          <span class="segment-count">共 {{ totalParentSegments }} 个分段，{{ totalChildChunks }} 个子标签</span>
        </div>

        <div v-loading="segmentsLoading" class="segment-cards-container">
          <div v-if="parentSegments.length === 0" class="no-segments">
            <el-empty description="暂无分段数据" />
          </div>
          <div 
            v-for="(segment, index) in parentSegments" 
            :key="segment.id"
            class="segment-card parent-segment"
          >
            <div class="segment-card-header">
              <div class="segment-index">
                <el-icon><Document /></el-icon>
                分段 {{ getSegmentIndex(index) }}
              </div>
              <div class="segment-meta">
                <span class="segment-word-count">
                  {{ segment.word_count || segment.content?.length || 0 }} 字
                </span>
                <span v-if="getChildChunks(segment).length > 0" class="child-count">
                  {{ getChildChunks(segment).length }} 个标签
                </span>
              </div>
            </div>
            
            <!-- 子分段正文（第一个子分段） -->
            <div v-if="getChildChunkContent(segment)" class="child-chunk-content">
              <div v-if="segment.expanded" class="child-chunk-title">
                <el-icon><Document /></el-icon>
                分段正文
              </div>
              <div class="child-chunk-text" :class="{ 'collapsed': !segment.expanded }">
                {{ segment.expanded ? getChildChunkContent(segment) : truncateContent(getChildChunkContent(segment), 150) }}
              </div>
            </div>

            <div v-if="segment.keywords && segment.keywords.length > 0" class="segment-keywords">
              <el-tag 
                v-for="(keyword, idx) in segment.keywords" 
                :key="idx" 
                size="small"
                type="info"
              >
                {{ keyword }}
              </el-tag>
            </div>

            <div v-if="segment.expanded && getChildChunks(segment).length > 0" class="child-segments">
              <div class="child-segments-title">
                <el-icon><CollectionTag /></el-icon>
                分段标签
              </div>
              <div class="child-tags-container">
                <el-tag 
                  v-for="child in getChildChunks(segment)" 
                  :key="child.id"
                  class="child-tag"
                  type="success"
                >
                  <el-icon class="tag-icon"><PriceTag /></el-icon>
                  {{ truncateContent(child.content, 30) }}
                </el-tag>
              </div>
            </div>

            <div class="segment-actions">
              <el-button 
                link 
                type="primary" 
                @click="toggleSegmentExpand(segment)"
              >
                <el-icon>
                  <ArrowDown v-if="!segment.expanded" />
                  <ArrowUp v-else />
                </el-icon>
                {{ segment.expanded ? '收起' : '展开' }}
              </el-button>
              <el-button link type="primary" @click="openEditSegmentDialog(segment)">
                <el-icon><Edit /></el-icon>
                编辑
              </el-button>
              <el-button link type="danger" @click="handleDeleteSegment(segment)">
                <el-icon><Delete /></el-icon>
                删除
              </el-button>
            </div>
          </div>
        </div>

        <el-pagination
          v-model:current-page="segmentPagination.page"
          v-model:page-size="segmentPagination.size"
          :total="totalParentSegments"
          :page-sizes="[10, 20, 50]"
          layout="total, sizes, prev, pager, next"
          class="segment-pagination"
        />
      </div>
    </el-dialog>

    <el-dialog 
      v-model="showSegmentDialog" 
      :title="segmentDialogType === 'add' ? '新增分段' : '编辑分段'" 
      width="600px"
      destroy-on-close
    >
      <el-form 
        ref="segmentFormRef" 
        :model="segmentForm" 
        :rules="segmentRules" 
        label-width="80px"
      >
        <el-form-item label="内容" prop="content">
          <el-input 
            v-model="segmentForm.content" 
            type="textarea" 
            :rows="8"
            placeholder="请输入分段内容"
            maxlength="10000"
            show-word-limit
          />
        </el-form-item>
        <el-form-item label="关键词">
          <el-select
            v-model="segmentForm.keywords"
            multiple
            filterable
            allow-create
            default-first-option
            placeholder="输入关键词后按回车添加"
            style="width: 100%"
          >
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showSegmentDialog = false">取消</el-button>
        <el-button 
          type="primary" 
          :loading="segmentSubmitting"
          @click="submitSegmentForm"
        >
          确定
        </el-button>
      </template>
    </el-dialog>

    <el-dialog 
      v-model="showTaskDetailDialog" 
      :title="`任务详情 - ${currentTaskDetail?.fileName || ''}`" 
      width="90%"
      top="5vh"
      destroy-on-close
    >
      <div v-if="currentTaskDetail" v-loading="taskDetailLoading" class="task-detail">
        <el-descriptions :column="4" border size="small" class="task-info">
          <el-descriptions-item label="文件名">{{ currentTaskDetail.fileName }}</el-descriptions-item>
          <el-descriptions-item label="文件类型">
            <el-tag size="small">{{ currentTaskDetail.fileType?.toUpperCase() }}</el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="状态">
            <el-tag :type="getTaskStatusTag(currentTaskDetail.status)">
              {{ getTaskStatusText(currentTaskDetail.status) }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="进度">
            <el-progress 
              :percentage="currentTaskDetail.progress || 0" 
              :status="currentTaskDetail.status === 'processed' ? 'success' : (currentTaskDetail.status === 'failed' ? 'exception' : '')"
              :stroke-width="10"
              style="width: 150px;"
            />
          </el-descriptions-item>
          <el-descriptions-item label="目标知识库">{{ currentTaskDetail.targetKnowledgeBaseName || '未选择' }}</el-descriptions-item>
          <el-descriptions-item label="上传时间">{{ formatDateTime(currentTaskDetail.createdAt) }}</el-descriptions-item>
          <el-descriptions-item label="更新时间">{{ formatDateTime(currentTaskDetail.updatedAt) }}</el-descriptions-item>
          <el-descriptions-item label="错误信息" v-if="currentTaskDetail.errorMessage">
            <el-text type="danger">{{ currentTaskDetail.errorMessage }}</el-text>
          </el-descriptions-item>
        </el-descriptions>

        <el-divider content-position="left">文档内容</el-divider>

        <el-tabs v-model="taskDetailTab" class="content-tabs">
          <el-tab-pane label="原始内容 (Markdown)" name="raw">
            <div class="content-viewer">
              <div v-if="taskRawContent" class="markdown-content">
                <pre>{{ taskRawContent }}</pre>
              </div>
              <el-empty v-else description="暂无原始内容" />
            </div>
          </el-tab-pane>
          <el-tab-pane label="处理后内容 (JSON)" name="cleaned">
            <div class="content-viewer">
              <div v-if="taskCleanedContent" class="json-content">
                <pre>{{ formatJson(taskCleanedContent) }}</pre>
              </div>
              <el-empty v-else description="暂无处理后内容，请先处理文档" />
            </div>
          </el-tab-pane>
        </el-tabs>
      </div>
      <template #footer>
        <el-button 
          v-if="currentTaskDetail?.status === 'pending'" 
          type="primary" 
          @click="startProcessFromDetail"
        >
          <el-icon><VideoPlay /></el-icon>
          开始处理
        </el-button>
        <el-button 
          v-if="currentTaskDetail?.status === 'processed'" 
          type="success" 
          @click="uploadToDifyFromDetail"
        >
          <el-icon><Upload /></el-icon>
          上传到知识库
        </el-button>
        <el-button @click="showTaskDetailDialog = false">关闭</el-button>
      </template>
    </el-dialog>

    <ExcelTableConfig
      v-model="showExcelConfigDialog"
      :task-id="currentExcelTaskId"
      @saved="handleExcelConfigSaved"
      @process="handleExcelConfigProcess"
    />

    <el-dialog v-model="showReuploadDialog" title="重新上传文档" width="600px">
      <el-alert 
        type="warning" 
        title="注意" 
        :closable="false"
        style="margin-bottom: 20px"
      >
        <p>重新上传将替换原有文件，并重置任务状态为待处理。</p>
        <p>原文件和处理结果将被删除。</p>
      </el-alert>
      
      <el-descriptions :column="1" border size="small" style="margin-bottom: 20px">
        <el-descriptions-item label="当前文件名">{{ currentReuploadTask?.fileName }}</el-descriptions-item>
        <el-descriptions-item label="文件大小">{{ formatFileSize(currentReuploadTask?.fileSize) }}</el-descriptions-item>
        <el-descriptions-item label="当前状态">
          <el-tag :type="getTaskStatusTag(currentReuploadTask?.status)">
            {{ getTaskStatusText(currentReuploadTask?.status) }}
          </el-tag>
        </el-descriptions-item>
      </el-descriptions>
      
      <el-upload
        drag
        :auto-upload="false"
        :on-change="handleReuploadFileChange"
        :on-remove="handleReuploadFileRemove"
        :limit="1"
        accept=".pdf,.doc,.docx,.xls,.xlsx,.txt,.md,.rtf,.odt"
      >
        <el-icon class="el-icon--upload"><upload-filled /></el-icon>
        <div class="el-upload__text">
          将新文件拖到此处，或<em>点击上传</em>
        </div>
        <template #tip>
          <div class="el-upload__tip">
            支持 PDF、DOC、DOCX、XLS、XLSX、TXT、Markdown、RTF、ODT 格式，文件大小不超过 100MB
          </div>
        </template>
      </el-upload>

      <template #footer>
        <el-button @click="showReuploadDialog = false">取消</el-button>
        <el-button 
          type="primary" 
          :loading="reuploading" 
          :disabled="!reuploadFile"
          @click="handleReupload"
        >
          确认重新上传
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, nextTick } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Upload, UploadFilled, Delete, Search, Folder, Document, Plus, Edit, ArrowDown, ArrowUp, CollectionTag, PriceTag, Clock, Refresh, VideoPlay, Setting, Check, Download, View } from '@element-plus/icons-vue'
import { knowledgeApi } from '../services/knowledge'
import { documentProcessApi } from '../services/documentProcess'
import ExcelTableConfig from '../components/ExcelTableConfig.vue'

const activeMainTab = ref('knowledge')
const activeKnowledgeBase = ref('')
const knowledgeBases = ref([])
const PUBLIC_KNOWLEDGE_BASE_ID = '9dea1ed9-6878-4c41-8d19-e8c323267dff'
const PRIVATE_KNOWLEDGE_BASE_ID = '192e405b-2ddc-417c-8988-9d5b7149a2b9'

const pendingTasks = ref([])
const pendingLoading = ref(false)
const selectedTaskIds = ref([])

const processedTasks = ref([])
const processedLoading = ref(false)

const allTasks = ref([])
const localLoading = ref(false)
const taskStatusFilter = ref('all')

const showTaskDetailDialog = ref(false)
const currentTaskDetail = ref(null)
const taskDetailLoading = ref(false)
const taskDetailTab = ref('raw')
const taskRawContent = ref('')
const taskCleanedContent = ref('')

const showExcelConfigDialog = ref(false)
const currentExcelTaskId = ref('')

const showReuploadDialog = ref(false)
const currentReuploadTask = ref(null)
const reuploadFile = ref(null)
const reuploading = ref(false)

const searchForm = reactive({
  keyword: ''
})

const documents = ref([])
const loading = ref(false)

const pagination = reactive({
  page: 1,
  size: 10
})

const showUploadDialog = ref(false)
const selectedFile = ref(null)
const uploading = ref(false)
const uploadKnowledgeBaseId = ref('')
const autoProcess = ref(false)

const showDifyUploadDialog = ref(false)
const currentUploadTask = ref(null)
const difyUploadKnowledgeBaseId = ref('')
const difyUploading = ref(false)

const selectedDocuments = ref([])

const showFileViewDialog = ref(false)
const currentViewFile = ref(null)
const localFileContent = ref('')

const showDetailDialog = ref(false)
const currentDetail = ref(null)
const detailLoading = ref(false)

const segments = ref([])
const segmentsLoading = ref(false)
const segmentSearchKeyword = ref('')
const segmentTableRef = ref(null)

const segmentPagination = reactive({
  page: 1,
  size: 10
})

const showSegmentDialog = ref(false)
const segmentDialogType = ref('add')
const segmentSubmitting = ref(false)
const segmentFormRef = ref(null)
const currentEditSegment = ref(null)

const segmentForm = reactive({
  content: '',
  keywords: []
})

const segmentRules = {
  content: [
    { required: true, message: '请输入分段内容', trigger: 'blur' },
    { min: 1, max: 10000, message: '内容长度在 1 到 10000 个字符', trigger: 'blur' }
  ]
}

const filteredDocuments = computed(() => {
  let result = documents.value
  
  if (searchForm.keyword) {
    const keyword = searchForm.keyword.toLowerCase()
    result = result.filter(doc => 
      doc.name && doc.name.toLowerCase().includes(keyword)
    )
  }
  
  return result
})

const filteredTasks = computed(() => {
  if (taskStatusFilter.value === 'all') {
    return allTasks.value
  }
  return allTasks.value.filter(t => t.status === taskStatusFilter.value)
})

const filteredSegments = computed(() => {
  let result = segments.value
  
  if (segmentSearchKeyword.value) {
    const keyword = segmentSearchKeyword.value.toLowerCase()
    result = result.filter(segment => 
      segment.content && segment.content.toLowerCase().includes(keyword)
    )
  }
  
  return result
})

const paginatedSegments = computed(() => {
  const start = (segmentPagination.page - 1) * segmentPagination.size
  const end = start + segmentPagination.size
  return filteredSegments.value.slice(start, end)
})

const parentSegments = computed(() => {
  const start = (segmentPagination.page - 1) * segmentPagination.size
  const end = start + segmentPagination.size
  return filteredSegments.value.slice(start, end)
})

const totalParentSegments = computed(() => {
  return filteredSegments.value.length
})

const totalChildChunks = computed(() => {
  return segments.value.reduce((total, segment) => {
    return total + (segment.child_chunks?.length || 0)
  }, 0)
})

const getChildChunks = (segment) => {
  const chunks = segment.child_chunks || []
  // 过滤掉第一个子分段（position: 1 是正文），只返回后面的标签
  return chunks.filter(chunk => chunk.position > 1)
}

const getChildChunkContent = (segment) => {
  const chunks = segment.child_chunks || []
  // 返回第一个子分段的内容作为正文
  return chunks.length > 0 ? chunks[0].content : null
}

const loadKnowledgeBases = async () => {
  try {
    console.log('开始加载知识库列表...')
    const result = await knowledgeApi.getKnowledgeBases()
    console.log('知识库 API 返回结果:', result)
    
    if (result.success && result.data) {
      const data = result.data
      console.log('原始数据:', data)
      
      let datasets = []
      if (Array.isArray(data.data)) {
        datasets = data.data
      } else if (data.data?.datasets) {
        datasets = data.data.datasets
      } else {
        datasets = data.datasets || []
      }
      
      console.log('解析后的知识库列表:', datasets)
      
      knowledgeBases.value = datasets.map(kb => ({
        ...kb,
        isPublic: kb.id === PUBLIC_KNOWLEDGE_BASE_ID
      }))
      console.log('标记后的知识库列表:', knowledgeBases.value)
      
      if (knowledgeBases.value.length > 0) {
        activeKnowledgeBase.value = knowledgeBases.value[0].id
        console.log('默认选中知识库:', activeKnowledgeBase.value)
      }
    }
  } catch (error) {
    console.error('加载知识库列表失败:', error)
    ElMessage.error('加载知识库列表失败')
  }
}

const loadPendingTasks = async () => {
  pendingLoading.value = true
  try {
    console.log('开始加载待处理任务...')
    const response = await documentProcessApi.getTasks('pending,processing,failed')
    console.log('待处理任务响应:', response)
    if (response.code === 200) {
      pendingTasks.value = response.data || []
      console.log('待处理任务数量:', pendingTasks.value.length)
    }
  } catch (error) {
    console.error('加载待处理任务失败:', error)
    ElMessage.error('加载待处理任务失败')
  } finally {
    pendingLoading.value = false
  }
}

const loadProcessedTasks = async () => {
  processedLoading.value = true
  try {
    console.log('开始加载已处理任务...')
    const response = await documentProcessApi.getTasks('processed')
    console.log('已处理任务响应:', response)
    if (response.code === 200) {
      processedTasks.value = response.data || []
      console.log('已处理任务数量:', processedTasks.value.length)
    }
  } catch (error) {
    console.error('加载已处理任务失败:', error)
    ElMessage.error('加载已处理任务失败')
  } finally {
    processedLoading.value = false
  }
}

const loadAllTasks = async () => {
  localLoading.value = true
  try {
    console.log('开始加载所有任务...')
    const response = await documentProcessApi.getTasks()
    console.log('所有任务响应:', response)
    if (response.code === 200) {
      allTasks.value = response.data || []
      console.log('所有任务数量:', allTasks.value.length)
    }
  } catch (error) {
    console.error('加载任务失败:', error)
    ElMessage.error('加载任务失败')
  } finally {
    localLoading.value = false
  }
}

const localSearchKeyword = ref('')

const filteredLocalTasks = computed(() => {
  let result = filteredTasks.value
  
  if (localSearchKeyword.value) {
    const keyword = localSearchKeyword.value.toLowerCase()
    result = result.filter(t => 
      t.fileName && t.fileName.toLowerCase().includes(keyword)
    )
  }
  
  return result
})

const localPagination = reactive({
  page: 1,
  size: 10
})

const paginatedLocalTasks = computed(() => {
  const start = (localPagination.page - 1) * localPagination.size
  const end = start + localPagination.size
  return filteredLocalTasks.value.slice(start, end)
})

const handleLocalPageChange = (page) => {
  localPagination.page = page
}

const handleLocalSizeChange = (size) => {
  localPagination.size = size
  localPagination.page = 1
}

const formatFileSize = (bytes) => {
  if (!bytes || bytes === 0) return '0 B'
  const k = 1024
  const sizes = ['B', 'KB', 'MB', 'GB', 'TB']
  const i = Math.floor(Math.log(bytes) / Math.log(k))
  return parseFloat((bytes / Math.pow(k, i)).toFixed(2)) + ' ' + sizes[i]
}

const downloadTaskFile = async (task) => {
  try {
    const response = await documentProcessApi.downloadOriginalFile(task.taskId)
    const blob = new Blob([response.data])
    const url = window.URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.href = url
    link.download = task.fileName || 'download'
    document.body.appendChild(link)
    link.click()
    document.body.removeChild(link)
    window.URL.revokeObjectURL(url)
    ElMessage.success('下载成功')
  } catch (error) {
    console.error('下载文件失败:', error)
    ElMessage.error('下载文件失败')
  }
}

const showEditTaskDialog = ref(false)
const editTaskForm = reactive({
  taskId: '',
  fileName: '',
  targetKnowledgeBaseId: '',
  targetKnowledgeBaseName: ''
})
const editTaskLoading = ref(false)

const openEditTaskDialog = (task) => {
  editTaskForm.taskId = task.taskId
  editTaskForm.fileName = task.fileName
  editTaskForm.targetKnowledgeBaseId = task.targetKnowledgeBaseId || ''
  editTaskForm.targetKnowledgeBaseName = task.targetKnowledgeBaseName || ''
  showEditTaskDialog.value = true
}

const saveEditTask = async () => {
  editTaskLoading.value = true
  try {
    const response = await documentProcessApi.updateTask(editTaskForm.taskId, {
      fileName: editTaskForm.fileName,
      targetKnowledgeBaseId: editTaskForm.targetKnowledgeBaseId,
      targetKnowledgeBaseName: editTaskForm.targetKnowledgeBaseName
    })
    if (response.code === 200) {
      ElMessage.success('更新成功')
      showEditTaskDialog.value = false
      await loadAllTasks()
    }
  } catch (error) {
    console.error('更新任务失败:', error)
    ElMessage.error('更新任务失败')
  } finally {
    editTaskLoading.value = false
  }
}

const handleEditKnowledgeBaseChange = (value) => {
  const kb = knowledgeBases.value.find(k => k.id === value)
  editTaskForm.targetKnowledgeBaseName = kb ? kb.name : ''
}

const startProcessTask = async (task) => {
  try {
    const response = await documentProcessApi.startProcessing(task.taskId)
    if (response.code === 200) {
      ElMessage.success('开始处理文档')
      await loadPendingTasks()
      pollTaskStatus(task.taskId)
    }
  } catch (error) {
    console.error('启动处理失败:', error)
    ElMessage.error('启动处理失败')
  }
}

const pollTaskStatus = async (taskId) => {
  const poll = async () => {
    try {
      const response = await documentProcessApi.getTaskStatus(taskId)
      if (response.code === 200) {
        const task = response.data
        const index = pendingTasks.value.findIndex(t => t.taskId === taskId)
        if (index !== -1) {
          pendingTasks.value[index] = task
        }
        if (task.status === 'processing') {
          setTimeout(poll, 3000)
        } else if (task.status === 'processed') {
          ElMessage.success('文档处理完成')
          await loadPendingTasks()
          await loadProcessedTasks()
        } else if (task.status === 'failed') {
          ElMessage.error('文档处理失败: ' + task.errorMessage)
          await loadPendingTasks()
        }
      }
    } catch (error) {
      console.error('轮询任务状态失败:', error)
    }
  }
  setTimeout(poll, 2000)
}

const showUploadToDifyDialog = (task) => {
  currentUploadTask.value = task
  difyUploadKnowledgeBaseId.value = task.targetKnowledgeBaseId || ''
  showDifyUploadDialog.value = true
}

const uploadToDify = async () => {
  if (!difyUploadKnowledgeBaseId.value) {
    ElMessage.warning('请选择知识库')
    return
  }
  
  difyUploading.value = true
  try {
    const kb = knowledgeBases.value.find(k => k.id === difyUploadKnowledgeBaseId.value)
    const response = await documentProcessApi.uploadToDify(
      currentUploadTask.value.taskId,
      difyUploadKnowledgeBaseId.value,
      kb?.name || ''
    )
    if (response.code === 200) {
      ElMessage.success('已开始上传到知识库')
      showDifyUploadDialog.value = false
      await loadPendingTasks()
      await loadProcessedTasks()
    }
  } catch (error) {
    console.error('上传到知识库失败:', error)
    ElMessage.error('上传到知识库失败')
  } finally {
    difyUploading.value = false
  }
}

const viewTaskDetail = async (task) => {
  currentTaskDetail.value = task
  showTaskDetailDialog.value = true
  taskDetailLoading.value = true
  taskRawContent.value = ''
  taskCleanedContent.value = ''
  taskDetailTab.value = 'raw'
  
  try {
    const response = await documentProcessApi.getTaskContent(task.taskId)
    if (response.code === 200) {
      const data = response.data
      taskRawContent.value = data.rawMarkdown || ''
      taskCleanedContent.value = data.cleanedContent || ''
      
      if (taskCleanedContent.value && !taskRawContent.value) {
        taskDetailTab.value = 'cleaned'
      }
    }
  } catch (error) {
    console.error('获取任务内容失败:', error)
    ElMessage.error('获取任务内容失败')
  } finally {
    taskDetailLoading.value = false
  }
}

const formatJson = (jsonStr) => {
  if (!jsonStr) return ''
  try {
    const obj = typeof jsonStr === 'string' ? JSON.parse(jsonStr) : jsonStr
    return JSON.stringify(obj, null, 2)
  } catch (e) {
    return jsonStr
  }
}

const startProcessFromDetail = async () => {
  if (!currentTaskDetail.value) return
  
  try {
    const response = await documentProcessApi.startProcessing(currentTaskDetail.value.taskId)
    if (response.code === 200) {
      ElMessage.success('开始处理文档')
      showTaskDetailDialog.value = false
      await loadPendingTasks()
      pollTaskStatus(currentTaskDetail.value.taskId)
    }
  } catch (error) {
    console.error('启动处理失败:', error)
    ElMessage.error('启动处理失败')
  }
}

const uploadToDifyFromDetail = () => {
  if (!currentTaskDetail.value) return
  showTaskDetailDialog.value = false
  showUploadToDifyDialog(currentTaskDetail.value)
}

const deleteTask = async (task) => {
  try {
    await ElMessageBox.confirm('确认删除该任务吗？', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })
    const response = await documentProcessApi.deleteTask(task.taskId)
    if (response.code === 200) {
      ElMessage.success('删除成功')
      await loadPendingTasks()
      await loadProcessedTasks()
    }
  } catch (error) {
    if (error !== 'cancel') {
      console.error('删除任务失败:', error)
      ElMessage.error('删除任务失败')
    }
  }
}

const handleTaskSelectionChange = (selection) => {
  selectedTaskIds.value = selection.map(item => item.taskId)
}

const batchProcessTasks = async () => {
  if (selectedTaskIds.value.length === 0) {
    ElMessage.warning('请选择要处理的任务')
    return
  }
  
  const pendingTasksToProcess = pendingTasks.value.filter(
    t => selectedTaskIds.value.includes(t.taskId) && (t.status === 'pending' || t.status === 'failed')
  )
  
  if (pendingTasksToProcess.length === 0) {
    ElMessage.warning('所选任务中没有可处理的任务（仅待处理或失败状态可处理）')
    return
  }
  
  try {
    await ElMessageBox.confirm(
      `确认批量处理 ${pendingTasksToProcess.length} 个任务吗？任务将按顺序逐个处理。`,
      '批量处理确认',
      {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'info'
      }
    )
    
    const taskIdsToProcess = pendingTasksToProcess.map(t => t.taskId)
    const response = await documentProcessApi.startBatchProcessing(taskIdsToProcess)
    
    if (response.code === 200) {
      ElMessage.success(`已开始批量处理 ${pendingTasksToProcess.length} 个任务`)
      selectedTaskIds.value = []
      await loadPendingTasks()
    }
  } catch (error) {
    if (error !== 'cancel') {
      console.error('批量处理失败:', error)
      ElMessage.error('批量处理失败')
    }
  }
}

const batchDeleteTasks = async () => {
  if (selectedTaskIds.value.length === 0) {
    ElMessage.warning('请选择要删除的任务')
    return
  }
  
  try {
    await ElMessageBox.confirm(
      `确认批量删除 ${selectedTaskIds.value.length} 个任务吗？此操作不可恢复。`,
      '批量删除确认',
      {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }
    )
    
    const response = await documentProcessApi.deleteTasks(selectedTaskIds.value)
    
    if (response.code === 200) {
      const result = response.data
      if (result.failCount > 0) {
        ElMessage.warning(`删除完成：成功 ${result.successCount} 个，失败 ${result.failCount} 个`)
      } else {
        ElMessage.success(`成功删除 ${result.successCount} 个任务`)
      }
      selectedTaskIds.value = []
      await loadPendingTasks()
    }
  } catch (error) {
    if (error !== 'cancel') {
      console.error('批量删除失败:', error)
      ElMessage.error('批量删除失败')
    }
  }
}

const getTaskStatusTag = (status) => {
  const statusMap = {
    'pending': 'info',
    'processing': 'warning',
    'processed': 'success',
    'uploaded': 'success',
    'failed': 'danger'
  }
  return statusMap[status] || 'info'
}

const getTaskStatusText = (status) => {
  const statusMap = {
    'pending': '待处理',
    'processing': '处理中',
    'processed': '已处理',
    'uploaded': '已上传',
    'failed': '失败'
  }
  return statusMap[status] || status
}

const formatDateTime = (dateTime) => {
  if (!dateTime) return '-'
  return new Date(dateTime).toLocaleString('zh-CN')
}

const loadDocuments = async () => {
  if (!activeKnowledgeBase.value) {
    console.log('没有选中的知识库，跳过加载')
    return
  }
  
  console.log('开始加载文档列表，知识库 ID:', activeKnowledgeBase.value)
  loading.value = true
  try {
    const knowledgeBaseId = activeKnowledgeBase.value
    console.log('当前知识库 ID:', knowledgeBaseId)
    
    const result = await knowledgeApi.getDocuments(knowledgeBaseId)
    console.log('文档 API 返回结果:', result)
    
    if (result.success && result.data) {
      const data = result.data
      console.log('完整的返回数据:', data)
      
      let docs = []
      if (data.data?.data?.documents) {
        docs = data.data.data.documents
      } else if (data.data?.documents) {
        docs = data.data.documents
      } else if (data.documents) {
        docs = data.documents
      } else if (data.data?.data) {
        docs = data.data.data
      } else if (Array.isArray(data.data)) {
        docs = data.data
      }
      
      console.log('解析后的文档列表:', docs)
      
      documents.value = docs.map(doc => ({
        ...doc
      }))
      console.log('最终文档列表:', documents.value)
    } else {
      documents.value = []
      console.warn('文档加载失败或无数据:', result)
      ElMessage.warning(result.message || '加载文档列表失败')
    }
  } catch (error) {
    console.error('加载文档列表失败:', error)
    documents.value = []
    ElMessage.error('加载文档列表失败')
  } finally {
    loading.value = false
  }
}

const handleSearch = () => {
}

const handleReset = () => {
  searchForm.keyword = ''
}

const handleSizeChange = () => {
}

const handlePageChange = () => {
}

const handleFileChange = (file) => {
  selectedFile.value = file
}

const handleFileRemove = () => {
  selectedFile.value = null
}

const handleUpload = async () => {
  if (!selectedFile.value) {
    ElMessage.warning('请选择文件')
    return
  }

  uploading.value = true
  try {
    const kb = knowledgeBases.value.find(k => k.id === uploadKnowledgeBaseId.value)
    const response = await documentProcessApi.uploadDocument(
      selectedFile.value.raw,
      autoProcess.value,
      uploadKnowledgeBaseId.value || null,
      kb?.name || null
    )

    if (response.code === 200) {
      ElMessage.success('上传成功')
      showUploadDialog.value = false
      selectedFile.value = null
      uploadKnowledgeBaseId.value = ''
      autoProcess.value = false
      await loadPendingTasks()
      if (autoProcess.value && response.data?.taskId) {
        pollTaskStatus(response.data.taskId)
      }
    } else {
      ElMessage.error(response.message || '上传失败')
    }
  } catch (error) {
    console.error('上传失败:', error)
    ElMessage.error(error.message || '上传失败')
  } finally {
    uploading.value = false
  }
}

const handleDelete = async (row) => {
  try {
    await ElMessageBox.confirm(
      `确认删除文档"${row.name}"吗？此操作将同时删除本地文件和知识库文档。`,
      '提示',
      {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }
    )

    const knowledgeBaseId = activeKnowledgeBase.value
    const result = await knowledgeApi.deleteDocument(row.id, knowledgeBaseId)

    if (result.success) {
      ElMessage.success('删除成功')
      await loadDocuments()
    } else {
      ElMessage.error(result.message || '删除失败')
    }
  } catch (error) {
    if (error !== 'cancel') {
      console.error('删除失败:', error)
      ElMessage.error('删除失败')
    }
  }
}

const handleSelectionChange = (selection) => {
  selectedDocuments.value = selection
}

const handleBatchDelete = async () => {
  if (selectedDocuments.value.length === 0) {
    ElMessage.warning('请选择要删除的文档')
    return
  }

  try {
    await ElMessageBox.confirm(
      `确认删除选中的 ${selectedDocuments.value.length} 个文档吗？`,
      '提示',
      {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }
    )

    const knowledgeBaseId = activeKnowledgeBase.value
    const documentIds = selectedDocuments.value.map(doc => doc.id)
    
    const result = await knowledgeApi.batchDeleteDocuments(documentIds, knowledgeBaseId)

    if (result.success) {
      ElMessage.success(`成功删除 ${result.deletedIds?.length || 0} 个文档`)
      if (result.failedIds?.length > 0) {
        ElMessage.warning(`${result.failedIds.length} 个文档删除失败`)
      }
      selectedDocuments.value = []
      await loadDocuments()
    } else {
      ElMessage.error(result.message || '批量删除失败')
    }
  } catch (error) {
    if (error !== 'cancel') {
      console.error('批量删除失败:', error)
      ElMessage.error('批量删除失败')
    }
  }
}

const viewLocalFile = async (row) => {
  currentViewFile.value = row
  showFileViewDialog.value = true
  
  if (row.hasLocalFile) {
    if (isTextFile(row)) {
      try {
        const result = await knowledgeApi.getFileContent(row.name)
        if (result.success) {
          localFileContent.value = result.content
        } else {
          localFileContent.value = '文件内容加载失败'
        }
      } catch (error) {
        console.error('加载文件内容失败:', error)
        localFileContent.value = '文件内容加载失败'
      }
    }
  }
}

const viewDocumentDetail = async (row) => {
  currentDetail.value = row
  showDetailDialog.value = true
  detailLoading.value = true
  segments.value = []
  segmentSearchKeyword.value = ''
  segmentPagination.page = 1
  
  const loadingMessage = ElMessage({
    message: '正在加载全部分段...',
    type: 'info',
    duration: 0
  })
  
  try {
    const knowledgeBaseId = activeKnowledgeBase.value
    const result = await knowledgeApi.getSegments(knowledgeBaseId, row.id)
    
    if (result.success && result.data) {
      const data = result.data
      if (data.data?.data) {
        segments.value = data.data.data
      } else if (Array.isArray(data.data)) {
        segments.value = data.data
      } else if (Array.isArray(data)) {
        segments.value = data
      }
      console.log('加载分段列表:', segments.value)
      ElMessage.success(`成功加载 ${segments.value.length} 个分段`)
    } else {
      segments.value = []
    }
  } catch (error) {
    console.error('获取分段列表失败:', error)
    ElMessage.error('获取分段列表失败')
    segments.value = []
  } finally {
    loadingMessage.close()
    detailLoading.value = false
  }
}

const truncateContent = (content, maxLength) => {
  if (!content) return ''
  if (content.length <= maxLength) return content
  return content.substring(0, maxLength) + '...'
}

const getSegmentIndex = (index) => {
  const start = (segmentPagination.page - 1) * segmentPagination.size
  return start + index + 1
}

const toggleSegmentExpand = (segment) => {
  segment.expanded = !segment.expanded
}

const toggleRowExpand = (row) => {
  if (segmentTableRef.value) {
    segmentTableRef.value.toggleRowExpansion(row)
  }
}

const openAddSegmentDialog = () => {
  segmentDialogType.value = 'add'
  segmentForm.content = ''
  segmentForm.keywords = []
  currentEditSegment.value = null
  showSegmentDialog.value = true
}

const openEditSegmentDialog = (row) => {
  segmentDialogType.value = 'edit'
  segmentForm.content = row.content || ''
  segmentForm.keywords = row.keywords || []
  currentEditSegment.value = row
  showSegmentDialog.value = true
}

const submitSegmentForm = async () => {
  if (!segmentFormRef.value) return
  
  try {
    await segmentFormRef.value.validate()
  } catch {
    return
  }

  segmentSubmitting.value = true
  
  try {
    const knowledgeBaseId = activeKnowledgeBase.value
    const documentId = currentDetail.value.id
    
    let result
    if (segmentDialogType.value === 'add') {
      result = await knowledgeApi.createSegment(
        knowledgeBaseId, 
        documentId, 
        segmentForm.content, 
        segmentForm.keywords
      )
    } else {
      result = await knowledgeApi.updateSegment(
        knowledgeBaseId, 
        documentId, 
        currentEditSegment.value.id, 
        segmentForm.content, 
        segmentForm.keywords
      )
    }

    if (result.success) {
      ElMessage.success(segmentDialogType.value === 'add' ? '新增分段成功' : '编辑分段成功')
      showSegmentDialog.value = false
      await loadSegments()
    } else {
      ElMessage.error(result.message || '操作失败')
    }
  } catch (error) {
    console.error('提交分段失败:', error)
    ElMessage.error('操作失败')
  } finally {
    segmentSubmitting.value = false
  }
}

const handleDeleteSegment = async (row) => {
  try {
    await ElMessageBox.confirm(
      '确认删除该分段吗？此操作不可恢复。',
      '提示',
      {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }
    )

    const knowledgeBaseId = activeKnowledgeBase.value
    const documentId = currentDetail.value.id
    
    const result = await knowledgeApi.deleteSegment(knowledgeBaseId, documentId, row.id)

    if (result.success) {
      ElMessage.success('删除分段成功')
      await loadSegments()
    } else {
      ElMessage.error(result.message || '删除失败')
    }
  } catch (error) {
    if (error !== 'cancel') {
      console.error('删除分段失败:', error)
      ElMessage.error('删除失败')
    }
  }
}

const loadSegments = async () => {
  if (!currentDetail.value) return
  
  segmentsLoading.value = true
  const loadingMessage = ElMessage({
    message: '正在加载全部分段...',
    type: 'info',
    duration: 0
  })
  
  try {
    const knowledgeBaseId = activeKnowledgeBase.value
    const result = await knowledgeApi.getSegments(knowledgeBaseId, currentDetail.value.id)
    
    if (result.success && result.data) {
      const data = result.data
      if (data.data?.data) {
        segments.value = data.data.data
      } else if (Array.isArray(data.data)) {
        segments.value = data.data
      } else if (Array.isArray(data)) {
        segments.value = data
      }
      ElMessage.success(`成功加载 ${segments.value.length} 个分段`)
    } else {
      segments.value = []
    }
  } catch (error) {
    console.error('加载分段列表失败:', error)
    ElMessage.error('加载分段列表失败')
  } finally {
    loadingMessage.close()
    segmentsLoading.value = false
  }
}

const getLocalFileUrl = (file) => {
  return `/api/v1/knowledge/files/${file.id}`
}

const downloadLocalFile = () => {
  const url = getLocalFileUrl(currentViewFile.value)
  const link = document.createElement('a')
  link.href = url
  link.download = currentViewFile.value.name
  link.click()
}

const isPdfFile = (file) => {
  return file.name && file.name.toLowerCase().endsWith('.pdf')
}

const isTextFile = (file) => {
  const textExtensions = ['.txt', '.md', '.json', '.xml', '.csv']
  return file.name && textExtensions.some(ext => file.name.toLowerCase().endsWith(ext))
}

const formatTimestamp = (timestamp) => {
  if (!timestamp) return '-'
  const date = new Date(timestamp * 1000)
  return date.toLocaleString('zh-CN')
}

const getIndexingStatusTag = (status) => {
  const statusMap = {
    'waiting': 'info',
    'indexing': 'warning',
    'completed': 'success',
    'error': 'danger'
  }
  return statusMap[status] || 'info'
}

const getIndexingStatusText = (status) => {
  const statusMap = {
    'waiting': '等待中',
    'indexing': '索引中',
    'completed': '已完成',
    'error': '错误'
  }
  return statusMap[status] || status
}

const isExcelFile = (task) => {
  const fileType = task.fileType?.toLowerCase()
  return fileType === 'xlsx' || fileType === 'xls'
}

const openExcelConfig = (task) => {
  currentExcelTaskId.value = task.taskId
  showExcelConfigDialog.value = true
}

const handleExcelConfigSaved = () => {
  ElMessage.success('表格配置已保存')
}

const handleExcelConfigProcess = async (taskId) => {
  try {
    const response = await documentProcessApi.startProcessing(taskId)
    if (response.code === 200) {
      ElMessage.success('已开始处理文档')
      await loadPendingTasks()
    }
  } catch (error) {
    console.error('启动处理失败:', error)
    ElMessage.error('启动处理失败')
  }
}

const openReuploadDialog = (task) => {
  currentReuploadTask.value = task
  reuploadFile.value = null
  showReuploadDialog.value = true
}

const handleReuploadFileChange = (file) => {
  reuploadFile.value = file
}

const handleReuploadFileRemove = () => {
  reuploadFile.value = null
}

const handleReupload = async () => {
  if (!reuploadFile.value || !currentReuploadTask.value) {
    ElMessage.warning('请选择要上传的文件')
    return
  }
  
  try {
    await ElMessageBox.confirm(
      '确认重新上传吗？原文件和处理结果将被删除，任务状态将重置为待处理。',
      '确认重新上传',
      {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }
    )
    
    reuploading.value = true
    const response = await documentProcessApi.reuploadDocument(
      currentReuploadTask.value.taskId,
      reuploadFile.value.raw
    )
    
    if (response.code === 200) {
      ElMessage.success('重新上传成功')
      showReuploadDialog.value = false
      reuploadFile.value = null
      currentReuploadTask.value = null
      await loadAllTasks()
    } else {
      ElMessage.error(response.message || '重新上传失败')
    }
  } catch (error) {
    if (error !== 'cancel') {
      console.error('重新上传失败:', error)
      ElMessage.error(error.message || '重新上传失败')
    }
  } finally {
    reuploading.value = false
  }
}

const reuploadToDify = async (task) => {
  try {
    await ElMessageBox.confirm(
      '确认重新上传到Dify吗？将先删除旧的Dify文档，然后重新上传。',
      '确认重新上传到Dify',
      {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }
    )
    
    const knowledgeBaseId = task.targetKnowledgeBaseId
    const knowledgeBaseName = task.targetKnowledgeBaseName
    
    if (!knowledgeBaseId) {
      showUploadToDifyDialog(task)
      return
    }
    
    const response = await documentProcessApi.uploadToDify(
      task.taskId,
      knowledgeBaseId,
      knowledgeBaseName
    )
    
    if (response.code === 200) {
      ElMessage.success('已开始重新上传到Dify')
      await loadAllTasks()
    } else {
      ElMessage.error(response.message || '重新上传到Dify失败')
    }
  } catch (error) {
    if (error !== 'cancel') {
      console.error('重新上传到Dify失败:', error)
      ElMessage.error(error.message || '重新上传到Dify失败')
    }
  }
}

const checkDifyStatus = async (task) => {
  try {
    const response = await documentProcessApi.checkDifyDocumentStatus(task.taskId)
    
    if (response.code === 200 && response.data) {
      const status = response.data
      
      if (status.exists) {
        const indexingStatus = status.indexingStatus || {}
        const statusText = indexingStatus.status || '未知'
        const progress = indexingStatus.progress || 0
        
        ElMessageBox.alert(
          `文档ID: ${task.difyDocumentId}\n状态: ${statusText}\n进度: ${progress}%`,
          'Dify文档状态',
          {
            confirmButtonText: '确定'
          }
        )
      } else {
        ElMessageBox.confirm(
          'Dify文档不存在或已被删除。是否清空本地的Dify文档ID？',
          '文档不存在',
          {
            confirmButtonText: '清空',
            cancelButtonText: '取消',
            type: 'warning'
          }
        ).then(async () => {
          task.difyDocumentId = null
          task.status = 'processed'
          await loadAllTasks()
          ElMessage.success('已清空Dify文档ID')
        }).catch(() => {})
      }
    } else {
      ElMessage.error(response.message || '检查Dify文档状态失败')
    }
  } catch (error) {
    console.error('检查Dify文档状态失败:', error)
    ElMessage.error(error.message || '检查Dify文档状态失败')
  }
}

const reprocessDifyDocument = async (task) => {
  try {
    await ElMessageBox.confirm(
      '确认重新处理Dify文档吗？这将重新对文档进行索引处理。',
      '确认重新处理',
      {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }
    )
    
    const response = await documentProcessApi.reprocessDifyDocument(task.taskId)
    
    if (response.code === 200 && response.data && response.data.success) {
      ElMessage.success('已开始重新处理Dify文档')
      await loadAllTasks()
    } else {
      ElMessage.error(response.data?.message || '重新处理Dify文档失败')
    }
  } catch (error) {
    if (error !== 'cancel') {
      console.error('重新处理Dify文档失败:', error)
      ElMessage.error(error.message || '重新处理Dify文档失败')
    }
  }
}

const reprocessJsonToTxt = async (task) => {
  try {
    await ElMessageBox.confirm(
      '确认重新处理JSON为TXT吗？这将使用修复后的分段参数（&&&&为父分段，###为子分段）重新生成TXT文件。',
      '确认重新处理',
      {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }
    )
    
    const response = await documentProcessApi.reprocessJsonToTxt(task.taskId)
    
    if (response.code === 200) {
      ElMessage.success('JSON重新处理为TXT成功')
      await loadAllTasks()
    } else {
      ElMessage.error(response.message || '重新处理失败')
    }
  } catch (error) {
    if (error !== 'cancel') {
      console.error('重新处理JSON为TXT失败:', error)
      ElMessage.error(error.message || '重新处理失败')
    }
  }
}

onMounted(async () => {
  await loadKnowledgeBases()
  await loadAllTasks()
  if (knowledgeBases.value.length > 0) {
    await loadDocuments()
  }
})
</script>

<style scoped>
.knowledge {
  padding: 20px;
}

.page-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
}

.page-header h2 {
  margin: 0;
  font-size: 24px;
  font-weight: 600;
}

.knowledge-tabs {
  margin-bottom: 20px;
}

.search-card {
  margin-bottom: 20px;
}

.table-card {
  margin-bottom: 20px;
}

.table-toolbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 16px;
  padding: 12px 16px;
  background-color: #f5f7fa;
  border-radius: 4px;
}

.toolbar-info {
  font-size: 14px;
  color: #606266;
}

.toolbar-actions {
  display: flex;
  gap: 8px;
}

.pagination {
  margin-top: 20px;
  justify-content: flex-end;
}

.el-icon--upload {
  font-size: 67px;
  color: #8c939d;
  margin: 40px 0 16px;
}

.knowledge-base-selector {
  margin-top: 20px;
}

.selector-label {
  margin-bottom: 12px;
  font-size: 14px;
  font-weight: 500;
  color: #606266;
}

.file-viewer {
  min-height: 400px;
}

.file-content {
  width: 100%;
}

.text-viewer {
  background-color: #f5f7fa;
  padding: 20px;
  border-radius: 4px;
  max-height: 600px;
  overflow: auto;
  white-space: pre-wrap;
  word-wrap: break-word;
  font-size: 14px;
  line-height: 1.6;
}

.file-info {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 40px;
}

.no-file {
  display: flex;
  justify-content: center;
  align-items: center;
  height: 400px;
}

.document-detail {
  min-height: 400px;
}

.segment-toolbar {
  display: flex;
  align-items: center;
  margin-bottom: 16px;
  padding: 12px 16px;
  background-color: #f5f7fa;
  border-radius: 4px;
}

.segment-count {
  margin-left: auto;
  font-size: 14px;
  color: #606266;
}

.segment-cards-container {
  max-height: 600px;
  overflow-y: auto;
  padding: 4px;
}

.no-segments {
  display: flex;
  justify-content: center;
  align-items: center;
  min-height: 200px;
}

.segment-card {
  border: 1px solid #e4e7ed;
  border-radius: 8px;
  margin-bottom: 12px;
  padding: 16px;
  background-color: #fff;
  transition: all 0.3s ease;
}

.segment-card:hover {
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.1);
  border-color: #409eff;
}

.segment-card.child-segment {
  margin-left: 40px;
  background-color: #f5f7fa;
  border-left: 3px solid #409eff;
}

.segment-card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
}

.segment-index {
  font-weight: 600;
  color: #409eff;
  font-size: 14px;
  display: flex;
  align-items: center;
  gap: 6px;
}

.segment-word-count {
  font-size: 13px;
  color: #909399;
  background-color: #f0f2f5;
  padding: 4px 12px;
  border-radius: 12px;
}

.segment-content {
  line-height: 1.6;
  color: #606266;
  margin-bottom: 12px;
}

.segment-content .content-preview {
  color: #606266;
}

.segment-content .content-full {
  white-space: pre-wrap;
  word-wrap: break-word;
  background-color: #fafafa;
  padding: 12px;
  border-radius: 4px;
  border: 1px solid #e4e7ed;
}

.segment-keywords {
  margin-bottom: 12px;
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.segment-actions {
  display: flex;
  gap: 8px;
  padding-top: 12px;
  border-top: 1px solid #f0f0f0;
}

.segment-table {
  border: 1px solid #e4e7ed;
  border-radius: 4px;
}

.segment-table :deep(.el-table__row) {
  cursor: pointer;
}

.segment-table :deep(.el-table__row:hover) {
  background-color: #f5f7fa;
}

.content-preview {
  color: #606266;
  line-height: 1.5;
}

.segment-expand-content {
  padding: 16px 20px;
  background-color: #fafafa;
}

.expand-label {
  font-weight: 500;
  color: #303133;
  margin-bottom: 8px;
}

.expand-text {
  padding: 12px;
  background-color: #fff;
  border: 1px solid #e4e7ed;
  border-radius: 4px;
  white-space: pre-wrap;
  word-wrap: break-word;
  line-height: 1.6;
  max-height: 300px;
  overflow-y: auto;
}

.expand-keywords {
  margin-top: 12px;
}

.segment-pagination {
  margin-top: 16px;
  justify-content: flex-end;
}

.segment-meta {
  display: flex;
  align-items: center;
  gap: 12px;
}

.child-count {
  font-size: 12px;
  color: #67c23a;
  background-color: #f0f9eb;
  padding: 2px 8px;
  border-radius: 4px;
}

.child-segments {
  margin-top: 16px;
  padding: 16px;
  background-color: #f5f7fa;
  border-radius: 8px;
  border: 1px dashed #dcdfe6;
}

.child-chunk-content {
  margin-top: 16px;
  padding: 16px;
  background-color: #f0f9eb;
  border-radius: 8px;
  border: 1px solid #e1f3d8;
}

.child-chunk-title {
  font-size: 13px;
  font-weight: 500;
  color: #67c23a;
  margin-bottom: 12px;
  display: flex;
  align-items: center;
  gap: 6px;
}

.child-chunk-text {
  font-size: 14px;
  line-height: 1.8;
  color: #303133;
  white-space: pre-wrap;
  word-break: break-word;
}

.child-chunk-text.collapsed {
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.child-segments-title {
  font-size: 13px;
  font-weight: 500;
  color: #606266;
  margin-bottom: 12px;
  display: flex;
  align-items: center;
  gap: 6px;
}

.child-tags-container {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.child-tag {
  max-width: 200px;
  padding: 6px 12px;
  font-size: 13px;
  cursor: pointer;
  display: flex;
  align-items: center;
  gap: 4px;
}

.child-tag:hover {
  opacity: 0.8;
}

.child-tag .tag-icon {
  font-size: 12px;
}

.parent-segment {
  border-left: 3px solid #409eff;
}

.main-tabs {
  margin-bottom: 20px;
}

.tab-badge {
  margin-left: 8px;
}

.text-muted {
  color: #909399;
}

.text-success {
  color: #67c23a;
}

.upload-options {
  margin-top: 20px;
}

.option-hint {
  font-size: 12px;
  color: #909399;
  margin-top: 4px;
}

.task-detail {
  min-height: 400px;
}

.task-info {
  margin-bottom: 20px;
}

.content-tabs {
  margin-top: 16px;
}

.content-viewer {
  min-height: 400px;
  max-height: 60vh;
  overflow: auto;
  background-color: #f5f7fa;
  border-radius: 4px;
  padding: 16px;
}

.markdown-content pre,
.json-content pre {
  margin: 0;
  white-space: pre-wrap;
  word-wrap: break-word;
  font-family: 'Monaco', 'Menlo', 'Ubuntu Mono', monospace;
  font-size: 13px;
  line-height: 1.6;
  color: #303133;
}

.json-content pre {
  color: #606266;
}
</style>
