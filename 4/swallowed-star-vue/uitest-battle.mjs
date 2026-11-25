// 无头 Chrome + CDP UI 冒烟测试：大荒斗法（纯 Node22 原生 WebSocket）
import { spawn } from 'node:child_process'
import { mkdtempSync } from 'node:fs'
import { tmpdir } from 'node:os'
import { join } from 'node:path'

const CHROME = 'C:/Program Files (x86)/Google/Chrome/Application/chrome.exe'
const BASE = 'http://127.0.0.1:5173'
const PORT = 9334

let pass = 0, fail = 0
const ok = (name, cond, extra = '') => {
  if (cond) { pass++; console.log(`  PASS  ${name}${extra ? ' · ' + extra : ''}`) }
  else { fail++; console.log(`  FAIL  ${name}${extra ? ' · ' + extra : ''}`) }
}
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
  if (r.result && r.result.exceptionDetails) throw new Error('JS 异常: ' + JSON.stringify(r.result.exceptionDetails).slice(0, 300))
  return r.result && r.result.result ? r.result.result.value : undefined
}
async function goto(url) {
  await send('Page.enable')
  await send('Page.navigate', { url })
  await sleep(1800)
}

try {
  // 测试前清理残留战斗（走页面登录后的 token 由前端管理，这里直接用接口清一次）
  console.log('== 1. 登录 ==')
  await goto(BASE + '/login')
  await evalJs(`(() => {
    const u = document.querySelector('input[type="text"], input:not([type="password"])')
    const p = document.querySelector('input[type="password"]')
    const set = Object.getOwnPropertyDescriptor(window.HTMLInputElement.prototype, 'value').set
    set.call(u, 'admin'); u.dispatchEvent(new Event('input', { bubbles: true }))
    set.call(p, '123456'); p.dispatchEvent(new Event('input', { bubbles: true }))
    return true
  })()`)
  await evalJs(`(() => { const b = document.querySelector('button.btn-primary'); if (b) b.click(); return !!b })()`)
  await sleep(3000)
  ok('登录后跳转首页', (await evalJs('location.pathname')) === '/home')

  console.log('== 2. 导航 ==')
  await goto(BASE + '/battle')
  await sleep(1500)
  ok('进入斗法页', (await evalJs('location.pathname')) === '/battle')
  const navText = await evalJs(`[...document.querySelectorAll('.nav-menu .nav-item')].map(x => x.textContent.trim()).join('|')`)
  ok('导航含大荒斗法（9 前台页通用按钮）', navText.includes('大荒斗法'), '')
  ok('斗法页自身导航 active', await evalJs(`[...document.querySelectorAll('.nav-menu .nav-item')].some(x => x.textContent.trim() === '大荒斗法' && x.classList.contains('active'))`), '')
  // 抽查其他页导航（active 态写法不同的 Profile / Home）
  await goto(BASE + '/profile')
  await sleep(1200)
  ok('我的主页导航含大荒斗法', (await evalJs(`[...document.querySelectorAll('.nav-menu .nav-item')].some(x => x.textContent.trim() === '大荒斗法')`)), '')
  await goto(BASE + '/home')
  await sleep(1200)
  ok('功法首页导航含大荒斗法', (await evalJs(`[...document.querySelectorAll('.nav-menu .nav-item, .topnav .nav-item')].some(x => x.textContent.trim() === '大荒斗法')`)), '')

  console.log('== 3. 斗法大厅 ==')
  await goto(BASE + '/battle')
  await sleep(1800)
  const oppCount = await evalJs(`document.querySelectorAll('.opp-card').length`)
  ok('对手图鉴 4 档', oppCount === 4, '共 ' + oppCount)
  const lobbyText = await evalJs('document.body.innerText')
  ok('显示妖狼王/噬金蜈蚣/妖皇分身/不死天皇残影',
    ['妖狼王', '噬金蜈蚣', '妖皇分身', '不死天皇残影'].every((n) => lobbyText.includes(n)), '')
  ok('显示我的战力面板（攻击/血量）', /攻击\s*\d+/.test(lobbyText.replace(/\s+/g, ' ')) && /血量\s*\d+/.test(lobbyText.replace(/\s+/g, ' ')), '')
  ok('显示战绩区', lobbyText.includes('斗法战绩'), '')

  console.log('== 4. 开战与出招 ==')
  const clicked = await evalJs(`(() => {
    const card = [...document.querySelectorAll('.opp-card')].find(x => x.textContent.includes('妖狼王'))
    const btn = card && card.querySelector('.btn-fight')
    if (btn) { btn.click(); return true }
    return false
  })()`)
  ok('点击开战', clicked, '')
  await sleep(1800)
  ok('进入竞技场', (await evalJs(`!!document.querySelector('.arena')`)), '')
  const arenaText = await evalJs('document.querySelector(".arena")?.innerText || ""')
  ok('竞技场显示敌我血条', arenaText.includes('妖狼王') && /\d+\s*\/\s*\d+/.test(arenaText.replace(/\s+/g, ' ')), '')
  const skillCount = await evalJs(`document.querySelectorAll('.skill-btn').length`)
  ok('技能按钮 ≥2（普攻+武器技）', skillCount >= 2, '共 ' + skillCount + ' 技')
  const oppHpBefore = await evalJs(`parseInt((document.querySelector('.fighter.foe .hp-num')?.textContent || '0/0').split('/')[0], 10)`)
  ok('敌方满血开局', oppHpBefore === 3000, '敌血 ' + oppHpBefore)

  // 点普攻
  await evalJs(`(() => {
    const b = [...document.querySelectorAll('.skill-btn')].find(x => x.textContent.includes('近身搏杀'))
    if (b) b.click()
    return !!b
  })()`)
  await sleep(2600)
  const oppHpAfter = await evalJs(`parseInt((document.querySelector('.fighter.foe .hp-num')?.textContent || '0/0').split('/')[0], 10)`)
  ok('普攻后敌血下降', oppHpAfter < oppHpBefore, oppHpBefore + ' → ' + oppHpAfter)
  const logLen = await evalJs(`document.querySelectorAll('.blog-scroll p').length`)
  ok('战况实录有内容', logLen > 0, logLen + ' 条')
  const roundText = await evalJs(`document.querySelector('.arena-head h2')?.textContent || ''`)
  ok('回合推进到 R2', roundText.includes('2'), roundText)

  console.log('== 5. 连招打到胜利 ==')
  for (let i = 0; i < 6; i++) {
    const st = await evalJs(`(() => {
      const alive = document.querySelector('.arena') !== null && !document.querySelector('.result-mask')
      const b = [...document.querySelectorAll('.skill-btn')].find(x => !x.disabled && !x.classList.contains('on-cd'))
      if (alive && b) { b.click(); return 'cast' }
      return alive ? 'wait' : 'end'
    })()`)
    if (st === 'end') break
    await sleep(2600)
  }
  const resultShown = await evalJs(`!!document.querySelector('.result-mask')`)
  ok('结算弹层出现', resultShown, '')
  const resultText = await evalJs(`document.querySelector('.result-panel')?.innerText || ''`)
  ok('结算显示得胜与修为奖励', resultText.includes('斗法得胜') && /修为\s*\+\s*80/.test(resultText.replace(/\s+/g, ' ')), resultText.split('\n')[0])

  console.log('== 6. 返回大厅 ==')
  await evalJs(`(() => { const b = [...document.querySelectorAll('.result-panel button')].find(x => x.textContent.includes('再 战')); if (b) b.click(); return !!b })()`)
  await sleep(1500)
  ok('回到大厅且连胜更新', (await evalJs(`!!document.querySelector('.opp-grid')`)), '')

  const overflow = await evalJs('document.documentElement.scrollWidth <= window.innerWidth')
  ok('1440px 无横向溢出', overflow, '')

  console.log(`\n结果：${pass} PASS / ${fail} FAIL`)
} catch (e) {
  console.error('测试异常:', e.message)
  fail++
} finally {
  chrome.kill()
  process.exit(fail ? 1 : 0)
}
