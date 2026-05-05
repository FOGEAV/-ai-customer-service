<template>
  <div class="knowledge-container">
    <div class="page-header">
      <h2>知识库管理</h2>
      <el-button type="primary" @click="showCreateDialog = true">
        <el-icon><Plus /></el-icon>
        创建知识库
      </el-button>
    </div>

    <!-- 知识库列表 -->
    <el-table :data="knowledgeBases" stripe>
      <el-table-column prop="id" label="ID" width="80" />
      <el-table-column prop="name" label="名称" />
      <el-table-column prop="description" label="描述" />
      <el-table-column prop="createdAt" label="创建时间" width="180">
        <template #default="{ row }">
          {{ formatDate(row.createdAt) }}
        </template>
      </el-table-column>
      <el-table-column label="操作" width="280">
        <template #default="{ row }">
          <el-button size="small" @click="openUploadDialog(row)">
            <el-icon><Upload /></el-icon>
            上传文档
          </el-button>
          <el-button size="small" @click="viewDocuments(row)">
            <el-icon><Document /></el-icon>
            查看文档
          </el-button>
          <el-button size="small" type="danger" @click="deleteKnowledgeBase(row)">
            <el-icon><Delete /></el-icon>
          </el-button>
        </template>
      </el-table-column>
    </el-table>

    <!-- 创建知识库对话框 -->
    <el-dialog v-model="showCreateDialog" title="创建知识库" width="500px">
      <el-form :model="createForm" label-width="80px">
        <el-form-item label="名称" required>
          <el-input v-model="createForm.name" placeholder="请输入知识库名称" />
        </el-form-item>
        <el-form-item label="描述">
          <el-input
            v-model="createForm.description"
            type="textarea"
            :rows="3"
            placeholder="请输入描述"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showCreateDialog = false">取消</el-button>
        <el-button type="primary" :loading="creating" @click="createKnowledgeBase">
          创建
        </el-button>
      </template>
    </el-dialog>

    <!-- 上传文档对话框 -->
    <el-dialog v-model="showUploadDialog" title="上传文档" width="500px">
      <div class="upload-info">
        <p>知识库：<strong>{{ currentKb?.name }}</strong></p>
        <p>支持格式：PDF、Word、Markdown、TXT</p>
      </div>
      <el-upload
        ref="uploadRef"
        drag
        :auto-upload="false"
        :limit="5"
        accept=".pdf,.doc,.docx,.md,.txt"
        :on-change="handleFileChange"
      >
        <el-icon :size="48"><Upload /></el-icon>
        <div class="el-upload__text">
          拖拽文件到此处，或 <em>点击上传</em>
        </div>
      </el-upload>
      <template #footer>
        <el-button @click="showUploadDialog = false">取消</el-button>
        <el-button type="primary" :loading="uploading" @click="uploadDocuments">
          上传
        </el-button>
      </template>
    </el-dialog>

    <!-- 文档列表对话框 -->
    <el-dialog v-model="showDocumentDialog" :title="currentKb?.name + ' - 文档列表'" width="700px">
      <el-table :data="documents" stripe>
        <el-table-column prop="id" label="ID" width="80" />
        <el-table-column prop="name" label="文件名" />
        <el-table-column prop="status" label="状态" width="120">
          <template #default="{ row }">
            <el-tag :type="getStatusType(row.status)">
              {{ getStatusText(row.status) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="chunkCount" label="切片数" width="100" />
        <el-table-column label="操作" width="180">
          <template #default="{ row }">
            <el-button size="small" @click="previewDocument(row)">
              预览
            </el-button>
            <el-button size="small" type="danger" @click="deleteDocument(row)">
              删除
            </el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-dialog>

    <!-- 文档预览对话框 -->
    <el-dialog v-model="showPreviewDialog" :title="previewDoc?.name" width="700px">
      <div class="preview-content">
        <div class="preview-meta">
          <el-tag :type="getStatusType(previewDoc?.status)">{{ getStatusText(previewDoc?.status) }}</el-tag>
          <span>切片数：{{ previewDoc?.chunkCount }}</span>
        </div>
        <div class="preview-text" v-loading="previewLoading">
          <pre>{{ previewContent }}</pre>
        </div>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import axios from 'axios'

const knowledgeBases = ref([])
const documents = ref([])
const showCreateDialog = ref(false)
const showUploadDialog = ref(false)
const showDocumentDialog = ref(false)
const showPreviewDialog = ref(false)
const previewLoading = ref(false)
const previewContent = ref('')
const creating = ref(false)
const uploading = ref(false)
const currentKb = ref(null)
const previewDoc = ref(null)
const selectedFiles = ref([])

const createForm = ref({
  name: '',
  description: ''
})

// 加载知识库列表
const loadKnowledgeBases = async () => {
  try {
    const res = await axios.get('/api/knowledge/base/list')
    knowledgeBases.value = res.data.data
  } catch (e) {
    ElMessage.error('加载知识库列表失败')
  }
}

// 创建知识库
const createKnowledgeBase = async () => {
  if (!createForm.value.name) {
    ElMessage.warning('请输入名称')
    return
  }
  creating.value = true
  try {
    await axios.post('/api/knowledge/base', createForm.value)
    ElMessage.success('创建成功')
    showCreateDialog.value = false
    createForm.value = { name: '', description: '' }
    loadKnowledgeBases()
  } catch (e) {
    ElMessage.error('创建失败')
  } finally {
    creating.value = false
  }
}

// 打开上传对话框
const openUploadDialog = (kb) => {
  currentKb.value = kb
  selectedFiles.value = []
  showUploadDialog.value = true
}

// 文件选择
const handleFileChange = (file) => {
  selectedFiles.value.push(file.raw)
}

// 上传文档
const uploadDocuments = async () => {
  if (selectedFiles.value.length === 0) {
    ElMessage.warning('请选择文件')
    return
  }
  uploading.value = true
  try {
    for (const file of selectedFiles.value) {
      const formData = new FormData()
      formData.append('kbId', currentKb.value.id)
      formData.append('file', file)
      await axios.post('/api/knowledge/document/upload', formData)
    }
    ElMessage.success('上传成功')
    showUploadDialog.value = false
    loadKnowledgeBases()
    // 自动打开文档列表
    viewDocuments(currentKb.value)
  } catch (e) {
    ElMessage.error('上传失败')
  } finally {
    uploading.value = false
  }
}

// 查看文档
const viewDocuments = async (kb) => {
  currentKb.value = kb
  try {
    const res = await axios.get(`/api/knowledge/document/list?kbId=${kb.id}`)
    documents.value = res.data.data
    showDocumentDialog.value = true
  } catch (e) {
    ElMessage.error('加载文档列表失败')
  }
}

// 删除知识库
const deleteKnowledgeBase = async (kb) => {
  try {
    await ElMessageBox.confirm('确定删除该知识库？所有文档将被删除。', '提示', { type: 'warning' })
    await axios.delete(`/api/knowledge/base/${kb.id}`)
    ElMessage.success('删除成功')
    loadKnowledgeBases()
  } catch (e) {
    if (e !== 'cancel') ElMessage.error('删除失败')
  }
}

// 预览文档
const previewDocument = async (doc) => {
  previewDoc.value = doc
  previewContent.value = ''
  showPreviewDialog.value = true
  previewLoading.value = true
  try {
    const res = await axios.get(`/api/knowledge/document/${doc.id}/content`)
    previewContent.value = res.data.data
  } catch (e) {
    previewContent.value = '加载失败: ' + (e.response?.data?.message || e.message)
  } finally {
    previewLoading.value = false
  }
}

// 删除文档
const deleteDocument = async (doc) => {
  try {
    await ElMessageBox.confirm('确定删除该文档？', '提示', { type: 'warning' })
    await axios.delete(`/api/knowledge/document/${doc.id}`)
    ElMessage.success('删除成功')
    viewDocuments(currentKb.value)
  } catch (e) {
    if (e !== 'cancel') ElMessage.error('删除失败')
  }
}

// 状态样式
const getStatusType = (status) => {
  const map = { PENDING: 'info', PROCESSING: 'warning', COMPLETED: 'success', FAILED: 'danger' }
  return map[status] || 'info'
}

const getStatusText = (status) => {
  const map = { PENDING: '待处理', PROCESSING: '处理中', COMPLETED: '已完成', FAILED: '失败' }
  return map[status] || status
}

const formatDate = (date) => {
  if (!date) return ''
  return new Date(date).toLocaleString('zh-CN')
}

onMounted(() => {
  loadKnowledgeBases()
})
</script>

<style scoped>
.knowledge-container {
  padding: 20px;
}

.page-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
}

.page-header h2 {
  font-size: 18px;
  font-weight: 500;
}

.upload-info {
  margin-bottom: 16px;
  color: #606266;
  font-size: 14px;
}

.upload-info p {
  margin: 4px 0;
}

.preview-content {
  min-height: 200px;
}

.preview-meta {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 16px;
  padding-bottom: 12px;
  border-bottom: 1px solid #e4e7ed;
}

.preview-text {
  color: #606266;
  line-height: 1.6;
  min-height: 200px;
}

.preview-text pre {
  white-space: pre-wrap;
  word-wrap: break-word;
  font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif;
  font-size: 14px;
  background: #f5f7fa;
  padding: 16px;
  border-radius: 8px;
  max-height: 500px;
  overflow-y: auto;
}
</style>
