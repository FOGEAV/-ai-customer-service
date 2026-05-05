<template>
  <div class="settings-container">
    <div class="page-header">
      <h2>模型配置</h2>
      <el-button type="primary" @click="showAddDialog = true">
        <el-icon><Plus /></el-icon>
        添加供应商
      </el-button>
    </div>

    <el-alert
      title="配置说明"
      type="info"
      :closable="false"
      show-icon
      style="margin-bottom: 20px;"
    >
      <template #default>
        配置 LLM 供应商的 API Key 和模型信息。所有供应商使用 OpenAI 兼容接口。
      </template>
    </el-alert>

    <!-- 供应商列表 -->
    <el-table :data="providers" stripe>
      <el-table-column prop="name" label="标识" width="120" />
      <el-table-column prop="displayName" label="名称" width="120" />
      <el-table-column prop="model" label="模型" width="150" />
      <el-table-column prop="baseUrl" label="请求地址" />
      <el-table-column label="API Key" width="160">
        <template #default="{ row }">
          {{ maskApiKey(row.apiKey) }}
        </template>
      </el-table-column>
      <el-table-column label="状态" width="120">
        <template #default="{ row }">
          <el-tag v-if="row.isDefault" type="success">当前使用</el-tag>
          <el-tag v-else type="info">-</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="280">
        <template #default="{ row }">
          <el-button size="small" @click="testConnection(row)">测试</el-button>
          <el-button size="small" @click="editProvider(row)">编辑</el-button>
          <el-button size="small" @click="setDefault(row)">设为默认</el-button>
          <el-button size="small" type="danger" @click="deleteProvider(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <!-- 添加/编辑对话框 -->
    <el-dialog
      v-model="showAddDialog"
      :title="editingProvider ? '编辑供应商' : '添加供应商'"
      width="600px"
    >
      <el-form :model="form" label-width="100px">
        <el-form-item label="选择模板">
          <el-select
            v-model="selectedTemplate"
            placeholder="选择预置模板（可选）"
            clearable
            @change="applyTemplate"
          >
            <el-option
              v-for="t in templates"
              :key="t.name"
              :label="t.displayName"
              :value="t.name"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="标识" required>
          <el-input v-model="form.name" placeholder="如：deepseek" />
        </el-form-item>
        <el-form-item label="显示名称" required>
          <el-input v-model="form.displayName" placeholder="如：DeepSeek" />
        </el-form-item>
        <el-form-item label="请求地址" required>
          <el-input v-model="form.baseUrl" placeholder="https://api.deepseek.com/v1" />
        </el-form-item>
        <el-form-item label="模型名称" required>
          <el-input v-model="form.model" placeholder="deepseek-chat" />
        </el-form-item>
        <el-form-item label="API Key" :required="!editingProvider">
          <el-input
            v-model="form.apiKey"
            type="password"
            show-password
            placeholder="sk-..."
          />
        </el-form-item>
        <el-form-item label="设为默认">
          <el-switch v-model="form.isDefault" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showAddDialog = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="saveProvider">
          保存
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import axios from 'axios'

const providers = ref([])
const templates = ref([])
const showAddDialog = ref(false)
const saving = ref(false)
const editingProvider = ref(null)
const selectedTemplate = ref('')

const form = ref({
  name: '',
  displayName: '',
  baseUrl: '',
  model: '',
  apiKey: '',
  isDefault: false
})

// 加载供应商列表
const loadProviders = async () => {
  try {
    const res = await axios.get('/api/llm/providers')
    providers.value = res.data.data
  } catch (e) {
    ElMessage.error('加载供应商列表失败')
  }
}

// 加载模板
const loadTemplates = async () => {
  try {
    const res = await axios.get('/api/llm/templates')
    templates.value = res.data.data
  } catch (e) {
    console.error('加载模板失败', e)
  }
}

// 应用模板
const applyTemplate = (templateName) => {
  const template = templates.value.find(t => t.name === templateName)
  if (template) {
    form.value.name = template.name
    form.value.displayName = template.displayName
    form.value.baseUrl = template.defaultBaseUrl
    form.value.model = template.defaultModel
  }
}

// 编辑供应商
const editProvider = (provider) => {
  editingProvider.value = provider
  form.value = {
    name: provider.name,
    displayName: provider.displayName,
    baseUrl: provider.baseUrl,
    model: provider.model,
    apiKey: '',  // 不回显
    isDefault: provider.isDefault
  }
  showAddDialog.value = true
}

// 保存供应商
const saveProvider = async () => {
  if (!form.value.name || !form.value.displayName || !form.value.baseUrl || !form.value.model) {
    ElMessage.warning('请填写必填项')
    return
  }
  saving.value = true
  try {
    await axios.post('/api/llm/providers', form.value)
    ElMessage.success('保存成功')
    showAddDialog.value = false
    editingProvider.value = null
    form.value = { name: '', displayName: '', baseUrl: '', model: '', apiKey: '', isDefault: false }
    loadProviders()
  } catch (e) {
    ElMessage.error('保存失败')
  } finally {
    saving.value = false
  }
}

// 设为默认
const setDefault = async (provider) => {
  try {
    await axios.post('/api/llm/providers', {
      ...provider,
      isDefault: true
    })
    ElMessage.success('已设为默认')
    loadProviders()
  } catch (e) {
    ElMessage.error('设置失败')
  }
}

// 删除供应商
const deleteProvider = async (provider) => {
  try {
    await ElMessageBox.confirm('确定删除该供应商？', '提示', { type: 'warning' })
    await axios.delete(`/api/llm/providers/${provider.id}`)
    ElMessage.success('删除成功')
    loadProviders()
  } catch (e) {
    if (e !== 'cancel') ElMessage.error('删除失败')
  }
}

// 测试连接
const testConnection = async (provider) => {
  try {
    ElMessage.info('正在测试连接...')
    // 先切换到该供应商
    await axios.post('/api/llm/switch', { provider: provider.name })
    // 测试连接
    const res = await axios.post('/api/llm/test')
    if (res.data.data) {
      ElMessage.success('连接成功：' + res.data.data.substring(0, 50))
    }
  } catch (e) {
    ElMessage.error('连接失败：' + (e.response?.data?.message || e.message))
  }
}

// 遮蔽 API Key
const maskApiKey = (key) => {
  if (!key) return '-'
  if (key.length <= 8) return '****'
  return key.substring(0, 4) + '****' + key.substring(key.length - 4)
}

onMounted(() => {
  loadProviders()
  loadTemplates()
})
</script>

<style scoped>
.settings-container {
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
</style>
