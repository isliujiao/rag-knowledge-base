import axios from 'axios'

const api = axios.create({
  baseURL: '',
  timeout: 120000,
  headers: { 'Content-Type': 'application/json' }
})

const chatApi = {
  sendQuestion(question) {
    return api.post('/api/chat', { question }).then(res => res.data)
  },

  uploadFiles(files) {
    const formData = new FormData()
    for (let i = 0; i < files.length; i++) {
      formData.append('files', files[i])
    }
    return api.post('/api/docs/upload', formData, {
      headers: { 'Content-Type': 'multipart/form-data' }
    }).then(res => res.data)
  },

  checkHealth() {
    return api.get('/api/chat/health')
  }
}

export default chatApi
