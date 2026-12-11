// 头像全链路 UI 测试：上传 → 刷新保留 → 后台显示 → 管理员清除
import { spawn } from 'node:child_process'
import { mkdtempSync, writeFileSync, mkdirSync } from 'node:fs'
import { tmpdir } from 'node:os'
import { join } from 'node:path'

const CHROME = 'C:/Program Files (x86)/Google/Chrome/Application/chrome.exe'
const BASE = 'http://127.0.0.1:5173'
const PORT = 9367
const PNG = 'iVBORw0KGgoAAAANSUhEUgAAAEAAAABACAIAAAAlC+aJAAAAeklEQVR4nO3PUQkAIBTAwJfOxGYyhyH8OITBAtzm7PV1wwUNaEEDWtCAFjSgBQ1oQQNa0IAWNKAFDWhBA1rQgBY0oAUNaEEDWtCAFjSgBQ1oQQNa0IAWNKAFDWhBA1rQgBY0oAUNaEEDWtCAFjSgBQ1oQQNa0IAWPHYBm4wBw3h2BVsAAAAASUVORK5CYII='
const OUT = 'D:/workSpace/java/4/swallowed-star-vue/outputs'
mkdirSync(OUT, { recursive: true })
let pass = 0, fail = 0
const ok = (name, cond, extra = '') => {
  if (cond) { pass++; console.log(`  PASS  ${name}${extra ? ' · ' + extra : ''}`) }
  else { fail++; console.log(`  FAIL  ${name}${extra ? ' · ' + extra : ''}`) }
}
const sleep = (ms) => new Promise((r) => setTimeout(r, ms))
const userDir = mkdtempSync(join(tmpdir(), 'cdp-avatar-'))
const pngPath = join(userDir, 'avatar.png')
writeFileSync(pngPath, Buffer.from(PNG, 'base64'))
const chrome = spawn(CHROME, ['--headless=new', '--remote-debugging-port=' + PORT,
  '--user-data-dir=' + userDir, '--no-first-run', '--no-default-browser-check',
  '--window-size=1500,950', 'about:blank'], { stdio: 'ignore' })
await sleep(1500)
const list = await (await fetch(`http://127.0.0.1:${PORT}/json`)).json()
const page = list.find((t) => t.type === 'page')
const ws = new WebSocket(page.webSocketDebuggerUrl)
await new Promise((r) => { ws.onopen = r })
let msgId = 0
const pending = new Map()
ws.onmessage = (ev) => { const m = JSON.parse(ev.data); if (m.id && pending.has(m.id)) { pending.get(m.id)(m); pending.delete(m.id) } }
function send(method, params = {}) {
  return new Promise((resolve) => { const id = ++msgId; pending.set(id, resolve); ws.send(JSON.stringify({ id, method, params })) })
}
async function evalJs(expression) {
  const r = await send('Runtime.evaluate', { expression, returnByValue: true, awaitPromise: true })
  if (r.result?.exceptionDetails) throw new Error('JS 异常: ' + JSON.stringify(r.result.exceptionDetails).slice(0, 300))
  return r.result?.result?.value
}
async function goto(url) { await send('Page.navigate', { url }); await sleep(2000) }
async function shot(name) {
  const s = await send('Page.captureScreenshot', { format: 'png', captureBeyondViewport: false })
  writeFileSync(join(OUT, name), Buffer.from(s.result.data, 'base64'))
  console.log('  截图:', name)
}
async function api(method, path, token, body) {
  const res = await fetch('http://127.0.0.1:8081/api' + path, {
    method, headers: { 'Content-Type': 'application/json', ...(token ? { Authorization: 'Bearer ' + token } : {}) },
    body: body === undefined ? undefined : JSON.stringify(body)
  })
  return res.json()
}
let userId = null
let userToken = null
const username = 'avui' + String(Date.now()).slice(-9)
try {
  await send('Runtime.enable')
  await send('Page.enable')
  const reg = await api('POST', '/auth/register', null, { username, password: '123456', confirmPassword: '123456' })
  const login = await api('POST', '/auth/login', null, { username, password: '123456' })
  userToken = login.data.token
  ok('创建并登录临时账号', reg.code === 0 && !!userToken, username)
  const admin = (await api('POST', '/auth/login', null, { username: 'admin', password: '123456' })).data.token
  await goto(BASE + '/login')
  await evalJs(`localStorage.setItem('ss_token', ${JSON.stringify(userToken)}); localStorage.setItem('ss_session', JSON.stringify({username:${JSON.stringify(username)},nickname:'头像测试',permission:1})); true`)
  await goto(BASE + '/profile')
  ok('主页默认头像显示昵称首字', await evalJs(`document.querySelector('.avatar-big')?.textContent.trim() === 'a'`))
  ok('更换头像按钮存在', await evalJs(`!!document.querySelector('.avatar-edit')`))
  const root = await send('DOM.getDocument')
  const input = await send('DOM.querySelector', { nodeId: root.result.root.nodeId, selector: '.avatar-file' })
  await send('DOM.setFileInputFiles', { nodeId: input.result.nodeId, files: [pngPath] })
  await sleep(2200)
  ok('上传后主页大头像为图片', await evalJs(`document.querySelector('.avatar-big')?.tagName === 'IMG' && document.querySelector('.avatar-big').naturalWidth === 256`))
  ok('导航头像同步为图片', await evalJs(`document.querySelector('.nav-user img.avatar')?.tagName === 'IMG'`))
  ok('出现恢复默认按钮', await evalJs(`!!document.querySelector('.avatar-reset')`))
  const summary = await api('GET', '/profile/summary', userToken)
  ok('后端已保存头像', summary.data.avatar?.startsWith('data:image/jpeg;base64,'))
  await shot('我的主页-更换头像.png')
  await goto(BASE + '/profile')
  ok('刷新页面头像仍保留', await evalJs(`document.querySelector('.avatar-big')?.tagName === 'IMG' && document.querySelector('.avatar-big').naturalWidth === 256`))
  ok('1500px 无横向溢出', await evalJs(`document.documentElement.scrollWidth <= window.innerWidth`))
  await goto(BASE + '/login')
  await evalJs(`localStorage.setItem('ss_admin_token', ${JSON.stringify(admin)}); localStorage.setItem('ss_admin_session', JSON.stringify({username:'admin',nickname:'荒天帝',role:'admin'})); true`)
  await goto(BASE + '/admin/users')
  const users = await api('GET', '/admin/users/list', admin)
  const row = users.data.find((u) => u.username === username)
  userId = row?.id
  await evalJs(`document.querySelector('.adm-ipt.search').value=${JSON.stringify(username)}; document.querySelector('.adm-ipt.search').dispatchEvent(new Event('input')); true`)
  await evalJs(`[...document.querySelectorAll('button')].find(b=>b.textContent.replace(/\\s/g,'')==='查询')?.click()`)
  await sleep(1200)
  ok('后台列表显示头像缩略图', await evalJs(`document.querySelector('.user-avatar')?.tagName === 'IMG' && document.querySelector('.user-avatar').naturalWidth === 256`))
  ok('清除头像按钮可用', await evalJs(`[...document.querySelectorAll('button')].some(b=>b.textContent==='清除头像' && !b.disabled)`))
  await shot('后台管理-修士头像.png')
  await evalJs(`[...document.querySelectorAll('button')].find(b=>b.textContent==='清除头像')?.click()`)
  await sleep(400)
  ok('清除头像出现二次确认', await evalJs(`document.body.textContent.includes('该账号将恢复为昵称首字头像')`))
  await evalJs(`[...document.querySelectorAll('button')].find(b=>b.textContent==='确认清除')?.click()`)
  await sleep(1800)
  const cleared = await api('GET', '/profile/summary', userToken)
  ok('管理员清除后用户头像为默认', cleared.data.avatar === null)
  await goto(BASE + '/profile')
  ok('用户端同步恢复默认头像', await evalJs(`document.querySelector('.avatar-big')?.tagName === 'SPAN'`))
  console.log(`\n===== 结果：${pass} PASS / ${fail} FAIL =====`)
} catch (e) {
  console.error('测试异常:', e)
  fail++
} finally {
  if (userId) await api('DELETE', '/admin/users/' + userId, (await api('POST', '/auth/login', null, { username: 'admin', password: '123456' })).data.token)
  ws.close()
  chrome.kill()
}
process.exit(fail ? 1 : 0)
