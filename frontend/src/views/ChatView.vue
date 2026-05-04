<template>
  <div class="chat-container">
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
        <el-button size="small" @click="createSession">
          <el-icon><Plus /></el-icon>
          新对话
        </el-button>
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
        :class="['message-item', msg.role === 'user' ? 'user' : 'assistant']"
      >
        <div class="message-avatar">
          <el-avatar :size="36">
            {{ msg.role === 'user' ? '我' : 'AI' }}
          </el-avatar>
        </div>
        <div class="message-content">
          <div class="message-text">{{ msg.content }}</div>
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
        placeholder="输入消息..."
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
</template>

<script setup>
import { ref, onMounted, nextTick } from 'vue'
import { ElMessage } from 'element-plus'
import axios from 'axios'

const messageListRef = ref(null)
const messages = ref([])
const inputMessage = ref('')
const loading = ref(false)
const streamingContent = ref('')
const sessionId = ref('')
const providers = ref([])
const currentProvider = ref('')

// 创建新会话
const createSession = async () => {
  try {
    const res = await axios.post('/api/chat/session')
    sessionId.value = res.data.data
    messages.value = []
  } catch (e) {
    ElMessage.error('创建会话失败')
  }
}

// 发送消息（SSE 流式）
const sendMessage = async () => {
  if (!inputMessage.value.trim() || loading.value) return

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
    // 使用 SSE 流式请求
    const eventSource = new EventSource(
      `/api/chat/stream?message=${encodeURIComponent(userMessage)}&sessionId=${sessionId.value}`
    )

    let fullResponse = ''

    eventSource.onmessage = (event) => {
      const data = event.data
      if (data === '[DONE]') {
        eventSource.close()
        // 添加完整回复
        messages.value.push({
          role: 'assistant',
          content: fullResponse,
          createdAt: new Date()
        })
        loading.value = false
        streamingContent.value = ''
        scrollToBottom()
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

      // 如果有部分内容，仍然显示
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
    messages.value.push({
      role: 'assistant',
      content: '抱歉，发生了错误，请稍后重试。',
      createdAt: new Date()
    })
    scrollToBottom()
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

// 滚动到底部
const scrollToBottom = () => {
  nextTick(() => {
    if (messageListRef.value) {
      messageListRef.value.scrollTop = messageListRef.value.scrollHeight
    }
  })
}

// 格式化时间
const formatTime = (date) => {
  if (!date) return ''
  const d = new Date(date)
  return d.toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit' })
}

onMounted(() => {
  createSession()
  loadProviders()
})
</script>

<style scoped>
.chat-container {
  display: flex;
  flex-direction: column;
  height: 100vh;
  background: #fff;
}

.chat-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 12px 20px;
  border-bottom: 1px solid #e4e7ed;
  background: #fff;
}

.chat-header h2 {
  font-size: 16px;
  font-weight: 500;
}

.header-actions {
  display: flex;
  gap: 12px;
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
  background: #fff;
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
</style>
