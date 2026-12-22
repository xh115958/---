import axios from 'axios'
import { ElMessage } from 'element-plus'

/**
 * 真实后端请求实例（Spring Boot，默认 http://localhost:8080）。
 * 默认走 /api，由 vite.config.js 中的 proxy 转发。
 * 后端返回约定：{ code: 200, message: 'ok', data: {...} }；业务异常也会使用对应的 HTTP 状态码。
 */
const request = axios.create({
  baseURL: import.meta.env.VITE_API_BASE || '/api',
  timeout: 12000
})

request.interceptors.request.use((config) => {
  const token = localStorage.getItem('campus_food_token')
  if (token) config.headers.Authorization = `Bearer ${token}`
  return config
})

function makeError(message, code) {
  const err = new Error(message || '请求失败')
  err.code = code
  return err
}

function clearAuth() {
  localStorage.removeItem('campus_food_token')
  localStorage.removeItem('campus_food_user')
}

request.interceptors.response.use(
  (res) => {
    const body = res.data
    const silent = Boolean(res.config?.silent)
    if (body && typeof body === 'object' && 'code' in body) {
      if (body.code === 200) return body.data
      if (body.code === 401) clearAuth()
      if (!silent) ElMessage.error(body.message || '请求失败')
      return Promise.reject(makeError(body.message, body.code))
    }
    return body
  },
  (error) => {
    const status = error?.response?.status
    const body = error?.response?.data
    const code = body?.code ?? status
    const silent = Boolean(error?.config?.silent)
    const message = body?.message || (status === 401 ? '登录已过期，请重新登录' : '网络异常，请稍后重试')
    if (status === 401 || code === 401) {
      clearAuth()
      if (!silent && !error?.config?.url?.includes('/auth/login')) ElMessage.warning('登录已过期，请重新登录')
    } else if (!silent) {
      ElMessage.error(message)
    }
    return Promise.reject(makeError(message, code))
  }
)

export default request