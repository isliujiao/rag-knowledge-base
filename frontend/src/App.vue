<template>
  <div class="app-layout">
    <!-- 左侧边栏 -->
    <aside class="sidebar" :class="{ collapsed: sidebarCollapsed }">
      <div class="sidebar-header">
        <div class="logo">
          <div class="logo-icon">
            <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="white" stroke-width="2">
              <path d="M22 19a2 2 0 0 1-2 2H4a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h5l2 3h9a2 2 0 0 1 2 2z"/>
              <circle cx="12" cy="13" r="3"/>
            </svg>
          </div>
          <div v-if="!sidebarCollapsed" class="logo-text">
            <span class="logo-title">知识库问答</span>
            <span class="logo-sub">RAG · LangChain4j</span>
          </div>
        </div>
        <button class="collapse-btn" @click="sidebarCollapsed = !sidebarCollapsed">
          <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <polyline :points="sidebarCollapsed ? '9 18 15 12 9 6' : '15 18 9 12 15 6'"/>
          </svg>
        </button>
      </div>

      <div v-if="!sidebarCollapsed" class="sidebar-content">
        <!-- 文档配置 -->
        <DocConfig
          v-model="docsPath"
          @indexed="onIndexed"
        />

        <!-- 系统信息 -->
        <div class="sidebar-section">
          <div class="section-label">系统信息</div>
          <div class="info-card">
            <div class="info-row">
              <span class="info-key">后端</span>
              <span class="info-val" :class="backendStatus">{{ backendStatusText }}</span>
            </div>
            <div class="info-row">
              <span class="info-key">文档已索引</span>
              <span class="info-val">{{ indexedCount }} 个</span>
            </div>
            <div class="info-row">
              <span class="info-key">对话轮次</span>
              <span class="info-val">{{ roundCount }}</span>
            </div>
          </div>
        </div>

        <!-- 快速示例 -->
        <div class="sidebar-section">
          <div class="section-label">示例问题</div>
          <div class="examples">
            <div
              v-for="q in exampleQuestions"
              :key="q"
              class="example-chip"
              @click="sendExample(q)"
            >{{ q }}</div>
          </div>
        </div>
      </div>
    </aside>

    <!-- 主聊天区域 -->
    <main class="chat-main">
      <div class="chat-header">
        <h1 class="chat-title">
          <span>知识库问答</span>
          <span class="chat-badge">RAG</span>
        </h1>
        <div class="header-actions">
          <button class="action-btn" @click="clearChat" title="清空对话">
            <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
              <polyline points="3 6 5 6 21 6"/>
              <path d="M19 6v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V6m3 0V4a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2"/>
            </svg>
          </button>
          <button class="action-btn" :class="{ active: streamMode }" @click="streamMode = !streamMode" title="流式输出">
            <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
              <polyline points="22 12 18 12 15 21 9 3 6 12 2 12"/>
            </svg>
          </button>
        </div>
      </div>

      <!-- 消息列表 -->
      <div class="messages-container" ref="messagesContainer">
        <!-- 欢迎界面 -->
        <div v-if="messages.length === 0" class="welcome">
          <div class="welcome-icon">
            <svg width="48" height="48" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5">
              <path d="M22 19a2 2 0 0 1-2 2H4a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h5l2 3h9a2 2 0 0 1 2 2z"/>
              <path d="M12 11v5M9.5 13.5L12 11l2.5 2.5"/>
            </svg>
          </div>
          <h2 class="welcome-title">RAG 知识库问答系统</h2>
          <p class="welcome-desc">
            基于检索增强生成（RAG）技术<br/>
            先在左侧配置并索引你的文档库，然后开始提问
          </p>
          <div class="welcome-steps">
            <div class="step">
              <div class="step-num">1</div>
              <div class="step-text">配置文档库路径</div>
            </div>
            <div class="step-arrow">→</div>
            <div class="step">
              <div class="step-num">2</div>
              <div class="step-text">点击「开始索引」</div>
            </div>
            <div class="step-arrow">→</div>
            <div class="step">
              <div class="step-num">3</div>
              <div class="step-text">输入问题开始问答</div>
            </div>
          </div>
        </div>

        <!-- 消息列表 -->
        <div v-else class="messages-list">
          <ChatMessage
            v-for="msg in messages"
            :key="msg.id"
            :message="msg"
          />
        </div>
      </div>

      <!-- 输入区域 -->
      <div class="input-area">
        <div class="input-wrapper">
          <textarea
            v-model="inputText"
            class="chat-input"
            placeholder="输入你的问题... (Enter 发送, Shift+Enter 换行)"
            :disabled="sending"
            @keydown.enter.prevent="handleEnter"
            @input="adjustHeight"
            ref="inputRef"
            rows="1"
          ></textarea>
          <button
            class="send-btn"
            :disabled="!inputText.trim() || sending"
            @click="handleSend"
          >
            <span v-if="sending" class="spinner-white"></span>
            <svg v-else width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
              <line x1="22" y1="2" x2="11" y2="13"/>
              <polygon points="22 2 15 22 11 13 2 9 22 2"/>
            </svg>
          </button>
        </div>
        <div class="input-hint">
          <span>基于文档库 <strong>{{ docsPath || '(未配置)' }}</strong> 回答</span>
          <span v-if="sending" class="generating-hint">
            <span class="dot-pulse"></span> AI 正在生成...
          </span>
        </div>
      </div>
    </main>
  </div>
</template>

<script setup>
import { ref, nextTick, onMounted } from 'vue'
import DocConfig from './components/DocConfig.vue'
import ChatMessage from './components/ChatMessage.vue'
import { ask, getStreamUrl, getStatus } from './api/index.js'

const sidebarCollapsed = ref(false)
const docsPath = ref('')
const messages = ref([])
const inputText = ref('')
const sending = ref(false)
const streamMode = ref(true)
const messagesContainer = ref(null)
const inputRef = ref(null)
const indexedCount = ref(0)
const roundCount = ref(0)
const backendStatus = ref('unknown')
const backendStatusText = ref('检测中...')

const exampleQuestions = ref([
  '文档的主要内容是什么?',
  '有哪些关键概念?',
  '请总结一下核心要点',
  '有哪些注意事项?'
])

let msgIdCounter = 0

const onIndexed = (path) => {
  docsPath.value = path
  indexedCount.value++
  addSystemMessage(`文档库索引完成，路径: ${path}`)
}

const addSystemMessage = (text) => {
  messages.value.push({
    id: ++msgIdCounter,
    role: 'assistant',
    content: `> 系统提示: ${text}`,
    timestamp: Date.now()
  })
  scrollToBottom()
}

const handleEnter = (e) => {
  if (e.shiftKey) {
    inputText.value += '\n'
  } else {
    handleSend()
  }
}

const adjustHeight = () => {
  const el = inputRef.value
  if (el) {
    el.style.height = 'auto'
    el.style.height = Math.min(el.scrollHeight, 160) + 'px'
  }
}

const handleSend = async () => {
  const text = inputText.value.trim()
  if (!text || sending.value) return

  inputText.value = ''
  if (inputRef.value) inputRef.value.style.height = 'auto'
  sending.value = true
  roundCount.value++

  // 添加用户消息
  messages.value.push({
    id: ++msgIdCounter,
    role: 'user',
    content: text,
    timestamp: Date.now()
  })

  // 添加AI占位消息
  const aiMsgId = ++msgIdCounter
  messages.value.push({
    id: aiMsgId,
    role: 'assistant',
    content: '',
    loading: true,
    streaming: false,
    sources: [],
    timestamp: Date.now()
  })

  await scrollToBottom()

  try {
    if (streamMode.value) {
      await doStreamChat(text, aiMsgId)
    } else {
      await doNormalChat(text, aiMsgId)
    }
  } catch (e) {
    updateMsg(aiMsgId, { content: '请求失败: ' + (e.message || '未知错误'), loading: false })
  } finally {
    sending.value = false
    await scrollToBottom()
  }
}

const doNormalChat = async (question, aiMsgId) => {
  const { data } = await ask(question, docsPath.value)
  updateMsg(aiMsgId, {
    content: data.answer,
    sources: data.sources || [],
    loading: false
  })
}

const doStreamChat = async (question, aiMsgId) => {
  return new Promise((resolve, reject) => {
    const url = getStreamUrl(question)
    const es = new EventSource(url)

    updateMsg(aiMsgId, { loading: false, streaming: true })

    let fullContent = ''
    let sources = []

    es.onmessage = async (event) => {
      const data = event.data

      if (data === '[DONE]') {
        updateMsg(aiMsgId, { content: fullContent, streaming: false, sources })
        es.close()
        resolve()
        return
      }

      if (data.startsWith('[ERROR]')) {
        const errMsg = data.replace('[ERROR]', '').replace('[/ERROR]', '')
        updateMsg(aiMsgId, { content: '错误: ' + errMsg, streaming: false })
        es.close()
        reject(new Error(errMsg))
        return
      }

      if (data.startsWith('[SOURCES]')) {
        try {
          const jsonStr = data.replace('[SOURCES]', '').replace('[/SOURCES]', '')
          sources = JSON.parse(jsonStr)
        } catch { /* ignore */ }
        return
      }

      fullContent += data
      updateMsg(aiMsgId, { content: fullContent })
      await scrollToBottom()
    }

    es.onerror = (err) => {
      es.close()
      if (!fullContent) {
        updateMsg(aiMsgId, { content: '连接失败，请检查后端服务是否运行', streaming: false })
        reject(new Error('SSE connection failed'))
      } else {
        updateMsg(aiMsgId, { streaming: false })
        resolve()
      }
    }
  })
}

const updateMsg = (id, patch) => {
  const idx = messages.value.findIndex(m => m.id === id)
  if (idx !== -1) {
    messages.value[idx] = { ...messages.value[idx], ...patch }
  }
}

const scrollToBottom = async () => {
  await nextTick()
  if (messagesContainer.value) {
    messagesContainer.value.scrollTop = messagesContainer.value.scrollHeight
  }
}

const clearChat = () => {
  messages.value = []
  roundCount.value = 0
}

const sendExample = (q) => {
  inputText.value = q
  nextTick(() => inputRef.value?.focus())
}

const checkBackend = async () => {
  try {
    await getStatus()
    backendStatus.value = 'online'
    backendStatusText.value = '在线'
  } catch {
    backendStatus.value = 'offline'
    backendStatusText.value = '未连接'
  }
}

onMounted(() => {
  checkBackend()
  inputRef.value?.focus()
})
</script>

<style scoped>
.app-layout {
  display: flex;
  height: 100vh;
  overflow: hidden;
  background: var(--surface-tertiary);
}

/* ===== Sidebar ===== */
.sidebar {
  width: 300px;
  min-width: 300px;
  background: var(--surface);
  border-right: 1px solid var(--border);
  display: flex;
  flex-direction: column;
  transition: width 0.25s ease, min-width 0.25s ease;
  overflow: hidden;
}

.sidebar.collapsed {
  width: 60px;
  min-width: 60px;
}

.sidebar-header {
  padding: 16px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  border-bottom: 1px solid var(--border);
  flex-shrink: 0;
}

.logo {
  display: flex;
  align-items: center;
  gap: 10px;
  overflow: hidden;
}

.logo-icon {
  width: 36px;
  height: 36px;
  background: var(--primary);
  border-radius: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.logo-text { overflow: hidden; }

.logo-title {
  display: block;
  font-weight: 700;
  font-size: 14px;
  white-space: nowrap;
}

.logo-sub {
  display: block;
  font-size: 11px;
  color: var(--text-muted);
  white-space: nowrap;
}

.collapse-btn {
  background: none;
  border: none;
  cursor: pointer;
  color: var(--text-muted);
  padding: 6px;
  border-radius: 6px;
  display: flex;
  flex-shrink: 0;
  transition: background 0.15s;
}

.collapse-btn:hover { background: var(--surface-tertiary); }

.sidebar-content {
  flex: 1;
  overflow-y: auto;
  padding: 16px;
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.sidebar-section { display: flex; flex-direction: column; gap: 8px; }

.section-label {
  font-size: 11px;
  font-weight: 700;
  color: var(--text-muted);
  text-transform: uppercase;
  letter-spacing: 0.5px;
}

.info-card {
  background: var(--surface-secondary);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  padding: 10px 12px;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.info-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-size: 12px;
}

.info-key { color: var(--text-secondary); }

.info-val {
  font-weight: 600;
  color: var(--text-primary);
}

.info-val.online { color: var(--success); }
.info-val.offline { color: var(--danger); }
.info-val.unknown { color: var(--text-muted); }

.examples { display: flex; flex-direction: column; gap: 6px; }

.example-chip {
  padding: 8px 12px;
  background: var(--surface-secondary);
  border: 1px solid var(--border);
  border-radius: var(--radius-sm);
  font-size: 12px;
  color: var(--text-secondary);
  cursor: pointer;
  transition: all 0.15s;
  line-height: 1.4;
}

.example-chip:hover {
  background: var(--primary-light);
  border-color: var(--primary);
  color: var(--primary);
}

/* ===== Chat Main ===== */
.chat-main {
  flex: 1;
  display: flex;
  flex-direction: column;
  overflow: hidden;
  min-width: 0;
}

.chat-header {
  padding: 16px 24px;
  background: var(--surface);
  border-bottom: 1px solid var(--border);
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-shrink: 0;
}

.chat-title {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 16px;
  font-weight: 700;
}

.chat-badge {
  padding: 2px 10px;
  background: var(--primary-light);
  color: var(--primary);
  border-radius: 20px;
  font-size: 11px;
  font-weight: 700;
}

.header-actions { display: flex; gap: 8px; }

.action-btn {
  width: 34px;
  height: 34px;
  background: none;
  border: 1px solid var(--border);
  border-radius: 8px;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  color: var(--text-secondary);
  transition: all 0.15s;
}

.action-btn:hover { background: var(--surface-secondary); color: var(--primary); }
.action-btn.active { background: var(--primary-light); color: var(--primary); border-color: var(--primary); }

/* ===== Messages ===== */
.messages-container {
  flex: 1;
  overflow-y: auto;
  padding: 24px;
}

.welcome {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  height: 100%;
  text-align: center;
  gap: 16px;
}

.welcome-icon {
  width: 80px;
  height: 80px;
  background: var(--primary-light);
  border-radius: 20px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: var(--primary);
}

.welcome-title {
  font-size: 22px;
  font-weight: 700;
  color: var(--text-primary);
}

.welcome-desc {
  font-size: 14px;
  color: var(--text-secondary);
  line-height: 1.7;
}

.welcome-steps {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-top: 8px;
  flex-wrap: wrap;
  justify-content: center;
}

.step {
  display: flex;
  align-items: center;
  gap: 8px;
  background: var(--surface);
  border: 1px solid var(--border);
  border-radius: var(--radius-md);
  padding: 10px 16px;
}

.step-num {
  width: 24px;
  height: 24px;
  background: var(--primary);
  color: white;
  border-radius: 50%;
  font-size: 12px;
  font-weight: 700;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.step-text { font-size: 13px; font-weight: 500; }
.step-arrow { color: var(--text-muted); font-size: 16px; }

.messages-list {
  display: flex;
  flex-direction: column;
  max-width: 860px;
  margin: 0 auto;
}

/* ===== Input Area ===== */
.input-area {
  padding: 16px 24px 20px;
  background: var(--surface);
  border-top: 1px solid var(--border);
  flex-shrink: 0;
}

.input-wrapper {
  display: flex;
  align-items: flex-end;
  gap: 10px;
  background: var(--surface-secondary);
  border: 1.5px solid var(--border);
  border-radius: var(--radius-lg);
  padding: 10px 12px;
  transition: border-color 0.15s;
  max-width: 860px;
  margin: 0 auto;
}

.input-wrapper:focus-within {
  border-color: var(--primary);
  background: var(--surface);
}

.chat-input {
  flex: 1;
  border: none;
  background: none;
  resize: none;
  outline: none;
  font-size: 14px;
  line-height: 1.6;
  color: var(--text-primary);
  font-family: inherit;
  min-height: 24px;
  max-height: 160px;
  overflow-y: auto;
}

.chat-input::placeholder { color: var(--text-muted); }
.chat-input:disabled { opacity: 0.7; }

.send-btn {
  width: 38px;
  height: 38px;
  background: var(--primary);
  border: none;
  border-radius: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  color: white;
  flex-shrink: 0;
  transition: background 0.15s;
}

.send-btn:hover:not(:disabled) { background: var(--primary-dark); }
.send-btn:disabled { opacity: 0.5; cursor: not-allowed; }

.input-hint {
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-size: 11px;
  color: var(--text-muted);
  margin-top: 6px;
  max-width: 860px;
  margin-left: auto;
  margin-right: auto;
}

.generating-hint {
  display: flex;
  align-items: center;
  gap: 6px;
  color: var(--primary);
}

.dot-pulse {
  width: 6px;
  height: 6px;
  background: var(--primary);
  border-radius: 50%;
  animation: pulse 1s infinite;
}

@keyframes pulse { 0%, 100% { transform: scale(1); opacity: 1; } 50% { transform: scale(1.4); opacity: 0.7; } }

.spinner-white {
  width: 16px;
  height: 16px;
  border: 2px solid rgba(255,255,255,0.3);
  border-top-color: white;
  border-radius: 50%;
  animation: spin 0.6s linear infinite;
}

@keyframes spin { to { transform: rotate(360deg); } }
</style>