// 无头 Chrome + CDP UI 冒烟测试：战力体系 + 物品效果与使用（纯 Node22 原生 WebSocket）
// 用法：node uitest-power.mjs
import { spawn } from 'node:child_process'
import { mkdtempSync } from 'node:fs'
import { tmpdir } from 'node:os'
import { join } from 'node:path'

const CHROME = 'C:/Program Files (x86)/Google/Chrome/Application/chrome.exe'
const BASE = 'http://127.0.0.1:5173'
const PORT = 9333

let pass = 0, fail = 0
const ok = (name, cond, extra = '') => {
  if (cond) { pass++; console.log(`  PASS  ${name}${extra ? ' · ' + extra : ''}`) }
  else { fail++; console.log(`  FAIL  ${name}${extra ? ' · ' + extra : ''}`) }
}
const sleep = (ms) => new Promise((r) => setTimeout(r, ms))

// ---- 启动无头 Chrome ----
const userDir = mkdtempSync(join(tmpdir(), 'cdp-'))
const chrome = spawn(CHROME, [
  '--headless=new', '--remote-debugging-port=' + PORT,
  '--user-data-dir=' + userDir, '--no-first-run', '--no-default-browser-check',
  '--window-size=1500,950', 'about:blank'
], { stdio: 'ignore' })

await sleep(1500)

// ---- CDP 连接 ----
const list = await (await fetch(`http://127.0.0.1:${PORT}/json`)).json()
const page = list.find((t) => t.type === 'page')
const ws = new WebSocket(page.webSocketDebuggerUrl)
await new Promise((r) => { ws.onopen = r })

let msgId = 0
const pending = new Map()
ws.onmessage = (ev) => {
  const m = JSON.parse(ev.data)
  if (m.id && pending.has(m.id)) { pending.get(m.id)(m); pending.delete(m.id) }
}
function send(method, params = {}) {
  return new Promise((resolve) => {
    const id = ++msgId
    pending.set(id, resolve)
    ws.send(JSON.stringify({ id, method, params }))
  })
}
async function evalJs(expr) {
  const r = await send('Runtime.evaluate', { expression: expr, returnByValue: true, awaitPromise: true })
  if (r.result && r.result.exceptionDetails) throw new Error('JS 异常: ' + JSON.stringify(r.result.exceptionDetails).slice(0, 300))
  return r.result && r.result.result ? r.result.result.value : undefined
}
async function goto(url) {
  await send('Page.enable')
  await send('Page.navigate', { url })
  await sleep(1800)
}

try {
  // ---- 测试前状态复位（直连后端 API，保证断言确定性）----
  const login = await (await fetch('http://127.0.0.1:8081/api/auth/login', {
    method: 'POST', headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ username: 'admin', password: '123456' })
  })).json()
  const TOKEN = login.data && login.data.token
  ok('后端登录获取 token', !!TOKEN)
  const api = (path, body) => fetch('http://127.0.0.1:8081' + path, {
    method: body ? 'POST' : 'GET',
    headers: { Authorization: 'Bearer ' + TOKEN, ...(body ? { 'Content-Type': 'application/json' } : {}) },
    body: body ? JSON.stringify(body) : undefined
  }).then((r) => r.json())
  const pw = await api('/api/profile/power')
  if (pw.data && pw.data.weapon) await api('/api/profile/backpack/use', { itemId: 13 }) // 已装备则先卸下
  await api('/api/shop/redeem', { itemId: 3 }) // 补兑一枚九转还魂丹，保证「余 1 枚」

  console.log('== 1. 登录 ==')
  await goto(BASE + '/login')
  await evalJs(`(() => {
    const u = document.querySelector('input[type="text"], input:not([type="password"])')
    const p = document.querySelector('input[type="password"]')
    const set = Object.getOwnPropertyDescriptor(window.HTMLInputElement.prototype, 'value').set
    set.call(u, 'admin'); u.dispatchEvent(new Event('input', { bubbles: true }))
    set.call(p, '123456'); p.dispatchEvent(new Event('input', { bubbles: true }))
    return true
  })()`)
  await evalJs(`(() => { const b=document.querySelector('button.btn-primary') || [...document.querySelectorAll('button')].find(x=>/踏|登录|登 录/.test(x.textContent)); if(b) b.click(); return !!b })()`)
  await sleep(3000)
  ok('登录后跳转首页', (await evalJs('location.pathname')) !== '/login', '当前: ' + (await evalJs('location.pathname')))

  console.log('== 2. 我的主页 · 战力展示 ==')
  await goto(BASE + '/profile')
  await sleep(1500)
  const chip = await evalJs(`document.body.innerText.match(/⚔\\s*(\\d+)\\s*战力/)?.[1]`)
  ok('名帖显示战力徽章', !!chip, '⚔ ' + chip + ' 战力')
  const statPower = await evalJs(`(() => {
    const c = [...document.querySelectorAll('.stat-card')].find(x => x.querySelector('b')?.textContent.includes('⚔'))
    return c ? c.querySelector('b').textContent.trim() : null
  })()`)
  ok('统计条显示总战力卡', !!statPower, statPower)
  const powerDetail = await evalJs(`(() => {
    const c = [...document.querySelectorAll('.stat-card')].find(x => x.querySelector('b')?.textContent.includes('⚔'))
    return c ? c.querySelector('span').textContent.trim() : null
  })()`)
  ok('战力构成明细（境界+武器+丹药）', /境界.*武器.*丹药/.test(powerDetail || ''), powerDetail)

  console.log('== 3. 我的背包 · 使用按钮 ==')
  await evalJs(`(() => { const b=[...document.querySelectorAll('.tab-btn')].find(x=>x.textContent.includes('我的背包')); if(b) b.click(); return !!b })()`)
  await sleep(800)
  const bagText = await evalJs('document.querySelector(".list-zone")?.innerText || ""')
  ok('背包列出星辰剑', bagText.includes('星辰剑'), '')
  ok('背包显示装备/卸下按钮', /装 备|卸 下/.test(bagText), '')
  ok('背包显示丹药剩余', /余\s*\d+\s*枚/.test(bagText.replace(/\s+/g, ' ')), (bagText.match(/余\s*\d+\s*枚/) || [''])[0])
  ok('背包显示效果文案', bagText.includes('服后战力') || bagText.includes('装备后战力'), '')

  // 记录服用前战力，服用九转还魂丹后应 +260
  const before = parseInt(chip, 10) || 0
  const clicked = await evalJs(`(() => {
    const row = [...document.querySelectorAll('.bag-item')].find(x => x.textContent.includes('九转还魂丹'))
    if (!row) return 'NO_ROW'
    const btn = row.querySelector('.bag-use')
    if (!btn) return 'NO_BTN'
    btn.click(); return btn.textContent.trim()
  })()`)
  ok('点击服用九转还魂丹', clicked === '服 用', '按钮文案: ' + clicked)
  await sleep(2000)
  const toast = await evalJs(`document.body.innerText.match(/服用「九转还魂丹」[^\\n]*/)?.[0] || ''`)
  ok('toast 提示服用成功', toast.includes('战力 +260'), toast)
  const after = await evalJs(`parseInt(document.body.innerText.match(/⚔\\s*(\\d+)\\s*战力/)?.[1] || '0', 10)`)
  ok('战力实时 +260', after === before + 260, before + ' → ' + after)
  const remain = await evalJs(`(() => {
    const row = [...document.querySelectorAll('.bag-item')].find(x => x.textContent.includes('九转还魂丹'))
    return row ? (row.textContent.match(/余\\s*(\\d+)\\s*枚/) || [])[1] : null
  })()`)
  ok('剩余枚数 1→0', remain === '0', '余 ' + remain + ' 枚')
  const btnDisabled = await evalJs(`(() => {
    const row = [...document.querySelectorAll('.bag-item')].find(x => x.textContent.includes('九转还魂丹'))
    const btn = row && row.querySelector('.bag-use')
    return btn ? btn.disabled : null
  })()`)
  ok('用完后按钮禁用', btnDisabled === true, '')

  console.log('== 4. 武器装备/卸下 ==')
  const wBefore = await evalJs(`parseInt(document.body.innerText.match(/⚔\\s*(\\d+)\\s*战力/)?.[1] || '0', 10)`)
  const wBtn = await evalJs(`(() => {
    const row = [...document.querySelectorAll('.bag-item')].find(x => x.textContent.includes('星辰剑'))
    if (!row) return 'NO_ROW'
    const btn = row.querySelector('.bag-use')
    if (!btn) return 'NO_BTN'
    btn.click(); return btn.textContent.trim()
  })()`)
  ok('点击装备星辰剑', wBtn === '装 备', '按钮文案: ' + wBtn)
  await sleep(2000)
  const wAfter = await evalJs(`parseInt(document.body.innerText.match(/⚔\\s*(\\d+)\\s*战力/)?.[1] || '0', 10)`)
  ok('装备后战力 +600', wAfter === wBefore + 600, wBefore + ' → ' + wAfter)
  const equipTag = await evalJs(`(() => {
    const row = [...document.querySelectorAll('.bag-item')].find(x => x.textContent.includes('星辰剑'))
    return row && row.textContent.includes('装备中') ? '装备中' : 'NOT_EQUIPPED'
  })()`)
  ok('卡片显示「⚔ 装备中」标记', equipTag === '装备中', equipTag)

  console.log('== 5. 商店兑换 · 效果徽章 ==')
  await goto(BASE + '/shop')
  await sleep(2000)
  const effCount = await evalJs(`document.querySelectorAll('.effect-line').length`)
  ok('商品卡效果徽章 ≥12（六武器+六丹药）', effCount >= 12, '共 ' + effCount + ' 枚')
  const weaponBadge = await evalJs(`(() => {
    const card = [...document.querySelectorAll('.shop-card')].find(x => x.textContent.includes('星辰剑'))
    return card ? (card.querySelector('.effect-line')?.textContent.trim() || 'NO_BADGE') : 'NO_CARD'
  })()`)
  ok('星辰剑徽章文案正确', weaponBadge.includes('装备后战力 +600'), weaponBadge)
  const expBadge = await evalJs(`(() => {
    const card = [...document.querySelectorAll('.shop-card')].find(x => x.textContent.includes('神曦丹'))
    return card ? (card.querySelector('.effect-line')?.textContent.trim() || 'NO_BADGE') : 'NO_CARD'
  })()`)
  ok('神曦丹徽章为修为型', expBadge.includes('修为 +150'), expBadge)
  // 兑换弹层也应有物品效果行
  await evalJs(`(() => {
    const card = [...document.querySelectorAll('.shop-card')].find(x => x.textContent.includes('悟道丹'))
    if (card) card.click()
    return !!card
  })()`)
  await sleep(1200)
  const modalEff = await evalJs(`(() => {
    const row = [...document.querySelectorAll('.detail-rows .row')].find(x => x.textContent.includes('物品效果'))
    return row ? row.textContent.trim() : 'NO_ROW'
  })()`)
  ok('兑换弹层显示「物品效果」', modalEff.includes('物品效果') && modalEff.includes('修为 +300'), modalEff)
  // 检查横向溢出
  const overflow = await evalJs('document.documentElement.scrollWidth <= window.innerWidth')
  ok('1440px 无横向溢出', overflow, '')

  console.log(`\\n结果：${pass} PASS / ${fail} FAIL`)
} catch (e) {
  console.error('测试异常:', e.message)
  fail++
} finally {
  chrome.kill()
  process.exit(fail ? 1 : 0)
}
