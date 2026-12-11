// 无头 Chrome + CDP UI 冒烟测试：每日签到 + 日常任务页
import { spawn } from 'node:child_process'
import { mkdtempSync, mkdirSync, writeFileSync } from 'node:fs'
import { tmpdir } from 'node:os'
import { join } from 'node:path'

const CHROME = 'C:/Program Files (x86)/Google/Chrome/Application/chrome.exe'
const BASE = 'http://127.0.0.1:5173'
const API = 'http://127.0.0.1:8081'
const PORT = 9360
const OUT = 'D:/workSpace/java/4/swallowed-star-vue/outputs'
mkdirSync(OUT, { recursive: true })

let pass = 0, fail = 0
const ok = (name, cond, extra = '') => {
  if (cond) { pass++; console.log(`  PASS  ${name}${extra ? ' · ' + extra : ''}`) }
  else { fail++; console.log(`  FAIL  ${name}${extra ? ' · ' + extra : ''}`) }
}
const sleep = (ms) => new Promise((r) => setTimeout(r, ms))

const userDir = mkdtempSync(join(tmpdir(), 'cdp-daily-'))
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

try {
  await send('Runtime.enable')

  console.log('== 1. 登录取 token ==')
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
    localStorage.setItem('ss_session', JSON.stringify({ username: 'admin', nickname: 'admin', permission: 0 }))
    return true
  })()`)

  console.log('== 2. 进入每日签到页 ==')
  await goto(BASE + '/daily')
  await sleep(1600)

  const nav = await evalJs(`document.querySelector('.nav-item.active')?.textContent || ''`)
  ok('导航高亮为「每日签到」', nav.includes('每日签到'), nav)

  const navCount = await evalJs(`document.querySelectorAll('.nav-menu .nav-item').length`)
  ok('导航共 11 项', navCount === 11, `实际 ${navCount}`)

  const streak = await evalJs(`document.querySelector('.streak-num')?.innerText || ''`)
  ok('签到卡渲染连续天数', streak.length > 0, streak.replace(/\\s+/g, ' '))

  const taskCards = await evalJs(`document.querySelectorAll('.task-card').length`)
  ok('日常任务卡渲染 8 张', taskCards === 8, `实际 ${taskCards}`)

  const goBtns = await evalJs(`document.querySelectorAll('.btn-go').length`)
  ok('未完成任务有「去完成」按钮', goBtns > 0, `${goBtns} 个`)

  const weekDots = await evalJs(`document.querySelectorAll('.week-dot').length`)
  ok('七日进度格渲染', weekDots === 7, `实际 ${weekDots}`)

  const ledger = await evalJs(`document.querySelectorAll('.ledger-item').length`)
  ok('积分账本 4 项', ledger === 4, `实际 ${ledger}`)

  const overflow = await evalJs(`document.documentElement.scrollWidth - document.documentElement.clientWidth`)
  ok('1500px 无横向溢出', overflow <= 1, `溢出 ${overflow}px`)

  await shot('每日签到-页面.png')

  console.log('== 3. 点击签到 ==')
  const before = await evalJs(`document.querySelector('.points-chip')?.textContent || ''`)
  const signedBefore = await evalJs(`document.querySelector('.btn-checkin')?.disabled`)
  await evalJs(`document.querySelector('.btn-checkin').click(); true`)
  await sleep(1600)
  const after = await evalJs(`document.querySelector('.points-chip')?.textContent || ''`)
  const signedAfter = await evalJs(`document.querySelector('.btn-checkin')?.disabled`)
  const btnText = await evalJs(`document.querySelector('.btn-checkin')?.innerText.trim() || ''`)
  ok('点击后签到按钮变「今日已签」并禁用', signedAfter === true && /已签/.test(btnText), btnText)
  ok('签名后积分徽章有变化', before !== after || signedBefore === true, `${before.trim()} → ${after.trim()}`)
  await shot('每日签到-已签.png')

  console.log('== 4. 「去完成」跳转 ==')
  const firstRoute = await evalJs(`document.querySelector('.btn-go') ? true : false`)
  if (firstRoute) {
    await evalJs(`document.querySelector('.btn-go').click(); true`)
    await sleep(1600)
    const url = await evalJs(`location.pathname`)
    ok('点击去完成跳转到对应模块', url !== '/daily', url)
    await shot('每日签到-去完成跳转.png')
  } else {
    ok('点击去完成跳转到对应模块', false, '无去完成按钮')
  }

  ok('无 JS 运行时异常', consoleErrors.length === 0, consoleErrors.slice(0, 2).join(' | '))

} catch (e) {
  console.log('!! 脚本异常: ' + e.message)
  fail++
} finally {
  console.log(`\n==== 结果: PASS ${pass} · FAIL ${fail} ====`)
  try { chrome.kill() } catch { /* ignore */ }
  process.exit(fail === 0 ? 0 : 1)
}
