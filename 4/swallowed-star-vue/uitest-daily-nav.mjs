// 11 页导航回归：数量 / 每日签到入口 / active 高亮 / 多宽度横向溢出
import { spawn } from 'node:child_process'
import { mkdtempSync } from 'node:fs'
import { tmpdir } from 'node:os'
import { join } from 'node:path'

const CHROME = 'C:/Program Files (x86)/Google/Chrome/Application/chrome.exe'
const BASE = 'http://127.0.0.1:5173'
const API = 'http://127.0.0.1:8081'
const PORT = 9361

let pass = 0, fail = 0
const ok = (n, c, e = '') => { if (c) { pass++; console.log(`  PASS  ${n}${e ? ' · ' + e : ''}`) } else { fail++; console.log(`  FAIL  ${n}${e ? ' · ' + e : ''}`) } }
const sleep = (ms) => new Promise((r) => setTimeout(r, ms))

const userDir = mkdtempSync(join(tmpdir(), 'cdp-nav-'))
const chrome = spawn(CHROME, ['--headless=new', '--remote-debugging-port=' + PORT,
  '--user-data-dir=' + userDir, '--no-first-run', '--no-default-browser-check',
  '--window-size=1500,1000', 'about:blank'], { stdio: 'ignore' })
await sleep(1500)

const list = await (await fetch(`http://127.0.0.1:${PORT}/json`)).json()
const page = list.find((t) => t.type === 'page')
const ws = new WebSocket(page.webSocketDebuggerUrl)
await new Promise((r) => { ws.onopen = r })

let id = 0; const pending = new Map(); const errs = []
ws.onmessage = (ev) => { const m = JSON.parse(ev.data); if (m.id && pending.has(m.id)) { pending.get(m.id)(m); pending.delete(m.id) } if (m.method === 'Runtime.exceptionThrown') errs.push(m.params.exceptionDetails.text) }
const send = (method, params = {}) => new Promise((res) => { const i = ++id; pending.set(i, res); ws.send(JSON.stringify({ id: i, method, params })) })
async function evalJs(expr) {
  const r = await send('Runtime.evaluate', { expression: expr, returnByValue: true, awaitPromise: true })
  if (r.result && r.result.exceptionDetails) throw new Error(JSON.stringify(r.result.exceptionDetails).slice(0, 200))
  return r.result && r.result.result ? r.result.result.value : undefined
}
async function goto(url) { await send('Page.enable'); await send('Page.navigate', { url }); await sleep(1700) }
async function setWidth(w) { await send('Emulation.setDeviceMetricsOverride', { width: w, height: 900, deviceScaleFactor: 1, mobile: false }); await sleep(500) }

try {
  await send('Runtime.enable')
  const lr = await fetch(API + '/api/auth/login', { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ username: 'admin', password: '123456' }) })
  const token = (await lr.json()).data.token
  await goto(BASE + '/login')
  await evalJs(`localStorage.setItem('ss_token', ${JSON.stringify(token)}); localStorage.setItem('ss_session', ${JSON.stringify(JSON.stringify({ username: 'admin', nickname: 'admin', permission: 0 }))}); true`)

  const pages = [
    ['/home', '功法首页'], ['/characters', '人物介绍'], ['/realms', '秘境首页'],
    ['/quests', '任务接取'], ['/shop', '商店兑换'], ['/auction', '拍卖行'],
    ['/cultivation', '修炼境界'], ['/friends', '好友'], ['/battle', '大荒斗法'],
    ['/daily', '每日签到'], ['/profile', '我的主页']
  ]

  for (const [path, activeLabel] of pages) {
    console.log(`\n== ${path} ==`)
    await setWidth(1500)
    await goto(BASE + path)
    await sleep(700)

    const count = await evalJs(`document.querySelectorAll('.nav-menu .nav-item').length`)
    ok('导航 11 项', count === 11, `实际 ${count}`)

    const hasDaily = await evalJs(`[...document.querySelectorAll('.nav-menu .nav-item')].some(b => b.textContent.includes('每日签到'))`)
    ok('含「每日签到」入口', hasDaily === true)

    const active = await evalJs(`document.querySelector('.nav-menu .nav-item.active')?.textContent.trim() || '(无)'`)
    ok('active 高亮正确', active === activeLabel, `实际「${active}」`)

    // 多宽度溢出（≤760 菜单隐藏，测 1500/1366/1200/1024）
    let worst = 0, worstW = 0
    for (const w of [1500, 1366, 1200, 1024]) {
      await setWidth(w)
      const ov = await evalJs(`document.documentElement.scrollWidth - document.documentElement.clientWidth`)
      if (ov > worst) { worst = ov; worstW = w }
    }
    ok('各宽度无横向溢出', worst <= 1, worst > 1 ? `最差 ${worst}px @${worstW}` : '最大 0px')
  }

  ok('\n全站无 JS 异常', errs.length === 0, errs.slice(0, 2).join(' | '))
} catch (e) {
  console.log('!! 异常: ' + e.message); fail++
} finally {
  console.log(`\n==== 结果: PASS ${pass} · FAIL ${fail} ====`)
  try { chrome.kill() } catch { /* ignore */ }
  process.exit(fail === 0 ? 0 : 1)
}
