// 无头 Chrome + CDP：验证斗法/修炼/好友/我的主页四页补图
import { spawn } from 'node:child_process'
import { mkdtempSync } from 'node:fs'
import { tmpdir } from 'node:os'
import { join } from 'node:path'

const CHROME = 'C:/Program Files (x86)/Google/Chrome/Application/chrome.exe'
const BASE = 'http://127.0.0.1:5173'
const PORT = 9361

let pass = 0, fail = 0
const ok = (name, cond, extra = '') => {
  if (cond) { pass++; console.log(`  PASS  ${name}${extra ? ' · ' + extra : ''}`) }
  else { fail++; console.log(`  FAIL  ${name}${extra ? ' · ' + extra : ''}`) }
}
const sleep = (ms) => new Promise((r) => setTimeout(r, ms))

const userDir = mkdtempSync(join(tmpdir(), 'cdp-portraits-'))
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
async function scrollLoad(sel) {
  await evalJs(`(async () => { const el = document.querySelector(${JSON.stringify(sel)})||document.scrollingElement; for (let y=0;y<=el.scrollHeight;y+=600){el.scrollTop=y;await new Promise(r=>setTimeout(r,120))} el.scrollTop=0 })()`)
  await sleep(800)
}
const fs = await import('node:fs')
const OUT = 'D:/workSpace/java/4/swallowed-star-vue/outputs'
fs.mkdirSync(OUT, { recursive: true })
const shot = async (name) => {
  const s = await send('Page.captureScreenshot', { format: 'png', captureBeyondViewport: false })
  fs.writeFileSync(join(OUT, name), Buffer.from(s.result.data, 'base64'))
  console.log('  截图:', name)
}

try {
  await send('Runtime.enable')
  const loginRes = await fetch('http://127.0.0.1:8081/api/auth/login', {
    method: 'POST', headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ username: 'admin', password: '123456' })
  })
  const loginData = await loginRes.json()
  const token = loginData.data && loginData.data.token
  await goto(BASE + '/login')
  await evalJs(`(() => {
    localStorage.setItem('ss_token', ${JSON.stringify(token)})
    localStorage.setItem('ss_session', JSON.stringify({ username: 'admin', nickname: '荒天帝', permission: 0 }))
    return true
  })()`)

  console.log('== 大荒斗法 ==')
  await goto(BASE + '/battle')
  await sleep(1200)
  // 若有上一轮残留的战斗会话，先撤离回到大厅
  const inArena = await evalJs(`!!document.querySelector('.btn-flee:not([disabled])')`)
  if (inArena) {
    await evalJs(`document.querySelector('.btn-flee')?.click()`)
    await sleep(1200)
  }
  const oppCards = await evalJs(`document.querySelectorAll('.opp-card').length`)
  ok('斗法 4 对手卡渲染', oppCards === 4, `实际 ${oppCards}`)
  const portraitImgs = await evalJs(`document.querySelectorAll('.opp-portrait img').length`)
  ok('对手立绘 img 渲染', portraitImgs === 4, `实际 ${portraitImgs}`)
  await scrollLoad('.battle-shell')
  const portraitLoaded = await evalJs(`[...document.querySelectorAll('.opp-portrait img')].filter(i=>i.complete&&i.naturalWidth>0).length`)
  ok('4 张对手立绘加载', portraitLoaded === 4, `实际 ${portraitLoaded}`)
  const portraitPath = await evalJs(`document.querySelector('.opp-portrait img')?.getAttribute('src')`)
  ok('立绘路径 /battle/{id}.jpg', portraitPath === '/battle/wolf.jpg', `实际 ${portraitPath}`)
  const ovf1 = await evalJs(`document.documentElement.scrollWidth - window.innerWidth`)
  ok('斗法 1500px 无横向溢出', ovf1 <= 0, `溢出 ${ovf1}px`)
  await shot('斗法-对手立绘大厅.png')

  // 进入竞技场验证敌方头像立绘
  await evalJs(`document.querySelector('.btn-fight')?.click()`)
  await sleep(1500)
  const foeImg = await evalJs(`document.querySelector('.foe-avatar img')?.getAttribute('src')`)
  ok('竞技场敌方立绘加载', !!foeImg && foeImg.includes('/battle/'), `实际 ${foeImg}`)
  await shot('斗法-竞技场敌方立绘.png')

  console.log('== 修炼境界 ==')
  await goto(BASE + '/cultivation')
  await sleep(1200)
  const gfCards = await evalJs(`document.querySelectorAll('.gf-card').length`)
  ok('修炼典籍卡渲染', gfCards > 0, `实际 ${gfCards}`)
  const gfImgs = await evalJs(`document.querySelectorAll('.gf-cover img').length`)
  ok('典籍封面 img 渲染', gfImgs === gfCards, `实际 ${gfImgs}/${gfCards}`)
  await scrollLoad('.cult-shell')
  const gfLoaded = await evalJs(`[...document.querySelectorAll('.gf-cover img')].filter(i=>i.complete&&i.naturalWidth>0).length`)
  ok('典籍封面全部加载', gfLoaded === gfCards, `实际 ${gfLoaded}/${gfCards}`)
  const gfPath = await evalJs(`document.querySelector('.gf-cover img')?.getAttribute('src')`)
  ok('封面路径 /gongfa/{id}.jpg', !!gfPath && gfPath.startsWith('/gongfa/'), `实际 ${gfPath}`)
  await shot('修炼境界-典籍封面.png')

  console.log('== 好友 ==')
  await goto(BASE + '/friends')
  await sleep(1500)
  const frAvatars = await evalJs(`document.querySelectorAll('.s-avatar-img img').length`)
  ok('好友列表头像 img 渲染', frAvatars > 0, `实际 ${frAvatars}`)
  const selfImg = await evalJs(`document.querySelector('.nav-user .avatar-img img')?.getAttribute('src')`)
  ok('自己头像 /avatars 映射', !!selfImg && selfImg.startsWith('/avatars/'), `实际 ${selfImg}`)
  const frLoaded = await evalJs(`[...document.querySelectorAll('.s-avatar-img img')].filter(i=>i.complete&&i.naturalWidth>0).length`)
  ok('好友头像全部加载', frLoaded === frAvatars, `实际 ${frLoaded}/${frAvatars}`)
  await shot('好友-道友头像.png')

  console.log('== 我的主页 ==')
  await goto(BASE + '/profile')
  await sleep(1500)
  // 切到背包页签
  await evalJs(`[...document.querySelectorAll('.tab-btn')].find(b=>b.textContent.includes('背包'))?.click()`)
  await sleep(900)
  const bagCovers = await evalJs(`document.querySelectorAll('.bag-item .line-cover img').length`)
  ok('背包商品图 img 渲染', bagCovers > 0, `实际 ${bagCovers}`)
  const bagPath = await evalJs(`document.querySelector('.bag-item .line-cover img')?.getAttribute('src')`)
  ok('背包路径 /shop/{id}.jpg', !!bagPath && bagPath.startsWith('/shop/'), `实际 ${bagPath}`)
  const bagLoaded = await evalJs(`[...document.querySelectorAll('.bag-item .line-cover img')].filter(i=>i.complete&&i.naturalWidth>0).length`)
  ok('背包商品图全部加载', bagLoaded === bagCovers, `实际 ${bagLoaded}/${bagCovers}`)
  // 任务页签
  await evalJs(`[...document.querySelectorAll('.tab-btn')].find(b=>b.textContent.includes('任务'))?.click()`)
  await sleep(700)
  const questCovers = await evalJs(`[...document.querySelectorAll('.line-cover img')].filter(i=>i.complete&&i.naturalWidth>0).length`)
  ok('任务封面图加载', questCovers > 0, `实际 ${questCovers}`)
  // 秘境页签
  await evalJs(`[...document.querySelectorAll('.tab-btn')].find(b=>b.textContent.includes('秘境'))?.click()`)
  await sleep(700)
  const realmCovers = await evalJs(`[...document.querySelectorAll('.line-cover img')].filter(i=>i.complete&&i.naturalWidth>0).length`)
  ok('秘境封面图加载', realmCovers > 0, `实际 ${realmCovers}`)
  const ovf2 = await evalJs(`document.documentElement.scrollWidth - window.innerWidth`)
  ok('我的主页 1500px 无横向溢出', ovf2 <= 0, `溢出 ${ovf2}px`)
  await shot('我的主页-背包任务秘境图.png')

  const jsErrors = await evalJs(`window.__errs ? window.__errs.length : 0`)
  console.log(`\n===== 结果：${pass} PASS / ${fail} FAIL =====`)
} catch (e) {
  console.error('测试异常:', e.message)
  fail++
} finally {
  ws.close()
  chrome.kill()
}
process.exit(fail ? 1 : 0)
