// 「我的主页」接口层（对接 Spring Boot 后端 /api/profile，全部需登录）
// 开发环境通过 Vite 代理把 /api 转发到 http://192.168.68.71:8081
const BASE = '/api'

// 统一带上登录 token
function authHeaders(extra = {}) {
  const headers = { ...extra }
  const token = localStorage.getItem('ss_token')
  if (token) headers['Authorization'] = 'Bearer ' + token
  return headers
}

async function request(path, options = {}) {
  const res = await fetch(BASE + path, options)

  let data = {}
  try { data = await res.json() } catch { /* 忽略空响应 */ }

  // 后端统一返回 { code, message, data }，code !== 0 视为业务失败
  if (!res.ok || (data && data.code !== undefined && data.code !== 0)) {
    const err = new Error((data && data.message) || '请求失败，请确认后端服务已启动')
    err.code = (data && data.code) || res.status
    throw err
  }
  return data
}

function get(path) {
  return request(path, { method: 'GET', headers: authHeaders() })
}

function post(path, body) {
  return request(path, {
    method: 'POST',
    headers: authHeaders({ 'Content-Type': 'application/json' }),
    body: JSON.stringify(body || {})
  })
}

/** 主页总览（账号 + 积分 + 境界进度 + 成就徽章 + 修炼动态） */
export function summaryApi() {
  return get('/profile/summary')
}

/** 上传 / 更换头像（data URI，null 表示恢复默认） */
export function updateAvatarApi(avatar) {
  return request('/profile/avatar', {
    method: 'PUT',
    headers: authHeaders({ 'Content-Type': 'application/json' }),
    body: JSON.stringify({ avatar: avatar || null })
  })
}

/** 恢复默认头像 */
export function removeAvatarApi() {
  return request('/profile/avatar', { method: 'DELETE', headers: authHeaders() })
}

/** 我接取的任务明细 */
export function myQuestsApi() {
  return get('/profile/quests')
}

/** 我报名的秘境明细 */
export function myRealmsApi() {
  return get('/profile/realms')
}

/** 我的背包：商店兑换的物品（按商品聚合） */
export function myBackpackApi() {
  return get('/profile/backpack')
}

/** 我的战力详情：总战力 = 境界基础战力 + 装备武器战力 + 丹药限时增益 */
export function powerApi() {
  return get('/profile/power')
}

/** 使用背包物品：武器=装备/卸下（切换），丹药=消耗一枚生效 */
export function useItemApi(itemId) {
  return post('/profile/backpack/use', { itemId })
}
