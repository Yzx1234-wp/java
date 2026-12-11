// 无头 Chrome + CDP UI 冒烟测试：全服排行榜（四榜 / 我的名次 / 天骄双栏 / 响应式）
import { spawn } from 'node:child_process'
import { mkdtempSync, mkdirSync, writeFileSync } from 'node:fs'
import { tmpdir } from 'node:os'
import { join } from 'node:path'

const CHROME = 'C:/Program Files (x86)/Google/Chrome/Application/chrome.exe'
const BASE = 'http://127.0.0.1:5173'
const API = 'http://127.0.0.1:8081'
const PORT = 9370
const OUT = 'D:/workSpace/java/4/swallowed-star-vue/outputs'
mkdirSync(OUT, { recursive: true })

let pass = 0, fail = 0
const ok = (name, cond, extra = '') => {
  if (cond) { pass++; console.log(`  PASS  ${name}${extra ? ' · ' + extra : ''}`) }
  else { fail++; console.log(`  FAIL  ${name}${extra ? ' · ' + extra : ''}`) }
}
const sleep = (ms) => new Promise((r) => setTimeout(r, ms))

const userDir = mkdtempSync(join(tmpdir(), 'cdp-lb-'))
const chrome = spawn(CHROME, [
  '--headless=new', '--remote-debugging-port=' + PORT,
  '--user-data-dir=' + userDir, '--no-first-run', '--no-default-browser-check',
  '--window-size=1500,1000', 'about:blank'
], { stdio: 'ignore' })
await sleep(1500)

const list = await (await fetch(`http://127.0.0.1:${PORT}/json`)).json()
const page = list.find((t) => t.type === 'page')
const ws = new WebSocket(page.webSocketDebuggerUrl)
await new Promise((r) => { ws.onopen = r })

let msgId = 0
const pending = new Map()
const consoleErrors = []
ws.onmessage = (ev) => {
  const m = JSON.parse(ev.data)
  if (m.id && pending.has(m.id)) { pending.get(m.id)(m); pending.delete(m.id) }
  if (m.method === 'Runtime.exceptionThrown') consoleErrors.push(m.params.exceptionDetails.text)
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
  await sleep(1900)
}
async function shot(name) {
  const s = await send('Page.captureScreenshot', { format: 'png', captureBeyondViewport: true })
  writeFileSync(join(OUT, name), Buffer.from(s.result.data, 'base64'))
}
async function setWidth(w, h = 1000) {
  await send('Emulation.setDeviceMetricsOverride', { width: w, height: h, deviceScaleFactor: 1, mobile: false })
  await sleep(600)
}

try {
  await send('Runtime.enable')

  console.log('== 1. 登录并进入排行榜 ==')
  const lr = await fetch(API + '/api/auth/login', {
    method: 'POST', headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ username: 'admin', password: '123456' })
  })
  const ld = await lr.json()
  const token = ld.data && ld.data.token
  ok('后端登录返回 token', !!token)

  await goto(BASE + '/login')
  await evalJs(`(() => {
    localStorage.setItem('ss_token', ${JSON.stringify(token)})
    localStorage.setItem('ss_session', JSON.stringify({ username: 'admin', nickname: 'song', permission: 0 }))
    return true
  })()`)

  await goto(BASE + '/leaderboard')
  await sleep(1800)

  const nav = await evalJs(`document.querySelector('.nav-item.active')?.textContent || ''`)
  ok('导航高亮为「全服排行榜」', nav.includes('全服排行榜'), nav)
  const navCount = await evalJs(`document.querySelectorAll('.nav-menu .nav-item').length`)
  ok('导航共 12 项', navCount === 12, `实际 ${navCount}`)

  ok('四个页签渲染', (await evalJs(`document.querySelectorAll('.tab').length`)) === 4)
  ok('全站概览卡 4 张', (await evalJs(`document.querySelectorAll('.stat-card').length`)) === 4)
  ok('我的名次卡渲染', await evalJs(`!!document.querySelector('.me-card')`))
  ok('我的四项名次均有数字',
    (await evalJs(`Array.from(document.querySelectorAll('.mm i')).length`)) === 4 &&
    (await evalJs(`Array.from(document.querySelectorAll('.mm i')).every(e => /第 \\d+/.test(e.textContent))`)))

  const rows1 = await evalJs(`document.querySelectorAll('.lb-row').length`)
  ok('战力榜渲染 13 行', rows1 === 13, `实际 ${rows1}`)
  ok('前三名有特殊徽章', (await evalJs(`document.querySelector('.rank-badge')?.textContent.trim()`)) === '魁',
    await evalJs(`Array.from(document.querySelectorAll('.rank-badge')).slice(0,3).map(e=>e.textContent.trim()).join('/')`))
  ok('榜首显示 2300 战力', (await evalJs(`document.querySelector('.lb-row .metric b')?.textContent.trim()`)) === '2,300',
    await evalJs(`document.querySelector('.lb-row .metric b')?.textContent.trim()`))
  ok('我的行被高亮', await evalJs(`!!document.querySelector('.lb-row.mine')`))
  await shot('排行榜-战力榜.png')

  console.log('== 2. 切换积分榜 ==')
  await evalJs(`document.querySelectorAll('.tab')[1].click(); true`)
  await sleep(700)
  ok('积分榜标题切换', (await evalJs(`document.querySelector('.board-head h3')?.textContent || ''`)).includes('积分榜'))
  ok('积分榜单位=累计积分', (await evalJs(`document.querySelector('.lb-row .metric .u')?.textContent || ''`)) === '累计积分',
    await evalJs(`document.querySelector('.lb-row .metric .u')?.textContent`))
  ok('积分榜榜首 7000', (await evalJs(`document.querySelector('.lb-row .metric b')?.textContent.trim()`)) === '7,000',
    await evalJs(`document.querySelector('.lb-row .metric b')?.textContent.trim()`))
  ok('积分行显示可用积分', (await evalJs(`document.querySelector('.who-sub')?.textContent || ''`)).includes('可用'))
  await shot('排行榜-积分榜.png')

  console.log('== 3. 切换境界榜 ==')
  await evalJs(`document.querySelectorAll('.tab')[2].click(); true`)
  await sleep(700)
  ok('境界榜标题切换', (await evalJs(`document.querySelector('.board-head h3')?.textContent || ''`)).includes('境界榜'))
  const realmUnit = await evalJs(`document.querySelector('.lb-row .metric .u')?.textContent || ''`)
  ok('境界榜展示「第 N 境」', /第 \d+ 境/.test(realmUnit), realmUnit)
  const realmTop = await evalJs(`document.querySelector('.lb-row .metric b')?.textContent.trim() || ''`)
  ok('境界榜首位准仙帝', realmTop === '准仙帝', realmTop)
  await shot('排行榜-境界榜.png')

  console.log('== 4. 切换天骄榜（双栏）==')
  await evalJs(`document.querySelectorAll('.tab')[3].click(); true`)
  await sleep(700)
  ok('天骄榜标题切换', (await evalJs(`document.querySelector('.board-head h3')?.textContent || ''`)).includes('天骄榜'))
  const tiers = await evalJs(`Array.from(document.querySelectorAll('.lb-row .tier-chip')).map(e => e.textContent.trim())`)
  ok('玩家行显示天骄段位', tiers.length >= 10 && tiers[0] === '盖世天骄', `${tiers.length} 个 · 首位 ${tiers[0]}`)
  const charCards = await evalJs(`document.querySelectorAll('.char-card').length`)
  ok('人物志天骄栏渲染 NPC 卡', charCards === 20, `实际 ${charCards}`)
  ok('人物志首位石昊', (await evalJs(`document.querySelector('.char-card .char-name b')?.textContent || ''`)) === '石昊')
  ok('天骄分解说明存在', (await evalJs(`document.querySelectorAll('.note-item').length`)) === 4)
  await shot('排行榜-天骄榜.png')

  console.log('== 5. 响应式（四档宽度无横向溢出）==')
  for (const w of [1500, 1366, 1200, 1024]) {
    await setWidth(w)
    const ov = await evalJs(`document.documentElement.scrollWidth - document.documentElement.clientWidth`)
    ok(`${w}px 无横向溢出`, ov <= 1, `溢出 ${ov}px`)
  }
  await setWidth(760)
  ok('760px 窄屏仍有两栏→单列折叠', (await evalJs(`getComputedStyle(document.querySelector('.lb-row')).gridTemplateColumns.split(' ').length`)) <= 2)
  await shot('排行榜-窄屏.png')
  await setWidth(1500)

  console.log('== 6. 导航跳转 ==')
  await evalJs(`(() => { const b = Array.from(document.querySelectorAll('.nav-item')).find(e => e.textContent.includes('每日签到')); b && b.click(); return true })()`)
  await sleep(1500)
  ok('点击导航「每日签到」跳转成功', (await evalJs(`location.pathname`)) === '/daily', await evalJs(`location.pathname`))

  ok('无 JS 运行时异常', consoleErrors.length === 0, consoleErrors.slice(0, 2).join(' | '))

} catch (e) {
  console.log('!! 脚本异常: ' + e.message)
  fail++
} finally {
  console.log(`\n==== 结果: PASS ${pass} · FAIL ${fail} ====`)
  try { chrome.kill() } catch { /* ignore */ }
  process.exit(fail === 0 ? 0 : 1)
}
