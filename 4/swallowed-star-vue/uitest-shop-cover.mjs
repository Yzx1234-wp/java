// 无头 Chrome + CDP UI 冒烟测试：商店兑换宝物图（24 件）
import { spawn } from 'node:child_process'
import { mkdtempSync } from 'node:fs'
import { tmpdir } from 'node:os'
import { join } from 'node:path'

const CHROME = 'C:/Program Files (x86)/Google/Chrome/Application/chrome.exe'
const BASE = 'http://127.0.0.1:5173'
const PORT = 9352

let pass = 0, fail = 0
const ok = (name, cond, extra = '') => {
  if (cond) { pass++; console.log(`  PASS  ${name}${extra ? ' · ' + extra : ''}`) }
  else { fail++; console.log(`  FAIL  ${name}${extra ? ' · ' + extra : ''}`) }
}
const sleep = (ms) => new Promise((r) => setTimeout(r, ms))

const userDir = mkdtempSync(join(tmpdir(), 'cdp-shop-'))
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
const fs = await import('node:fs')
const OUT = 'D:/workSpace/java/4/swallowed-star-vue/outputs'
fs.mkdirSync(OUT, { recursive: true })
try {
  await send('Runtime.enable')
  ws.onmessage = (ev) => {
    const m = JSON.parse(ev.data)
    if (m.id && pending.has(m.id)) { pending.get(m.id)(m); pending.delete(m.id) }
    if (m.method === 'Runtime.exceptionThrown') consoleErrors.push(m.params.exceptionDetails.text)
  }

  console.log('== 1. 登录 ==')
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

  console.log('== 2. 进入商店兑换 ==')
  await goto(BASE + '/shop')
  await sleep(1400)

  const nav = await evalJs(`document.querySelector('.nav-item.active')?.textContent || ''`)
  ok('导航高亮为商店兑换', nav.includes('商店兑换'), nav)

  const cards = await evalJs(`document.querySelectorAll('.shop-card').length`)
  ok('商品卡片渲染 24 张', cards === 24, `实际 ${cards}`)

  const covers = await evalJs(`document.querySelectorAll('.shop-card .shop-cover img').length`)
  ok('每张卡片有宝物图', covers === 24, `实际 ${covers}`)

  // 逐屏滚动触发懒加载
  await evalJs(`(async () => { const el = document.querySelector('.shop-shell'); for (let y = 0; y <= el.scrollHeight; y += 600) { el.scrollTop = y; await new Promise(r => setTimeout(r, 120)); } el.scrollTop = 0; })()`)
  await sleep(1000)
  const loaded = await evalJs(`[...document.querySelectorAll('.shop-card .shop-cover img')].filter(i => i.complete && i.naturalWidth > 0).length`)
  ok('24 张宝物图全部加载成功', loaded === 24, `实际 ${loaded}`)

  const badSrc = await evalJs(`[...document.querySelectorAll('.shop-card .shop-cover img')].filter(i => !i.complete || i.naturalWidth === 0).map(i => i.getAttribute('src'))`)
  ok('无加载失败的图片', badSrc.length === 0, badSrc.join(','))

  const srcs = await evalJs(`[...document.querySelectorAll('.shop-card .shop-cover img')].map(i => i.getAttribute('src')).filter((s,i,a)=>a.indexOf(s)===i).sort((a,b)=>parseInt(a.match(/\\d+/)[0])-parseInt(b.match(/\\d+/)[0]))`)
  ok('图片路径为 /shop/{id}.jpg', srcs.length === 24 && srcs.every((s, i) => s === `/shop/${i + 1}.jpg`), srcs.slice(0,3).join(',') + '...')

  const overflow = await evalJs(`document.documentElement.scrollWidth <= window.innerWidth + 1`)
  ok('1500px 宽度无横向溢出', overflow)

  // 顶部截图
  await evalJs(`document.querySelector('.shop-shell').scrollTop = 0`)
  await sleep(400)
  let shot = await send('Page.captureScreenshot', { format: 'png', captureBeyondViewport: false })
  fs.writeFileSync(join(OUT, '商店兑换-宝物图列表.png'), Buffer.from(shot.result.data, 'base64'))
  console.log('  截图:', join(OUT, '商店兑换-宝物图列表.png'))

  // 滚动到商品区截图
  await evalJs(`document.querySelector('.result-head')?.scrollIntoView({block:'start'})`)
  await sleep(500)
  shot = await send('Page.captureScreenshot', { format: 'png', captureBeyondViewport: false })
  fs.writeFileSync(join(OUT, '商店兑换-宝物图卡片.png'), Buffer.from(shot.result.data, 'base64'))
  console.log('  截图:', join(OUT, '商店兑换-宝物图卡片.png'))

  // 点击第一张卡片看详情弹层封面
  await evalJs(`document.querySelector('.shop-card')?.click()`)
  await sleep(600)
  const detailCover = await evalJs(`(() => { const i = document.querySelector('.detail-cover img'); return i ? { src: i.getAttribute('src'), loaded: i.complete && i.naturalWidth > 0 } : null })()`)
  ok('详情弹层显示宝物图', detailCover && detailCover.loaded, JSON.stringify(detailCover))
  shot = await send('Page.captureScreenshot', { format: 'png', captureBeyondViewport: false })
  fs.writeFileSync(join(OUT, '商店兑换-宝物图详情弹层.png'), Buffer.from(shot.result.data, 'base64'))
  console.log('  截图:', join(OUT, '商店兑换-宝物图详情弹层.png'))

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
