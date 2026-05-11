<template>
  <div class="message-item" :class="message.role">
    <!-- 头像 -->
    <div class="avatar">
      <template v-if="message.role === 'user'">
        <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
          <path d="M20 21v-2a4 4 0 0 0-4-4H8a4 4 0 0 0-4 4v2"/>
          <circle cx="12" cy="7" r="4"/>
        </svg>
      </template>
      <template v-else>
        <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
          <rect x="3" y="3" width="18" height="18" rx="3"/>
          <path d="M9 9h6M9 12h6M9 15h4"/>
        </svg>
      </template>
    </div>

    <div class="message-body">
      <!-- 角色名 -->
      <div class="message-role">
        {{ message.role === 'user' ? '你' : 'AI助手' }}
        <span v-if="message.timestamp" class="timestamp">{{ formatTime(message.timestamp) }}</span>
      </div>

      <!-- 消息内容 -->
      <div class="message-content">
        <!-- 用户消息 -->
        <div v-if="message.role === 'user'" class="user-text">{{ message.content }}</div>

        <!-- AI回答 -->
        <div v-else class="ai-text">
          <!-- 流式输出中显示光标 -->
          <div
            class="markdown-content"
            v-html="renderedContent"
          ></div>
          <span v-if="message.streaming" class="cursor-blink">|</span>

          <!-- 加载中状态 -->
          <div v-if="message.loading && !message.content" class="loading-dots">
            <span></span><span></span><span></span>
          </div>
        </div>
      </div>

      <!-- 来源引用 -->
      <div v-if="message.sources && message.sources.length > 0" class="sources">
        <div class="sources-header" @click="sourcesExpanded = !sourcesExpanded">
          <svg width="13" height="13" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <path d="M14.5 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V7.5L14.5 2z"/>
            <polyline points="14 2 14 8 20 8"/>
          </svg>
          <span>参考来源 ({{ message.sources.length }})</span>
          <svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"
               :style="{ transform: sourcesExpanded ? 'rotate(180deg)' : '', transition: 'transform 0.2s' }">
            <polyline points="6 9 12 15 18 9"/>
          </svg>
        </div>
        <transition name="fade">
          <div v-if="sourcesExpanded" class="sources-list">
            <div v-for="(src, i) in message.sources" :key="i" class="source-item">
              <div class="source-header">
                <span class="source-badge">{{ i + 1 }}</span>
                <span class="source-file">{{ src.file || src.fileName }}</span>
                <span class="source-score">相似度 {{ ((src.score || 0) * 100).toFixed(1) }}%</span>
              </div>
              <div v-if="src.content" class="source-content">{{ src.content }}</div>
            </div>
          </div>
        </transition>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed } from 'vue'
import { marked } from 'marked'

const props = defineProps({
  message: { type: Object, required: true }
})

const sourcesExpanded = ref(false)

const renderedContent = computed(() => {
  if (!props.message.content) return ''
  try {
    return marked.parse(props.message.content, { breaks: true, gfm: true })
  } catch {
    return props.message.content
  }
})

const formatTime = (ts) => {
  const d = new Date(ts)
  return d.toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit' })
}
</script>

<style scoped>
.message-item {
  display: flex;
  gap: 12px;
  padding: 16px 0;
  animation: fadeSlideIn 0.25s ease;
}

@keyframes fadeSlideIn {
  from { opacity: 0; transform: translateY(8px); }
  to { opacity: 1; transform: translateY(0); }
}

.message-item.user { flex-direction: row-reverse; }

.avatar {
  width: 34px;
  height: 34px;
  border-radius: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.user .avatar {
  background: var(--primary);
  color: white;
}

.assistant .avatar {
  background: linear-gradient(135deg, #f0f2ff, #e8ecff);
  color: var(--primary);
  border: 1px solid var(--border);
}

.message-body {
  flex: 1;
  max-width: calc(100% - 46px);
}

.user .message-body { align-items: flex-end; display: flex; flex-direction: column; }

.message-role {
  font-size: 11px;
  font-weight: 600;
  color: var(--text-muted);
  margin-bottom: 4px;
  display: flex;
  align-items: center;
  gap: 6px;
}

.user .message-role { flex-direction: row-reverse; }

.timestamp {
  font-weight: 400;
  font-size: 11px;
  color: var(--text-muted);
}

.message-content { max-width: 100%; }

.user-text {
  display: inline-block;
  max-width: 100%;
  background: var(--primary);
  color: white;
  padding: 10px 16px;
  border-radius: 18px 18px 4px 18px;
  font-size: 14px;
  line-height: 1.6;
  word-break: break-word;
  white-space: pre-wrap;
}

.ai-text {
  background: var(--surface);
  border: 1px solid var(--border);
  border-radius: 4px 18px 18px 18px;
  padding: 12px 16px;
  font-size: 14px;
  line-height: 1.7;
  color: var(--text-primary);
  word-break: break-word;
}

.cursor-blink {
  display: inline-block;
  color: var(--primary);
  font-weight: bold;
  animation: blink 0.8s infinite;
}

@keyframes blink { 0%, 100% { opacity: 1; } 50% { opacity: 0; } }

.loading-dots {
  display: flex;
  gap: 6px;
  padding: 4px 0;
}

.loading-dots span {
  width: 7px;
  height: 7px;
  background: var(--text-muted);
  border-radius: 50%;
  animation: bounce 1.2s infinite;
}

.loading-dots span:nth-child(2) { animation-delay: 0.2s; }
.loading-dots span:nth-child(3) { animation-delay: 0.4s; }

@keyframes bounce {
  0%, 80%, 100% { transform: translateY(0); opacity: 0.6; }
  40% { transform: translateY(-6px); opacity: 1; }
}

.sources {
  margin-top: 10px;
}

.sources-header {
  display: flex;
  align-items: center;
  gap: 5px;
  font-size: 12px;
  color: var(--text-secondary);
  cursor: pointer;
  padding: 5px 10px;
  background: var(--surface-secondary);
  border: 1px solid var(--border);
  border-radius: var(--radius-sm);
  width: fit-content;
  user-select: none;
  transition: background 0.15s;
}

.sources-header:hover { background: var(--surface-tertiary); }

.sources-list {
  margin-top: 6px;
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.source-item {
  background: var(--surface-secondary);
  border: 1px solid var(--border);
  border-radius: var(--radius-sm);
  overflow: hidden;
}

.source-header {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 6px 10px;
}

.source-badge {
  width: 18px;
  height: 18px;
  background: var(--primary);
  color: white;
  border-radius: 50%;
  font-size: 10px;
  font-weight: 700;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.source-file {
  flex: 1;
  font-size: 12px;
  font-weight: 500;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.source-score {
  font-size: 11px;
  color: var(--success);
  font-weight: 500;
  flex-shrink: 0;
}

.source-content {
  padding: 0 10px 8px;
  font-size: 12px;
  color: var(--text-secondary);
  line-height: 1.5;
  border-top: 1px solid var(--border);
  padding-top: 6px;
}
</style>