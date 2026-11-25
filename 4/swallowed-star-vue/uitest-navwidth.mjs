// 测量 topnav 在多档宽度下是否溢出（无头 Chrome + CDP）
import { spawn } from 'node:child_process'
import { mkdtempSync } from 'node:fs'
import { tmpdir } from 'node:os'
import { join } from 'node:path'

const CHROME = 'C:/Program Files (x86)/Google/Chrome/Application/chrome.exe'
const PORT = 9335
const WIDTHS = [1920, 1500, 1366, 1280, 1200, 1080, 1000, 900, 820, 780, 700, 600]

let pass = 0, fail = 0
const sleep = (ms) => new Promise((r) => setTimeout(r, ms))

const userDir = mkdtempSync(join(tmpdir(), 'cdp-'))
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
  return r.result && r.result.result ? r.result.result.value : undefined
}
async function setWidth(w) {
  await send('Emulation.setDeviceMetricsOverride', { width: w, height: 900, deviceScaleFactor: 1, mobile: false })
  await sleep(500)
}

await send('Page.enable')
await send('Page.navigate', { url: 'http://127.0.0.1:5173/login' })
await sleep(2000)

// 先登录（/home 有 topnav 且需要 token）
await evalJs(`(() => {
  const u = document.querySelector('input[type="text"], input:not([type="password"])')
  const p = document.querySelector('input[type="password"]')
  const set = Object.getOwnPropertyDescriptor(window.HTMLInputElement.prototype, 'value').set
  set.call(u, 'admin'); u.dispatchEvent(new Event('input', { bubbles: true }))
  set.call(p, '123456'); p.dispatchEvent(new Event('input', { bubbles: true }))
  const b = document.querySelector('button.btn-primary'); if (b) b.click()
  return true
})()`)
await sleep(3000)
await send('Page.navigate', { url: 'http://127.0.0.1:5173/home' })
await sleep(1800)

for (const w of WIDTHS) {
  await setWidth(w)
  const r = await evalJs(`(() => {
    const nav = document.querySelector('.topnav')
    if (!nav) return 'NO_NAV'
    return JSON.stringify({
      over: document.documentElement.scrollWidth > window.innerWidth,
      scrollW: document.documentElement.scrollWidth,
      innerW: window.innerWidth,
      navHidden: getComputedStyle(document.querySelector('.nav-menu')).display === 'none'
    })
  })()`)
  const d = JSON.parse(r)
  const status = d.over ? 'FAIL' : 'OK  '
  if (d.over) fail++; else pass++
  console.log(`${status} ${String(w).padStart(4)}px  scrollW=${d.scrollW} innerW=${d.innerW} nav=${d.navHidden ? 'hidden' : 'shown'}`)
}

console.log(`\n结果：${pass} OK / ${fail} FAIL`)
chrome.kill()
process.exit(fail ? 1 : 0)
