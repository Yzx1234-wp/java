// 「全服排行榜」接口层（对接 Spring Boot 后端 /api/leaderboard）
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

/**
 * 榜单总览：战力 / 积分 / 境界 / 天骄 四榜 + 天骄双栏（玩家综合 + 人物志）+ 我的名次
 * @param {number} [limit] 每榜条数（默认 50，上限 100）
 */
export function overviewApi(limit) {
  const q = limit ? `?limit=${limit}` : ''
  return request('/leaderboard/overview' + q, { method: 'GET', headers: authHeaders() })
}
