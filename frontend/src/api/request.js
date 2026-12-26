import axios from 'axios'
import { ElMessage } from 'element-plus'
import { getToken, clearAuth, setLoginNotice } from '@/utils/auth'

const request = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_PATH || '/api/v1',
  timeout: 15000
})

// 请求拦截器
request.interceptors.request.use(
  config => {
    const token = getToken()
    if (token) {
      config.headers.Authorization = `Bearer ${token}`
    }
    return config
  },
  error => Promise.reject(error)
)

// 登录态失效：清理本地登录态，记录提示（封禁/过期原因）并跳转登录页
const goLogin = (message) => {
  clearAuth()
  setLoginNotice(message || '请先登录')
  if (!window.location.pathname.startsWith('/login')) {
    window.location.href = '/login'
  } else if (message) {
    ElMessage.error(message)
  }
}

// 响应拦截器（含 GET 弱网自动重试一次：仅网络层失败重试，写请求不重试避免重复下单/支付）
request.interceptors.response.use(
  response => {
    const { code, message, data } = response.data
    if (code === 200) return data
    if (code === 401) {
      goLogin(message)
      return Promise.reject(new Error(message || '请先登录'))
    }
    ElMessage.error(message || '请求失败')
    return Promise.reject(new Error(message))
  },
  error => {
    const status = error.response?.status
    const msg = error.response?.data?.message
    const cfg = error.config || {}
    if (status === 401) {
      // 后端返回真实 HTTP 401（AuthTokenFilter），清理本地登录态并跳登录
      goLogin(msg)
    } else if (!status && cfg.method === 'get' && !cfg._retried) {
      // 网络层失败（无响应状态）→ GET 幂等请求重试一次
      cfg._retried = true
      return request(cfg)
    } else {
      ElMessage.error(msg || '网络异常，请稍后重试')
    }
    return Promise.reject(error)
  }
)

export default request
