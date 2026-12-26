/**
 * 登录态存储工具
 *
 * "保存登录信息"开关：
 *   开 → token 写 localStorage，关浏览器后仍保持登录
 *   关 → token 写 sessionStorage，关闭标签页即退出登录
 * 读取时两处都查，兼容历史已存于 localStorage 的登录态。
 *
 * @author wzh
 */
const REMEMBER_KEY = 'c2c_remember_login'

export const isRememberLogin = () => localStorage.getItem(REMEMBER_KEY) !== '0'
export const setRememberLogin = (remember) => {
  if (remember) localStorage.removeItem(REMEMBER_KEY)
  else localStorage.setItem(REMEMBER_KEY, '0')
}

export const getToken = () => localStorage.getItem('token') || sessionStorage.getItem('token')

/** 按当前开关写入登录态，并清掉另一处残留，避免两份不一致 */
export const saveAuth = (token, userInfo) => {
  const target = isRememberLogin() ? localStorage : sessionStorage
  const other = isRememberLogin() ? sessionStorage : localStorage
  other.removeItem('token'); other.removeItem('userInfo')
  target.setItem('token', token)
  target.setItem('userInfo', JSON.stringify(userInfo))
}

/** 开关切换时，把现有登录态搬到对应的存储中 */
export const migrateAuth = () => {
  const token = getToken()
  const userInfo = localStorage.getItem('userInfo') || sessionStorage.getItem('userInfo')
  if (!token) return
  saveAuth(token, userInfo ? JSON.parse(userInfo) : null)
}

export const clearAuth = () => {
  for (const s of [localStorage, sessionStorage]) { s.removeItem('token'); s.removeItem('userInfo') }
}

// 跳转登录页时携带的提示（如账号已被封禁）：一次性读取后清除，页面刷新仍可见
const LOGIN_NOTICE_KEY = 'c2c_login_notice'

export const setLoginNotice = (message) => {
  if (!message) return
  sessionStorage.setItem(LOGIN_NOTICE_KEY, String(message))
}

export const consumeLoginNotice = () => {
  const message = sessionStorage.getItem(LOGIN_NOTICE_KEY)
  if (message) sessionStorage.removeItem(LOGIN_NOTICE_KEY)
  return message || ''
}
