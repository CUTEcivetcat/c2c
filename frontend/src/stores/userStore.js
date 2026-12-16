import { defineStore } from 'pinia'
import { ref } from 'vue'
import { login as loginApi, getProfile, logout as logoutApi } from '@/api/user'
import { getToken, saveAuth, clearAuth } from '@/utils/auth'

export const useUserStore = defineStore('user', () => {
  // S11（记档不改造）：token 存本地（localStorage / sessionStorage 二选一，由"保存登录信息"开关决定），存在 XSS 可读风险；
  // 改 httpOnly Cookie 需后端登录/登出/刷新链路全量改为 Cookie 读写并补 CSRF 防护，毕设阶段保留现状，由 401 清理 + token 版本化兜底缓解。
  const token = ref(getToken() || '')
  const userInfo = ref(JSON.parse(localStorage.getItem('userInfo') || sessionStorage.getItem('userInfo') || 'null'))

  // 登录弹窗（未登录操作时就地弹窗，不跳路由）：可见状态 + 登录成功后回调
  const loginDialogVisible = ref(false)
  let afterLoginCallback = null

  const openLoginDialog = (cb) => {
    afterLoginCallback = typeof cb === 'function' ? cb : null
    loginDialogVisible.value = true
  }
  // 只关闭弹窗，不清登录后回调；回调由 runAfterLogin 消费或手动取消时 clearLoginCallback 清理
  const closeLoginDialog = () => {
    loginDialogVisible.value = false
  }
  const clearLoginCallback = () => {
    afterLoginCallback = null
  }
  const runAfterLogin = () => {
    const cb = afterLoginCallback
    afterLoginCallback = null
    if (cb) cb()
  }

  const isLoggedIn = () => !!token.value

  const login = async (data) => {
    const res = await loginApi(data)
    token.value = res.token
    userInfo.value = res.userInfo
    saveAuth(res.token, res.userInfo)
    return res
  }

  const fetchProfile = async () => {
    try {
      const res = await getProfile()
      userInfo.value = res
      const s = getToken() ? localStorage.getItem('token') ? localStorage : sessionStorage : localStorage
      s.setItem('userInfo', JSON.stringify(res))
    } catch (e) { /* */ }
  }

  const logout = async () => {
    try { await logoutApi() } catch (e) { /* */ }
    token.value = ''
    userInfo.value = null
    clearAuth()
  }

  return { token, userInfo, isLoggedIn, login, fetchProfile, logout,
    loginDialogVisible, openLoginDialog, closeLoginDialog, clearLoginCallback, runAfterLogin }
})
