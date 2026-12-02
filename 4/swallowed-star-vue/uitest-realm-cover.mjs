// 无头 Chrome + CDP UI 冒烟测试：秘境首页封面图 + 卡面图标已删除
import { spawn } from 'node:child_process'
import { mkdtempSync } from 'node:fs'
import { tmpdir } from 'node:os'
import { join } from 'node:path'

const CHROME = 'C:/Program Files (x86)/Google/Chrome/Application/chrome.exe'
const BASE = 'http://127.0.0.1:5173'
const PORT = 9341

let pass = 0, fail = 0
const ok = (name, cond, extra = '') => {
  if (cond) { pass++; console.log(`  PASS  ${name}${extra ? ' · ' + extra : ''}`) }
  else { fail++; console.log(`  FAIL  ${name}${extra ? ' · ' + extra : ''}`) }
}
const sleep = (ms) => new Promise((r) => setTimeout(r, ms))

const userDir = mkdtempSync(join(tmpdir(), 'cdp-realm-'))
const chrome = spawn(CHROME, [
  '--headless=new', '--remote-debugging-port=' + PORT,
  '--user-data-dir=' + userDir, '--no-first-run', '--no-default-browser-check',
  '--window-size=1500,950', 'about:blank'
], { stdio: 'ignore' })
await sleep(1500)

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

const consoleErrors = []
try {
  await send('Runtime.enable')
  ws.onmessage = (ev) => {
    const m = JSON.parse(ev.data)
    if (m.id && pending.has(m.id)) { pending.get(m.id)(m); pending.delete(m.id) }
    if (m.method === 'Runtime.exceptionThrown') consoleErrors.push(m.params.exceptionDetails.text)
  }

  console.log('== 1. 登录 ==')
  // 直接调后端拿 token 写入 localStorage（与 useAuth.js 同键名），绕过 UI 自动化填报的不稳定
  const loginRes = await fetch('http://127.0.0.1:8081/api/auth/login', {
    method: 'POST', headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ username: 'admin', password: '123456' })
  })
  const loginData = await loginRes.json()
  const token = loginData.data && loginData.data.token
  ok('后端登录返回 token', !!token)
  await goto(BASE + '/login')
  await evalJs(`(() => {
    localStorage.setItem('ss_token', ${JSON.stringify(token)})
    localStorage.setItem('ss_session', JSON.stringify({ username: 'admin', nickname: 'song', permission: 0 }))
    return true
  })()`)

  console.log('== 2. 进入秘境首页 ==')
  await goto(BASE + '/realms')
  await sleep(1200)

  const nav = await evalJs(`document.querySelector('.nav-item.active')?.textContent || ''`)
  ok('导航高亮为秘境首页', nav.includes('秘境首页'), nav)

  const cards = await evalJs(`document.querySelectorAll('.realm-card').length`)
  ok('秘境卡片渲染 8 张', cards === 8, `实际 ${cards}`)

  const glyphs = await evalJs(`document.querySelectorAll('.realm-card .glyph, .detail-panel .glyph').length`)
  ok('卡面图标 glyph 已全部移除', glyphs === 0, `实际 ${glyphs}`)

  const covers = await evalJs(`document.querySelectorAll('.realm-card .realm-cover img').length`)
  ok('每张卡片有封面图', covers === 8, `实际 ${covers}`)

  const loaded = await evalJs(`[...document.querySelectorAll('.realm-card .realm-cover img')].filter(i => i.complete && i.naturalWidth > 0).length`)
  ok('8 张封面图全部加载成功', loaded === 8, `实际 ${loaded}`)

  const srcs = await evalJs(`[...document.querySelectorAll('.realm-card .realm-cover img')].map(i => i.getAttribute('src'))`)
  ok('封面路径为 /realm/{id}.jpg', srcs.every((s, i) => s === `/realm/${i + 1}.jpg`), srcs.join(','))

  // 点击第一张卡片看详情弹层
  await evalJs(`document.querySelector('.realm-card')?.click()`)
  await sleep(600)
  const detailCover = await evalJs(`(() => { const i = document.querySelector('.detail-cover img'); return i ? { src: i.getAttribute('src'), loaded: i.complete && i.naturalWidth > 0 } : null })()`)
  ok('详情弹层显示封面图', detailCover && detailCover.loaded, JSON.stringify(detailCover))

  const detailGlyph = await evalJs(`document.querySelectorAll('.detail-panel .glyph').length`)
  ok('详情弹层卡面图标已移除', detailGlyph === 0, `实际 ${detailGlyph}`)

  const overflow = await evalJs(`document.documentElement.scrollWidth <= window.innerWidth + 1`)
  ok('1500px 宽度无横向溢出', overflow)

  // 截图
  const shot = await send('Page.captureScreenshot', { format: 'png', captureBeyondViewport: false })
  const fs = await import('node:fs')
  const outPath = 'D:/workSpace/java/4/swallowed-star-vue/outputs/秘境首页-厚涂封面.png'
  fs.mkdirSync('D:/workSpace/java/4/swallowed-star-vue/outputs', { recursive: true })
  fs.writeFileSync(outPath, Buffer.from(shot.result.data, 'base64'))
  console.log('  截图:', outPath)

  ok('无 JS 异常', consoleErrors.length === 0, consoleErrors.join('|'))
} catch (e) {
  fail++
  console.log('  ERROR', e.message)
} finally {
  ws.close()
  chrome.kill()
}
console.log(`\n结果: ${pass} PASS / ${fail} FAIL`)
process.exit(fail ? 1 : 0)
