// 「万宝拍卖行」接口层（对接 Spring Boot 后端 /api/auction）
// 开发环境通过 Vite 代理把 /api 转发到后端 8081
const BASE = '/api'

// 过滤空值参数
function buildQuery(params) {
  if (!params) return ''
  const sp = new URLSearchParams()
  Object.entries(params).forEach(([k, v]) => {
    if (v !== undefined && v !== null && String(v).trim() !== '') sp.append(k, v)
  })
  const s = sp.toString()
  return s ? '?' + s : ''
}

// 统一带上登录 token（拍品浏览公开，出价 / 我的竞拍需登录）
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

function get(path, params) {
  return request(path + buildQuery(params), { method: 'GET', headers: authHeaders() })
}

/** 拍品列表（status: 竞拍中/即将截拍/已成交/流拍；sortBy: default/priceAsc/priceDesc/bidDesc） */
export function listApi(query = {}) {
  return get('/auction/list', query)
}

/** 拍品详情（含出价历史） */
export function detailApi(id) {
  return get('/auction/' + id)
}

/** 出价（成功后冻结积分，被反超自动解冻） */
export function bidApi(lotId, price) {
  return request(`/auction/${lotId}/bid`, {
    method: 'POST',
    headers: authHeaders({ 'Content-Type': 'application/json' }),
    body: JSON.stringify({ price })
  })
}

/** 我的竞拍记录（含冻结积分 / 进行中场数） */
export function mineApi() {
  return get('/auction/mine')
}

/** 最近成交榜 */
export function winsApi(limit = 10) {
  return get('/auction/wins', { limit })
}

/** 商店钱包（含竞拍冻结 frozen / 竞拍中场数 bidding） */
export function walletApi() {
  return get('/shop/wallet')
}
