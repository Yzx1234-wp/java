// 「每日签到 + 日常任务」接口层（对接 Spring Boot 后端 /api/daily）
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

/** 总览：签到状态 + 日常任务列表 + 积分汇总 */
export function overviewApi() {
  return request('/daily/overview', { method: 'GET', headers: authHeaders() })
}

/** 每日签到 */
export function checkinApi() {
  return request('/daily/checkin', { method: 'POST', headers: authHeaders() })
}

/** 领取日常任务奖励 */
export function claimApi(code) {
  return request('/daily/claim', {
    method: 'POST',
    headers: authHeaders({ 'Content-Type': 'application/json' }),
    body: JSON.stringify({ code })
  })
}
