// 大荒斗法接口层（对接 Spring Boot 后端 /api/battle，全部需登录）
const BASE = '/api'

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

/** 斗法大厅：对手图鉴 + 我的战力面板 + 战绩统计 */
export function lobbyApi() {
  return get('/battle/lobby')
}

/** 开战：{oppId} */
export function startApi(oppId) {
  return post('/battle/start', { oppId })
}

/** 使用技能：{skillId} normal / weapon / gongfa:N */
export function skillApi(skillId) {
  return post('/battle/skill', { skillId })
}

/** 战斗中使用丹药（真实消耗）：{itemId} */
export function pillApi(itemId) {
  return post('/battle/pill', { itemId })
}

/** 逃跑 */
export function fleeApi() {
  return post('/battle/flee')
}

/** 当前战斗会话（断线重连） */
export function stateApi() {
  return get('/battle/state')
}

/** 战绩列表 */
export function battleLogsApi(limit = 10) {
  return get('/battle/logs?limit=' + limit)
}
