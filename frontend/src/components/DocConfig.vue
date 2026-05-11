<template>
  <div class="doc-config">
    <div class="config-header">
      <div class="config-icon">
        <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
          <path d="M22 19a2 2 0 0 1-2 2H4a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h5l2 3h9a2 2 0 0 1 2 2z"/>
        </svg>
      </div>
      <span class="config-title">文档库配置</span>
      <button class="toggle-btn" @click="expanded = !expanded">
        <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"
             :style="{ transform: expanded ? 'rotate(180deg)' : 'rotate(0)', transition: 'transform 0.2s' }">
          <polyline points="6 9 12 15 18 9"/>
        </svg>
      </button>
    </div>

    <transition name="slide-down">
      <div v-if="expanded" class="config-body">
        <div class="path-row">
          <input
            v-model="localPath"
            class="path-input"
            type="text"
            placeholder="输入本地文档目录路径，如 C:/knowledge-docs"
            @keyup.enter="handleIndex"
          />
          <button class="btn-scan" @click="scanDocs" :disabled="scanning">
            <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
              <circle cx="11" cy="11" r="8"/><line x1="21" y1="21" x2="16.65" y2="16.65"/>
            </svg>
            扫描
          </button>
        </div>

        <!-- 文件列表 -->
        <div v-if="fileList.length > 0" class="file-list">
          <div class="file-list-header">
            <span>找到 {{ fileList.length }} 个文档</span>
          </div>
          <div class="file-items">
            <div v-for="file in fileList" :key="file.name" class="file-item">
              <span class="file-icon">{{ getFileIcon(file.name) }}</span>
              <span class="file-name">{{ file.name }}</span>
              <span class="file-size">{{ formatSize(file.size) }}</span>
            </div>
          </div>
        </div>

        <div v-if="dirNotFound" class="dir-hint">
          <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <circle cx="12" cy="12" r="10"/><line x1="12" y1="8" x2="12" y2="12"/><line x1="12" y1="16" x2="12.01" y2="16"/>
          </svg>
          目录不存在或为空，请检查路径
        </div>

        <!-- 索引按钮 -->
        <div class="index-row">
          <label class="checkbox-label">
            <input type="checkbox" v-model="forceReindex" />
            <span>强制重建索引</span>
          </label>
          <button class="btn-index" @click="handleIndex" :disabled="indexing || !localPath">
            <span v-if="indexing" class="spinner"></span>
            <svg v-else width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
              <polyline points="22 12 18 12 15 21 9 3 6 12 2 12"/>
            </svg>
            {{ indexing ? '索引中...' : '开始索引' }}
          </button>
        </div>

        <!-- 索引结果 -->
        <transition name="fade">
          <div v-if="indexResult" :class="['index-result', indexResult.success ? 'success' : 'error']">
            <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
              <polyline v-if="indexResult.success" points="20 6 9 17 4 12"/>
              <circle v-else cx="12" cy="12" r="10"/>
            </svg>
            {{ indexResult.message }}
            <span v-if="indexResult.success" class="result-detail">
              | {{ indexResult.elapsedMs }}ms
            </span>
          </div>
        </transition>
      </div>
    </transition>
  </div>
</template>

<script setup>
import { ref, watch } from 'vue'
import { indexDocuments, listDocuments } from '../api/index.js'

const props = defineProps({ modelValue: String })
const emit = defineEmits(['update:modelValue', 'indexed'])

const expanded = ref(true)
const localPath = ref(props.modelValue || '')
const forceReindex = ref(false)
const indexing = ref(false)
const scanning = ref(false)
const fileList = ref([])
const dirNotFound = ref(false)
const indexResult = ref(null)

watch(localPath, (v) => emit('update:modelValue', v))

const scanDocs = async () => {
  if (!localPath.value) return
  scanning.value = true
  dirNotFound.value = false
  fileList.value = []
  try {
    const { data } = await listDocuments(localPath.value)
    if (data.exists) {
      fileList.value = data.files || []
      if (fileList.value.length === 0) dirNotFound.value = true
    } else {
      dirNotFound.value = true
    }
  } catch {
    dirNotFound.value = true
  } finally {
    scanning.value = false
  }
}

const handleIndex = async () => {
  if (!localPath.value || indexing.value) return
  indexing.value = true
  indexResult.value = null
  try {
    const { data } = await indexDocuments(localPath.value, forceReindex.value)
    indexResult.value = data
    if (data.success) emit('indexed', localPath.value)
  } catch (e) {
    indexResult.value = { success: false, message: e.response?.data?.message || '索引失败，请检查后端服务' }
  } finally {
    indexing.value = false
  }
}

const getFileIcon = (name) => {
  if (name.endsWith('.pdf')) return '📄'
  if (name.endsWith('.docx')) return '📝'
  if (name.endsWith('.md')) return '📋'
  return '📃'
}

const formatSize = (bytes) => {
  if (bytes < 1024) return bytes + 'B'
  if (bytes < 1024 * 1024) return (bytes / 1024).toFixed(1) + 'KB'
  return (bytes / 1024 / 1024).toFixed(1) + 'MB'
}
</script>

<style scoped>
.doc-config {
  background: var(--surface);
  border: 1px solid var(--border);
  border-radius: var(--radius-lg);
  overflow: hidden;
}

.config-header {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 12px 16px;
  cursor: pointer;
  user-select: none;
}

.config-icon {
  width: 28px;
  height: 28px;
  background: var(--primary-light);
  border-radius: 8px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: var(--primary);
  flex-shrink: 0;
}

.config-title {
  font-weight: 600;
  font-size: 13px;
  flex: 1;
}

.toggle-btn {
  background: none;
  border: none;
  cursor: pointer;
  color: var(--text-muted);
  padding: 4px;
  border-radius: 4px;
  display: flex;
  align-items: center;
}

.config-body {
  padding: 0 16px 16px;
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.path-row {
  display: flex;
  gap: 8px;
}

.path-input {
  flex: 1;
  height: 36px;
  padding: 0 12px;
  border: 1px solid var(--border);
  border-radius: var(--radius-sm);
  font-size: 13px;
  color: var(--text-primary);
  background: var(--surface-secondary);
  outline: none;
  transition: border-color 0.15s;
}

.path-input:focus {
  border-color: var(--primary);
  background: var(--surface);
}

.btn-scan {
  display: flex;
  align-items: center;
  gap: 6px;
  height: 36px;
  padding: 0 14px;
  background: var(--surface-tertiary);
  border: 1px solid var(--border);
  border-radius: var(--radius-sm);
  font-size: 13px;
  cursor: pointer;
  color: var(--text-secondary);
  white-space: nowrap;
  transition: all 0.15s;
}

.btn-scan:hover:not(:disabled) {
  background: var(--surface);
  border-color: var(--primary);
  color: var(--primary);
}

.btn-scan:disabled { opacity: 0.6; cursor: not-allowed; }

.file-list {
  background: var(--surface-secondary);
  border: 1px solid var(--border);
  border-radius: var(--radius-sm);
  overflow: hidden;
}

.file-list-header {
  padding: 6px 12px;
  font-size: 12px;
  color: var(--text-muted);
  border-bottom: 1px solid var(--border);
  background: var(--surface-tertiary);
}

.file-items { max-height: 140px; overflow-y: auto; }

.file-item {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 6px 12px;
  font-size: 12px;
  border-bottom: 1px solid var(--border);
}

.file-item:last-child { border-bottom: none; }
.file-icon { flex-shrink: 0; }
.file-name { flex: 1; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.file-size { color: var(--text-muted); flex-shrink: 0; }

.dir-hint {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 12px;
  color: var(--warning);
  padding: 6px 0;
}

.index-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.checkbox-label {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 12px;
  color: var(--text-secondary);
  cursor: pointer;
  user-select: none;
}

.btn-index {
  display: flex;
  align-items: center;
  gap: 6px;
  height: 34px;
  padding: 0 16px;
  background: var(--primary);
  color: white;
  border: none;
  border-radius: var(--radius-sm);
  font-size: 13px;
  font-weight: 500;
  cursor: pointer;
  transition: background 0.15s;
}

.btn-index:hover:not(:disabled) { background: var(--primary-dark); }
.btn-index:disabled { opacity: 0.6; cursor: not-allowed; }

.index-result {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 8px 12px;
  border-radius: var(--radius-sm);
  font-size: 12px;
}

.index-result.success {
  background: var(--success-light);
  color: #166534;
}

.index-result.error {
  background: var(--danger-light);
  color: #991b1b;
}

.result-detail { color: var(--text-muted); }

.spinner {
  width: 14px;
  height: 14px;
  border: 2px solid rgba(255,255,255,0.3);
  border-top-color: white;
  border-radius: 50%;
  animation: spin 0.6s linear infinite;
}

@keyframes spin { to { transform: rotate(360deg); } }

.slide-down-enter-active { transition: all 0.25s ease; }
.slide-down-enter-from { opacity: 0; transform: translateY(-8px); }
</style>