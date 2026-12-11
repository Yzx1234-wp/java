// 全站导航回归：13 个前台页面在批量插入「全服排行榜」后是否仍然正确
import { spawn } from 'node:child_process'
import { mkdtempSync } from 'node:fs'
import { tmpdir } from 'node:os'
import { join } from 'node:path'

const CHROME = 'C:/Program Files (x86)/Google/Chrome/Application/chrome.exe'
const BASE = 'http://127.0.0.1:5173'
const PORT = 9420
const sleep = (ms) => new Promise((r) => setTimeout(r, ms))

let pass = 0, fail = 0
const ok = (n, c, e = '') => {
  if (c) { pass++; console.log(`  PASS  ${n}${e ? ' · ' + e : ''}`) }
  else { fail++; console.log(`  FAIL  ${n}${e ? ' · ' + e : ''}`) }
}

const PAGES = [
  ['/home', '功法首页'], ['/characters', '人物介绍'], ['/leaderboard', '全服排行榜'],
  ['/realms', '秘境首页'], ['/quests', '任务接取'], ['/shop', '商店兑换'],
  ['/auction', '拍卖行'], ['/cultivation', '修炼境界'], ['/friends', '好友'],
  ['/friends/chat', '好友'], ['/battle', '大荒斗法'], ['/daily', '每日签到'], ['/profile', '我的主页']
]

const chrome = spawn(CHROME, ['--headless=new', '--remote-debugging-port=' + PORT,
  '--user-data-dir=' + mkdtempSync(join(tmpdir(), 'cdp-nav-')), '--no-first-run',
  '--window-size=1500,950', 'about:blank'], { stdio: 'ignore' })
await sleep(1500)
const list = await (await fetch(`http://127.0.0.1:${PORT}/json`)).json()
const ws = new WebSocket(list.find((t) => t.type === 'page').webSocketDebuggerUrl)
await new Promise((r) => { ws.onopen = r })
let id = 0; const pending = new Map(); const errs = []
ws.onmessage = (e) => {
  const m = JSON.parse(e.data)
  if (m.id && pending.has(m.id)) { pending.get(m.id)(m); pending.delete(m.id) }
  if (m.method === 'Runtime.exceptionThrown') errs.push(m.params.exceptionDetails.text)
}
const send = (m, p = {}) => new Promise((res) => { const i = ++id; pending.set(i, res); ws.send(JSON.stringify({ id: i, method: m, params: p })) })
const js = async (expr) => {
  const r = await send('Runtime.evaluate', { expression: expr, returnByValue: true, awaitPromise: true })
  return r.result?.result?.value
}

try {
  await send('Runtime.enable')
  const lr = await fetch('http://127.0.0.1:8081/api/auth/login', {
    method: 'POST', headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ username: 'admin', password: '123456' })
  })
  const token = (await lr.json()).data.token
  await send('Page.enable')
  await send('Page.navigate', { url: BASE + '/login' })
  await sleep(1400)
  await js(`localStorage.setItem('ss_token','${token}');localStorage.setItem('ss_session',JSON.stringify({username:'admin',nickname:'song',permission:0}));true`)

  for (const [path, activeLabel] of PAGES) {
    await send('Page.navigate', { url: BASE + path })
    await sleep(1800)
    const navCount = await js(`document.querySelectorAll('.nav-menu .nav-item').length`)
    const labels = await js(`Array.from(document.querySelectorAll('.nav-menu .nav-item')).map(e => e.textContent.trim())`)
    const active = await js(`document.querySelector('.nav-menu .nav-item.active')?.textContent.trim() || ''`)
    const hasEntry = Array.isArray(labels) && labels.includes('全服排行榜')
    const singleLine = await js(`Array.from(document.querySelectorAll('.nav-item')).every(e => e.getBoundingClientRect().height < 42)`)

    await send('Emulation.setDeviceMetricsOverride', { width: 1500, height: 950, deviceScaleFactor: 1, mobile: false })
    await sleep(350)
    const ov1500 = await js(`document.documentElement.scrollWidth - document.documentElement.clientWidth`)
    await send('Emulation.setDeviceMetricsOverride', { width: 1200, height: 950, deviceScaleFactor: 1, mobile: false })
    await sleep(350)
    const ov1200 = await js(`document.documentElement.scrollWidth - document.documentElement.clientWidth`)
    const navScroll = await js(`(() => { const n = document.querySelector('.topnav'); return n.scrollWidth - n.clientWidth })()`)
    await send('Emulation.setDeviceMetricsOverride', { width: 1500, height: 950, deviceScaleFactor: 1, mobile: false })
    await sleep(300)

    ok(`${path} 导航 12 项`, navCount === 12, `实际 ${navCount}`)
    ok(`${path} 含「全服排行榜」入口`, hasEntry)
    ok(`${path} 高亮正确`, active === activeLabel, `${active || '无'} / 期望 ${activeLabel}`)
    ok(`${path} 导航单行不折行`, singleLine === true)
    ok(`${path} 1500/1200 无横向溢出`, ov1500 <= 1 && ov1200 <= 1 && navScroll <= 1, `${ov1500}/${ov1200}/${navScroll}`)
  }

  ok('全站无 JS 运行时异常', errs.length === 0, errs.slice(0, 2).join(' | '))
} catch (e) {
  console.log('!! 脚本异常: ' + e.message); fail++
} finally {
  console.log(`\n==== 结果: PASS ${pass} · FAIL ${fail} ====`)
  try { chrome.kill() } catch { /* ignore */ }
  process.exit(fail === 0 ? 0 : 1)
}
