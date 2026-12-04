// 无头 Chrome + CDP：验证商店/拍卖行卡面图标已删、封面图仍在
import { spawn } from 'node:child_process'
import { mkdtempSync } from 'node:fs'
import { tmpdir } from 'node:os'
import { join } from 'node:path'

const CHROME = 'C:/Program Files (x86)/Google/Chrome/Application/chrome.exe'
const BASE = 'http://127.0.0.1:5173'
const PORT = 9354

let pass = 0, fail = 0
const ok = (name, cond, extra = '') => {
  if (cond) { pass++; console.log(`  PASS  ${name}${extra ? ' · ' + extra : ''}`) }
  else { fail++; console.log(`  FAIL  ${name}${extra ? ' · ' + extra : ''}`) }
}
const sleep = (ms) => new Promise((r) => setTimeout(r, ms))

const userDir = mkdtempSync(join(tmpdir(), 'cdp-glyph-'))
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
const fs = await import('node:fs')
const OUT = 'D:/workSpace/java/4/swallowed-star-vue/outputs'
fs.mkdirSync(OUT, { recursive: true })

try {
  await send('Runtime.enable')
  ws.onmessage = (ev) => {
    const m = JSON.parse(ev.data)
    if (m.id && pending.has(m.id)) { pending.get(m.id)(m); pending.delete(m.id) }
  }

  const loginRes = await fetch('http://127.0.0.1:8081/api/auth/login', {
    method: 'POST', headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ username: 'admin', password: '123456' })
  })
  const loginData = await loginRes.json()
  const token = loginData.data && loginData.data.token
  await goto(BASE + '/login')
  await evalJs(`(() => {
    localStorage.setItem('ss_token', ${JSON.stringify(token)})
    localStorage.setItem('ss_session', JSON.stringify({ username: 'admin', nickname: 'song', permission: 0 }))
    return true
  })()`)

  console.log('== 商店兑换 ==')
  await goto(BASE + '/shop')
  await sleep(1200)
  const shopCards = await evalJs(`document.querySelectorAll('.shop-card').length`)
  ok('商店 24 卡渲染', shopCards === 24, `实际 ${shopCards}`)
  const shopGlyph = await evalJs(`document.querySelectorAll('.shop-card .glyph, .detail-panel .glyph').length`)
  ok('商店卡面/弹层 glyph 已移除', shopGlyph === 0, `实际 ${shopGlyph}`)
  const shopCovers = await evalJs(`document.querySelectorAll('.shop-card .shop-cover img').length`)
  ok('商店封面图仍在', shopCovers === 24, `实际 ${shopCovers}`)
  await evalJs(`(async () => { const el = document.querySelector('.shop-shell'); for (let y=0;y<=el.scrollHeight;y+=600){el.scrollTop=y;await new Promise(r=>setTimeout(r,100))} el.scrollTop=0 })()`)
  await sleep(800)
  const shopLoaded = await evalJs(`[...document.querySelectorAll('.shop-card .shop-cover img')].filter(i=>i.complete&&i.naturalWidth>0).length`)
  ok('商店 24 张封面加载', shopLoaded === 24, `实际 ${shopLoaded}`)
  await evalJs(`document.querySelector('.result-head')?.scrollIntoView({block:'start'})`)
  await sleep(400)
  let shot = await send('Page.captureScreenshot', { format: 'png', captureBeyondViewport: false })
  fs.writeFileSync(join(OUT, '商店兑换-无卡面图标.png'), Buffer.from(shot.result.data, 'base64'))
  console.log('  截图:', join(OUT, '商店兑换-无卡面图标.png'))

  console.log('== 拍卖行 ==')
  await goto(BASE + '/auction')
  await sleep(1200)
  const auCards = await evalJs(`document.querySelectorAll('.au-card').length`)
  ok('拍卖行 6 卡渲染', auCards === 6, `实际 ${auCards}`)
  const auGlyph = await evalJs(`document.querySelectorAll('.au-card .glyph, .detail-panel .glyph').length`)
  ok('拍卖行卡面/弹层 glyph 已移除', auGlyph === 0, `实际 ${auGlyph}`)
  const auCovers = await evalJs(`document.querySelectorAll('.au-card .au-cover img').length`)
  ok('拍卖行封面图仍在', auCovers === 6, `实际 ${auCovers}`)
  await evalJs(`(async () => { const el = document.querySelector('.au-shell')||document.scrollingElement; for (let y=0;y<=el.scrollHeight;y+=600){el.scrollTop=y;await new Promise(r=>setTimeout(r,100))} el.scrollTop=0 })()`)
  await sleep(800)
  const auLoaded = await evalJs(`[...document.querySelectorAll('.au-card .au-cover img')].filter(i=>i.complete&&i.naturalWidth>0).length`)
  ok('拍卖行 6 张封面加载', auLoaded === 6, `实际 ${auLoaded}`)
  const overflow = await evalJs(`document.documentElement.scrollWidth <= window.innerWidth + 1`)
  ok('1500px 无横向溢出', overflow)
  await evalJs(`document.querySelector('.result-head')?.scrollIntoView({block:'start'})`)
  await sleep(400)
  shot = await send('Page.captureScreenshot', { format: 'png', captureBeyondViewport: false })
  fs.writeFileSync(join(OUT, '拍卖行-无卡面图标.png'), Buffer.from(shot.result.data, 'base64'))
  console.log('  截图:', join(OUT, '拍卖行-无卡面图标.png'))

} catch (e) {
  fail++
  console.log('  ERROR', e.message)
} finally {
  ws.close()
  chrome.kill()
}
console.log(`\n结果: ${pass} PASS / ${fail} FAIL`)
process.exit(fail ? 1 : 0)
