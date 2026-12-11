// 账号与登录态（对接 Spring Boot 后端，token 存于 localStorage）
import { loginApi, registerApi, meApi, logoutApi } from '../api/auth.js'

const TOKEN_KEY = 'ss_token'
const SESSION_KEY = 'ss_session'

export async function login(username, password) {
  const res = await loginApi(username, password)
  if (!res || !res.data) return false
  const { token, username: un, nickname, avatar, permission } = res.data
  localStorage.setItem(TOKEN_KEY, token)
  // permission：0 管理员 / 1 默认（普通修士），首页据此显隐「后台管理」按钮
  localStorage.setItem(SESSION_KEY, JSON.stringify({ username: un, nickname: nickname || un, avatar: avatar || '', permission: permission === 0 ? 0 : 1 }))
  return true
}

// 返回 'ok' 成功；'exist' 账号已存在；其余异常向上抛出
export async function register(username, password) {
  try {
    await registerApi(username, password)
    return 'ok'
  } catch (e) {
    if (e.message && e.message.indexOf('已注册') !== -1) return 'exist'
    throw e
  }
}

export function getToken() {
  return localStorage.getItem(TOKEN_KEY)
}

export function getSession() {
  try { return JSON.parse(localStorage.getItem(SESSION_KEY)) } catch { return null }
}

// 用 token 向 /me 拉取最新用户信息，失败返回 null
export async function fetchMe() {
  try {
    const res = await meApi()
    if (res && res.data) {
      const { username, nickname, avatar, permission } = res.data
      localStorage.setItem(SESSION_KEY, JSON.stringify({ username, nickname: nickname || username, avatar: avatar || '', permission: permission === 0 ? 0 : 1 }))
      return res.data
    }
  } catch { /* token 失效等 */ }
  return null
}

/** 头像上传/清除后同步刷新本地会话，避免导航栏使用旧头像。 */
export function updateSessionAvatar(avatar) {
  const session = getSession()
  if (session) localStorage.setItem(SESSION_KEY, JSON.stringify({ ...session, avatar: avatar || '' }))
}

export function logout() {
  try { logoutApi() } catch { /* 忽略网络错误 */ }
  localStorage.removeItem(TOKEN_KEY)
  localStorage.removeItem(SESSION_KEY)
}
