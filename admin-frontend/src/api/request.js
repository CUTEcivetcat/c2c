import axios from 'axios'
import { ElMessage } from 'element-plus'

const request = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_PATH || '/api/v1',
  timeout: 15000
})
request.interceptors.request.use(config => {
  const token = localStorage.getItem('admin_token')
  if (token) config.headers.Authorization = `Bearer ${token}`
  return config
}, error => Promise.reject(error))
// 跳转登录页（清除失效的 admin_token）
const goLogin = (msg) => {
  localStorage.removeItem('admin_token')
  window.location.hash = '#/login'
  ElMessage.error(msg || '登录已过期，请重新登录')
}

request.interceptors.response.use(response => {
  const { code, message, data } = response.data
  if (code === 200) return data
  // 登录接口失败（业务码 401）不跳转，由登录页提示
  if (code === 401 && !response.config.url.includes('/admin/login')) {
    goLogin(message)
    return Promise.reject(new Error(message))
  }
  ElMessage.error(message || '请求失败')
  return Promise.reject(new Error(message))
}, error => {
  const status = error.response?.status
  const message = error.response?.data?.message
  const cfg = error.config || {}
  // 过滤器拦下的无效/过期 token 是 HTTP 401
  if (status === 401 && !cfg.url?.includes('/admin/login')) {
    goLogin(message)
  } else if (!status && cfg.method === 'get' && !cfg._retried) {
    // 网络层失败 → GET 幂等请求重试一次
    cfg._retried = true
    return request(cfg)
  } else {
    ElMessage.error(message || '网络异常')
  }
  return Promise.reject(error)
})

export default request

// Admin API — 全部走 admin 服务聚合
export const adminApi = {
  adminLogin: (data) => request.post('/admin/login', data),
  getSummary: () => request.get('/admin/dashboard/summary'),
  getTrends: (params) => request.get('/admin/dashboard/trends', { params }),
  // 低碳循环看板（数据大屏权限）
  getEcoOverview: () => request.get('/admin/eco/overview'),
  getEcoTrend: (days) => request.get('/admin/eco/trend', { params: { days } }),
  getUsers: (params) => request.get('/admin/users', { params }),
  toggleUserStatus: (id, status) => request.put(`/admin/users/${id}/status`, { status }),
  deleteUser: (id, secondaryPassword) => request.delete(`/admin/users/${id}`, { data: { secondaryPassword } }),
  // 管理端安全：二级密码 / 次级管理员
  setSecondaryPassword: (data) => request.post('/admin/auth/secondary-password', data),
  getSecondaryAdmins: () => request.get('/admin/auth/secondary-admins'),
  addSecondaryAdmin: (data) => request.post('/admin/auth/secondary-admins', data),
  updateSecondaryAdmin: (id, data) => request.put(`/admin/auth/secondary-admins/${id}`, data),
  deleteSecondaryAdmin: (id) => request.delete(`/admin/auth/secondary-admins/${id}`),
  getProducts: (params) => request.get('/admin/products', { params }),
  toggleProductStatus: (id, status) => request.put(`/admin/products/${id}/status`, null, { params: { status } }),
  banProduct: (id, reason) => request.put(`/product/admin/${id}/ban`, { reason }),
  restoreProduct: (id) => request.put(`/product/admin/${id}/restore`),
  getOrders: (params) => request.get('/admin/orders', { params }),
  getOrderWallet: (orderId) => request.get(`/admin/orders/${orderId}/wallet`),
  // 权限管理
  getUserRoles: (params) => request.get('/admin/users/roles', { params }),
  setUserRole: (id, role) => request.put(`/admin/users/${id}/role`, { role }),
  // 审核管理（举报 + 整改申诉）
  getReports: (params) => request.get('/review/reports', { params }),
  getReportDetail: (id) => request.get(`/review/reports/${id}`),
  handleReport: (id, data) => request.post(`/review/reports/${id}/handle`, data),
  getAppeals: (params) => request.get('/review/appeals', { params }),
  getAppealDetail: (id) => request.get(`/review/appeals/${id}`),
  handleAppeal: (id, data) => request.post(`/review/appeals/${id}/handle`, data),
  // 公告管理
  getAnnouncements: (params) => request.get('/admin/announcement/list', { params }),
  createAnnouncement: (data) => request.post('/admin/announcement', data),
  updateAnnouncement: (id, data) => request.put(`/admin/announcement/${id}`, data),
  toggleAnnouncementStatus: (id, status) => request.put(`/admin/announcement/${id}/status`, { status }),
  deleteAnnouncement: (id) => request.delete(`/admin/announcement/${id}`),
  // 昵称审核
  getNicknameAudits: (params) => request.get('/review/nickname/list', { params }),
  handleNicknameAudit: (id, data) => request.post(`/review/nickname/${id}/handle`, data),
  // 系统设置（运行时可调开关，仅总管理员）
  getConfigs: () => request.get('/admin/config'),
  updateConfig: (data) => request.put('/admin/config', data),
  // FAQ 知识库管理（AI 助手规则问答）
  getFaqs: (params) => request.get('/admin/faq/list', { params }),
  createFaq: (data) => request.post('/admin/faq', data),
  updateFaq: (id, data) => request.put(`/admin/faq/${id}`, data),
  toggleFaqStatus: (id, status) => request.put(`/admin/faq/${id}/status`, { status }),
  deleteFaq: (id) => request.delete(`/admin/faq/${id}`),
  // AI 客服对话看板
  getAiChatLogs: (params) => request.get('/admin/ai/chat/list', { params }),
  getAiChatStats: () => request.get('/admin/ai/chat/stats'),
  exportAiChatLogs: (params) => request.get('/admin/ai/chat/export', { params }),
  // AI 辅助发布日志与评测指标
  getAiPublishLogs: (params) => request.get('/admin/ai/publish-logs', { params }),
  getAiPublishStats: () => request.get('/admin/ai/publish-logs/stats'),
  exportAiPublishLogs: (params) => request.get('/admin/ai/publish-logs/export', { params }),
  // AI 配置（模型/提示词/发布限制，Key 脱敏）
  getAiConfig: () => request.get('/admin/ai/config'),
  updateAiConfig: (data) => request.put('/admin/ai/config', data),
  // 优惠券管理
  getCoupons: (params) => request.get('/admin/coupon/list', { params }),
  getCategoryTree: () => request.get('/product/category'),
  createCoupon: (data) => request.post('/admin/coupon', data),
  updateCoupon: (id, data) => request.put(`/admin/coupon/${id}`, data),
  toggleCouponStatus: (id, status) => request.put(`/admin/coupon/${id}/status`, { status }),
  deleteCoupon: (id) => request.delete(`/admin/coupon/${id}`),
  // 余额券定向分发（直接入账到指定用户）
  grantCoupon: (id, userId) => request.post(`/admin/coupon/${id}/grant`, { userId }),
  // 活动弹窗管理
  getPopups: (params) => request.get('/admin/popup/list', { params }),
  createPopup: (data) => request.post('/admin/popup', data),
  updatePopup: (id, data) => request.put(`/admin/popup/${id}`, data),
  togglePopupStatus: (id, status) => request.put(`/admin/popup/${id}/status`, { status }),
  deletePopup: (id) => request.delete(`/admin/popup/${id}`),
  // 商品分类管理（商品管理权限）
  getAdminCategories: () => request.get('/product/admin/category'),
  createCategory: (data) => request.post('/product/admin/category', data),
  updateCategory: (id, data) => request.put(`/product/admin/category/${id}`, data),
  deleteCategory: (id) => request.delete(`/product/admin/category/${id}`),
  // 建议反馈管理（审核管理权限）
  getSuggestions: (params) => request.get('/admin/suggestion/list', { params }),
  replySuggestion: (id, data) => request.post(`/admin/suggestion/${id}/reply`, data)
}
