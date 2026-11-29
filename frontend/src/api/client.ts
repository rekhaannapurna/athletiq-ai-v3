import axios from 'axios'

const rawApiBase = (import.meta.env.VITE_API_BASE_URL || '').trim().replace(/\/+$/, '')
const apiBaseUrl = rawApiBase
  ? rawApiBase.endsWith('/api')
    ? rawApiBase
    : `${rawApiBase}/api`
  : '/api'

const api = axios.create({
  baseURL: apiBaseUrl,
})

api.interceptors.request.use((config) => {
  const token = localStorage.getItem('athletiq_token')
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

export function getVideoStreamUrl(videoId: number, annotated = false): string {
  const token = localStorage.getItem('athletiq_token') || ''
  return `${apiBaseUrl}/videos/${videoId}/stream?annotated=${annotated}&token=${encodeURIComponent(token)}`
}

export default api
