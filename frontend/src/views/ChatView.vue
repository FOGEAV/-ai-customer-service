<template>
  <div class="chat-container">
    <!-- 左侧会话列表 -->
    <div class="session-sidebar">
      <div class="sidebar-header">
        <h3>对话历史</h3>
        <el-button size="small" type="primary" @click="createSession">
          <el-icon><Plus /></el-icon>
          新对话
        </el-button>
      </div>
      <div class="session-list">
        <div
          v-for="session in sessions"
          :key="session.sessionId"
          :class="['session-item', { active: session.sessionId === sessionId }]"
          @click="switchSession(session.sessionId)"
        >
          <div class="session-title">{{ session.lastMessage || '新对话' }}</div>
          <div class="session-meta">
            <span>{{ session.messageCount }} 条消息</span>
            <span>{{ formatTime(session.lastMessageTime) }}</span>
          </div>
          <el-button
            class="delete-btn"
            size="small"
            type="danger"
            :icon="Delete"
            @click.stop="deleteSession(session.sessionId)"
          />
        </div>
        <div v-if="sessions.length === 0" class="empty-sessions">
          暂无对话记录
        </div>
      </div>
    </div>

    <!-- 右侧对话区域 -->
    <div class="chat-main">
      <!-- 顶部栏 -->
      <div class="chat-header">
        <h2>智能对话</h2>
        <div class="header-actions">
          <el-select v-model="currentProvider" placeholder="选择模型" size="small" @change="switchProvider">
            <el-option
              v-for="provider in providers"
              :key="provider"
              :label="provider"
              :value="provider"
            />
          </el-select>
        </div>
      </div>

      <!-- 消息列表 -->
      <div class="message-list" ref="messageListRef">
        <div v-if="messages.length === 0" class="empty-state">
          <el-icon :size="64" color="#c0c4cc"><ChatDotRound /></el-icon>
          <p>开始一个新的对话</p>
        </div>
        <div
          v-for="(msg, index) in messages"
          :key="index"
          :class="['message-item', isUserMessage(msg) ? 'user' : 'assistant']"
        >
          <div class="message-avatar">
            <el-avatar :size="36">
              {{ isUserMessage(msg) ? '我' : 'AI' }}
            </el-avatar>
          </div>
          <div class="message-content">
            <div
              class="message-text"
              :class="{ 'markdown-body': !isUserMessage(msg) }"
              v-html="!isUserMessage(msg) ? renderMarkdown(msg.content) : msg.content"
            ></div>
            <div class="message-time">{{ formatTime(msg.createdAt) }}</div>
          </div>
        </div>
        <div v-if="loading" class="message-item assistant">
          <div class="message-avatar">
            <el-avatar :size="36">AI</el-avatar>
          </div>
          <div class="message-content">
            <div class="message-text">{{ streamingContent || '思考中...' }}</div>
          </div>
        </div>
      </div>

      <!-- 输入区域 -->
      <div class="input-area">
        <el-input
          v-model="inputMessage"
          type="textarea"
          :rows="3"
          placeholder="输入消息... (Ctrl + Enter 发送)"
          resize="none"
          @keydown.enter.ctrl="sendMessage"
        />
        <div class="input-actions">
          <span class="tip">Ctrl + Enter 发送</span>
          <el-button type="primary" :loading="loading" @click="sendMessage">
            发送
          </el-button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, nextTick } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Delete } from '@element-plus/icons-vue'
import axios from 'axios'

const messageListRef = ref(null)
const messages = ref([])
const sessions = ref([])
const inputMessage = ref('')
const loading = ref(false)
const streamingContent = ref('')
const sessionId = ref('')
const providers = ref([])
const currentProvider = ref('')
let currentEventSource = null

// 加载会话列表
const loadSessions = async () => {
  try {
    const res = await axios.get('/api/chat/sessions')
    sessions.value = res.data.data
  } catch (e) {
    console.error('加载会话列表失败', e)
  }
}

// 创建新会话
const createSession = async () => {
  try {
    const res = await axios.post('/api/chat/session')
    sessionId.value = res.data.data
    messages.value = []
    loadSessions()
  } catch (e) {
    ElMessage.error('创建会话失败')
  }
}

// 切换会话
const switchSession = async (id) => {
  // 关闭正在进行的 SSE 连接
  if (currentEventSource) {
    currentEventSource.close()
    currentEventSource = null
  }
  loading.value = false
  streamingContent.value = ''

  sessionId.value = id
  try {
    const res = await axios.get(`/api/chat/history?sessionId=${id}`)
    messages.value = res.data.data
    scrollToBottom()
  } catch (e) {
    ElMessage.error('加载历史消息失败')
  }
}

// 删除会话
const deleteSession = async (id) => {
  try {
    await ElMessageBox.confirm('确定删除该对话？', '提示', { type: 'warning' })
    await axios.delete(`/api/chat/session/${id}`)
    ElMessage.success('删除成功')
    if (sessionId.value === id) {
      sessionId.value = ''
      messages.value = []
    }
    loadSessions()
  } catch (e) {
    if (e !== 'cancel') ElMessage.error('删除失败')
  }
}

// 发送消息（SSE 流式）
const sendMessage = async () => {
  if (!inputMessage.value.trim() || loading.value) return

  // 如果没有会话，先创建
  if (!sessionId.value) {
    await createSession()
  }

  const userMessage = inputMessage.value.trim()
  inputMessage.value = ''

  // 添加用户消息
  messages.value.push({
    role: 'user',
    content: userMessage,
    createdAt: new Date()
  })

  scrollToBottom()
  loading.value = true
  streamingContent.value = ''

  try {
    const eventSource = new EventSource(
      `/api/chat/stream?message=${encodeURIComponent(userMessage)}&sessionId=${sessionId.value}`
    )
    currentEventSource = eventSource

    let fullResponse = ''

    eventSource.onmessage = (event) => {
      const data = event.data
      if (data === '[DONE]') {
        eventSource.close()
        messages.value.push({
          role: 'assistant',
          content: fullResponse,
          createdAt: new Date()
        })
        loading.value = false
        streamingContent.value = ''
        scrollToBottom()
        loadSessions()
        return
      }
      fullResponse += data
      streamingContent.value = fullResponse
      scrollToBottom()
    }

    eventSource.onerror = (error) => {
      console.error('SSE error:', error)
      eventSource.close()
      loading.value = false

      if (streamingContent.value) {
        messages.value.push({
          role: 'assistant',
          content: streamingContent.value,
          createdAt: new Date()
        })
        streamingContent.value = ''
      } else {
        messages.value.push({
          role: 'assistant',
          content: '抱歉，发生了错误，请稍后重试。',
          createdAt: new Date()
        })
      }
      scrollToBottom()
    }
  } catch (e) {
    ElMessage.error('发送失败')
    loading.value = false
  }
}

// 切换模型
const switchProvider = async (provider) => {
  try {
    await axios.post('/api/llm/switch', { provider })
    ElMessage.success('已切换到 ' + provider)
  } catch (e) {
    ElMessage.error('切换失败')
  }
}

// 获取可用模型
const loadProviders = async () => {
  try {
    const res = await axios.get('/api/llm/providers')
    providers.value = res.data.data.map(p => p.name)
    if (providers.value.length > 0) {
      currentProvider.value = providers.value[0]
    }
  } catch (e) {
    console.error('加载模型列表失败', e)
  }
}

// 判断是否为用户消息
const isUserMessage = (msg) => {
  return msg.role?.toLowerCase() === 'user'
}

// Markdown 渲染
const md = window.markdownit({
  html: false,
  breaks: true,
  linkify: true
})

const renderMarkdown = (text) => {
  if (!text) return ''
  return md.render(text)
}

const scrollToBottom = () => {
  nextTick(() => {
    if (messageListRef.value) {
      messageListRef.value.scrollTop = messageListRef.value.scrollHeight
    }
  })
}

const formatTime = (date) => {
  if (!date) return ''
  const d = new Date(date)
  const now = new Date()
  const diff = now - d

  if (diff < 60000) return '刚刚'
  if (diff < 3600000) return Math.floor(diff / 60000) + '分钟前'
  if (diff < 86400000) return Math.floor(diff / 3600000) + '小时前'
  return d.toLocaleDateString('zh-CN')
}

onMounted(() => {
  loadSessions()
  loadProviders()
})
</script>

<style scoped>
.chat-container {
  display: flex;
  height: 100vh;
  background: #fff;
}

/* 左侧会话列表 */
.session-sidebar {
  width: 280px;
  background: #f5f7fa;
  border-right: 1px solid #e4e7ed;
  display: flex;
  flex-direction: column;
}

.sidebar-header {
  padding: 16px;
  display: flex;
  justify-content: space-between;
  align-items: center;
  border-bottom: 1px solid #e4e7ed;
}

.sidebar-header h3 {
  font-size: 16px;
  font-weight: 500;
  margin: 0;
}

.session-list {
  flex: 1;
  overflow-y: auto;
  padding: 8px;
}

.session-item {
  padding: 12px;
  border-radius: 8px;
  cursor: pointer;
  margin-bottom: 4px;
  position: relative;
}

.session-item:hover {
  background: #e8eaed;
}

.session-item.active {
  background: #d0e3ff;
}

.session-title {
  font-size: 14px;
  color: #303133;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  padding-right: 24px;
}

.session-meta {
  display: flex;
  justify-content: space-between;
  font-size: 12px;
  color: #909399;
  margin-top: 4px;
}

.delete-btn {
  position: absolute;
  right: 8px;
  top: 50%;
  transform: translateY(-50%);
  opacity: 0;
  transition: opacity 0.2s;
}

.session-item:hover .delete-btn {
  opacity: 1;
}

.empty-sessions {
  text-align: center;
  color: #909399;
  padding: 40px 0;
  font-size: 14px;
}

/* 右侧对话区域 */
.chat-main {
  flex: 1;
  display: flex;
  flex-direction: column;
}

.chat-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 12px 20px;
  border-bottom: 1px solid #e4e7ed;
}

.chat-header h2 {
  font-size: 16px;
  font-weight: 500;
  margin: 0;
}

.message-list {
  flex: 1;
  overflow-y: auto;
  padding: 20px;
}

.empty-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  height: 100%;
  color: #909399;
}

.empty-state p {
  margin-top: 16px;
  font-size: 14px;
}

.message-item {
  display: flex;
  gap: 12px;
  margin-bottom: 20px;
}

.message-item.user {
  flex-direction: row-reverse;
}

.message-item.user .message-content {
  align-items: flex-end;
}

.message-content {
  display: flex;
  flex-direction: column;
  max-width: 70%;
}

.message-text {
  padding: 12px 16px;
  border-radius: 8px;
  font-size: 14px;
  line-height: 1.6;
  word-break: break-word;
  white-space: pre-wrap;
}

.message-item.user .message-text {
  background: #409eff;
  color: #fff;
}

.message-item.assistant .message-text {
  background: #f4f4f5;
  color: #303133;
}

.message-time {
  margin-top: 4px;
  font-size: 12px;
  color: #909399;
}

.input-area {
  padding: 16px 20px;
  border-top: 1px solid #e4e7ed;
}

.input-actions {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-top: 8px;
}

.tip {
  font-size: 12px;
  color: #909399;
}

/* Markdown 样式 */
.markdown-body :deep(p) {
  margin: 8px 0;
}

.markdown-body :deep(ul),
.markdown-body :deep(ol) {
  padding-left: 20px;
  margin: 8px 0;
}

.markdown-body :deep(code) {
  background: #f5f5f5;
  padding: 2px 6px;
  border-radius: 4px;
  font-size: 13px;
}

.markdown-body :deep(pre) {
  background: #282c34;
  color: #abb2bf;
  padding: 12px;
  border-radius: 6px;
  overflow-x: auto;
  margin: 8px 0;
}

.markdown-body :deep(pre code) {
  background: transparent;
  color: inherit;
  padding: 0;
}

.markdown-body :deep(table) {
  border-collapse: collapse;
  margin: 8px 0;
}

.markdown-body :deep(th),
.markdown-body :deep(td) {
  border: 1px solid #e4e7ed;
  padding: 8px 12px;
}

.markdown-body :deep(th) {
  background: #f5f7fa;
}

.markdown-body :deep(blockquote) {
  border-left: 4px solid #409eff;
  padding-left: 12px;
  margin: 8px 0;
  color: #606266;
}

.markdown-body :deep(h1),
.markdown-body :deep(h2),
.markdown-body :deep(h3) {
  margin: 12px 0 8px;
}
</style>
