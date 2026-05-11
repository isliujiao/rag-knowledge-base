import axios from 'axios'

const api = axios.create({
  baseURL: '/api',
  timeout: 60000,
  headers: { 'Content-Type': 'application/json' }
})

// 文档索引
export const indexDocuments = (docsPath, forceReindex = false) =>
  api.post('/docs/index', { docsPath, forceReindex })

// 获取文档列表
export const listDocuments = (path) =>
  api.get('/docs/list', { params: { path } })

// 获取系统状态
export const getStatus = () =>
  api.get('/docs/status')

// 普通问答
export const ask = (question, docsPath) =>
  api.post('/chat/ask', { question, docsPath })

// 流式问答 - 返回EventSource URL
export const getStreamUrl = (question) =>
  `/api/chat/stream?question=${encodeURIComponent(question)}`

export default api