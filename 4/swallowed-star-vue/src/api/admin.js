// 后台管理接口层（对接 Spring Boot 后端 /api/admin/*）
// 与前台会话完全独立：后台令牌存于 localStorage 的 ss_admin_token
const BASE = '/api'

const TOKEN_KEY = 'ss_admin_token'
const SESSION_KEY = 'ss_admin_session'

export function getAdminToken() {
  return localStorage.getItem(TOKEN_KEY)
}

export function getAdminSession() {
  try { return JSON.parse(localStorage.getItem(SESSION_KEY)) } catch { return null }
}

/** 是否属于「登录态失效 / 无权限」，页面据此跳回登录页 */
export function isAuthError(e) {
  return !!e && (e.code === 401 || e.code === 403)
}

async function request(method, path, body) {
  const token = getAdminToken()
  const headers = { 'Content-Type': 'application/json' }
  if (token) headers.Authorization = 'Bearer ' + token

  let res
  try {
    res = await fetch(BASE + path, {
      method,
      headers,
      body: body === undefined ? undefined : JSON.stringify(body)
    })
  } catch {
    const err = new Error('无法连接后端服务，请确认后端已启动（8081 端口）')
    err.code = 0
    throw err
  }

  let data = {}
  try { data = await res.json() } catch { /* 空响应 */ }

  if (!res.ok || (data && data.code !== undefined && data.code !== 0)) {
    const err = new Error((data && data.message) || `请求失败（HTTP ${res.status}）`)
    err.code = (data && data.code) || res.status
    throw err
  }
  return data
}

// ---------- 登录 / 登出 ----------

/**
 * 后台登录：先走 /auth/login 取令牌，再用 /admin/me 校验后台权限；
 * 普通账号即使密码正确也会被拒绝并清理本地令牌。
 */
export async function adminLogin(username, password) {
  const res = await request('POST', '/auth/login', { username, password })
  if (!res || !res.data || !res.data.token) {
    throw new Error('账号或密码不正确')
  }
  localStorage.setItem(TOKEN_KEY, res.data.token)
  try {
    const me = await request('GET', '/admin/me')
    const info = me.data || {}
    localStorage.setItem(SESSION_KEY, JSON.stringify({
      username: info.username || res.data.username,
      nickname: info.nickname || res.data.nickname || res.data.username,
      avatar: info.avatar || res.data.avatar || '',
      role: info.role || 'admin'
    }))
    return true
  } catch (e) {
    localStorage.removeItem(TOKEN_KEY)
    localStorage.removeItem(SESSION_KEY)
    throw e
  }
}

/** 校验本地令牌是否仍然有效，并刷新会话信息 */
export async function fetchAdminMe() {
  const res = await request('GET', '/admin/me')
  if (res && res.data) {
    localStorage.setItem(SESSION_KEY, JSON.stringify({
      username: res.data.username,
      nickname: res.data.nickname || res.data.username,
      avatar: res.data.avatar || '',
      role: res.data.role || 'admin'
    }))
  }
  return res.data
}

export function adminLogout() {
  try { request('POST', '/auth/logout') } catch { /* 忽略 */ }
  localStorage.removeItem(TOKEN_KEY)
  localStorage.removeItem(SESSION_KEY)
}

// ---------- 概览 ----------

export function adminOverviewApi() {
  return request('GET', '/admin/overview')
}

// ---------- 小工具 ----------

function qs(query = {}) {
  const sp = new URLSearchParams()
  Object.entries(query).forEach(([k, v]) => {
    if (v !== undefined && v !== null && String(v).trim() !== '') sp.append(k, v)
  })
  const s = sp.toString()
  return s ? '?' + s : ''
}

/** 为某个资源生成一套标准 CRUD 接口 */
function crud(base, extra = {}) {
  return {
    list: (query) => request('GET', base + '/list' + qs(query)),
    create: (body) => request('POST', base, body),
    update: (id, body) => request('PUT', base + '/' + id, body),
    remove: (id) => request('DELETE', base + '/' + id),
    batchRemove: (ids) => request('POST', base + '/batch-delete', { ids }),
    toggleHot: (id) => request('POST', base + '/' + id + '/toggle-hot'),
    ...extra
  }
}

// ---------- 功法典籍（JSON 字段：from / rank / desc / hot） ----------

export const gongfaApi = crud('/admin/gongfa', {
  categories: () => request('GET', '/admin/gongfa/categories')
})

// ---------- 大荒人物志（简介字段是 description，注意与功法不同） ----------

export const characterApi = crud('/admin/characters', {
  factions: () => request('GET', '/admin/characters/factions')
})

// ---------- 大荒秘境（含报名记录） ----------

export const realmApi = crud('/admin/realms', {
  signups: (id) => request('GET', `/admin/realms/${id}/signups`),
  removeSignup: (signupId) => request('DELETE', `/admin/realms/signups/${signupId}`),
  // 点「完成」才发放积分；撤销完成会收回该记录积分
  completeSignup: (signupId) => request('POST', `/admin/realms/signups/${signupId}/complete`),
  revertSignup: (signupId) => request('POST', `/admin/realms/signups/${signupId}/revert`)
})

// ---------- 大荒悬赏（含接取记录） ----------

export const questApi = crud('/admin/quests', {
  accepts: (id) => request('GET', `/admin/quests/${id}/accepts`),
  removeAccept: (acceptId) => request('DELETE', `/admin/quests/accepts/${acceptId}`),
  // 点「完成」才发放积分；撤销完成会收回该记录积分
  completeAccept: (acceptId) => request('POST', `/admin/quests/accepts/${acceptId}/complete`),
  revertAccept: (acceptId) => request('POST', `/admin/quests/accepts/${acceptId}/revert`)
})

// ---------- 大荒宝库（兑换商店：商品 + 兑换记录） ----------
// 商品 JSON 字段与前台一致：desc / hot；stock 0 表示不限量

export const shopApi = crud('/admin/shop/item', {
  categories: () => request('GET', '/admin/shop/categories'),
  // 全站兑换记录（keyword 模糊匹配 账号/商品名/分类）
  orders: (keyword) => request('GET', '/admin/shop/orders' + qs(keyword ? { keyword } : {})),
  // 删除一条兑换记录：收回该笔消耗，修士可用积分回升，商品已售件数同步减一
  removeOrder: (orderId) => request('DELETE', `/admin/shop/orders/${orderId}`)
})

// ---------- 修士账号 ----------

export const userApi = {
  list: (query) => request('GET', '/admin/users/list' + qs(query)),
  rename: (id, nickname) => request('PUT', '/admin/users/' + id, { nickname }),
  resetPassword: (id, password) => request('PUT', `/admin/users/${id}/password`, { password }),
  removeAvatar: (id) => request('DELETE', `/admin/users/${id}/avatar`),
  // 切换权限：0 管理员 / 1 默认（普通修士）
  setPermission: (id, permission) => request('PUT', `/admin/users/${id}/permission`, { permission }),
  remove: (id) => request('DELETE', '/admin/users/' + id)
}

// ---------- 修士境界（修炼档案） ----------

export const cultivationApi = {
  list: (query) => request('GET', '/admin/cultivations/list' + qs(query)),
  // 调整境界/修为（演示纠错，会写入「天道干预」修炼记录）
  adjust: (username, realmIndex, exp) =>
    request('PUT', '/admin/cultivations/' + encodeURIComponent(username), { realmIndex, exp }),
  // 重置修炼档案（清除档案/参悟/记录，从搬血重新开始）
  reset: (username) =>
    request('POST', '/admin/cultivations/' + encodeURIComponent(username) + '/reset')
}

// ---------- 万宝拍卖行（拍品专场：上新 / 截拍 / 删除） ----------

export const auctionApi = {
  list: (query) => request('GET', '/admin/auction/list' + qs(query)),
  create: (body) => request('POST', '/admin/auction/lot', body),
  close: (id) => request('POST', `/admin/auction/lot/${id}/close`),
  remove: (id) => request('DELETE', `/admin/auction/lot/${id}`)
}
