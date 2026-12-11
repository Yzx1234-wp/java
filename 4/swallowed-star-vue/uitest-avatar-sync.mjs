// 全站头像 UI 回归：导航 / 好友 / 聊天 / 排行榜 / 斗法
import { spawn } from 'node:child_process'
import { mkdtempSync, mkdirSync, writeFileSync } from 'node:fs'
import { tmpdir } from 'node:os'
import { join } from 'node:path'
const CHROME='C:/Program Files (x86)/Google/Chrome/Application/chrome.exe', BASE='http://127.0.0.1:5173', PORT=9369
const AV='data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAAEAAAABACAIAAAAlC+aJAAAAeklEQVR4nO3PUQkAIBTAwJfOxGYyhyH8OITBAtzm7PV1wwUNaEEDWtCAFjSgBQ1oQQNa0IAWNKAFDWhBA1rQgBY0oAUNaEEDWtCAFjSgBQ1oQQNa0IAWNKAFDWhBA1rQgBY0oAUNaEEDWtCAFjSgBQ1oQQNa0IAWPHYBm4wBw3h2BVsAAAAASUVORK5CYII='
const OUT='D:/workSpace/java/4/swallowed-star-vue/outputs';mkdirSync(OUT,{recursive:true})
let pass=0,fail=0
const ok=(n,c,x='')=>{if(c){pass++;console.log('  PASS',n,x)}else{fail++;console.log('  FAIL',n,x)}}
const sleep=ms=>new Promise(r=>setTimeout(r,ms))
async function api(method,path,token,body){const r=await fetch('http://127.0.0.1:8081/api'+path,{method,headers:{'Content-Type':'application/json',...(token?{Authorization:'Bearer '+token}:{})},body:body===undefined?undefined:JSON.stringify(body)});return r.json()}
const stamp=String(Date.now()).slice(-7),a='asua'+stamp,b='asub'+stamp
let ta,tb,admin,ids=[],ws,chrome
const dir=mkdtempSync(join(tmpdir(),'cdp-avatar-sync-'))
try{
  for(const u of [a,b]){const r=await api('POST','/auth/register',null,{username:u,password:'123456',confirmPassword:'123456'});if(r.code)throw new Error(r.message)}
  ta=(await api('POST','/auth/login',null,{username:a,password:'123456'})).data.token
  tb=(await api('POST','/auth/login',null,{username:b,password:'123456'})).data.token
  admin=(await api('POST','/auth/login',null,{username:'admin',password:'123456'})).data.token
  await api('PUT','/profile/avatar',ta,{avatar:AV})
  await api('PUT','/profile/avatar',tb,{avatar:AV})
  await api('POST','/friends/request',ta,{username:b})
  const inc=(await api('GET','/friends/requests',tb)).data.incoming[0]
  await api('POST','/friends/request/'+inc.id+'/accept',tb)
  chrome=spawn(CHROME,['--headless=new','--remote-debugging-port='+PORT,'--user-data-dir='+dir,'--no-first-run','--no-default-browser-check','--window-size=1500,950','about:blank'],{stdio:'ignore'})
  await sleep(1500)
  const list=await(await fetch('http://127.0.0.1:'+PORT+'/json')).json();const page=list.find(t=>t.type==='page')
  ws=new WebSocket(page.webSocketDebuggerUrl);await new Promise(r=>{ws.onopen=r})
  let mid=0;const pending=new Map();ws.onmessage=e=>{const m=JSON.parse(e.data);if(m.id&&pending.has(m.id)){pending.get(m.id)(m);pending.delete(m.id)}}
  const send=(method,params={})=>new Promise(resolve=>{const id=++mid;pending.set(id,resolve);ws.send(JSON.stringify({id,method,params}))})
  const ev=async expression=>{const r=await send('Runtime.evaluate',{expression,returnByValue:true,awaitPromise:true});if(r.result?.exceptionDetails)throw new Error(JSON.stringify(r.result.exceptionDetails));return r.result?.result?.value}
  const goto=async path=>{await send('Page.navigate',{url:BASE+path});await sleep(1900)}
  const shot=async name=>{const s=await send('Page.captureScreenshot',{format:'png'});writeFileSync(join(OUT,name),Buffer.from(s.result.data,'base64'));console.log('  截图:',name)}
  await send('Runtime.enable');await send('Page.enable')
  await goto('/login');await ev(`localStorage.setItem('ss_token',${JSON.stringify(tb)});localStorage.setItem('ss_session',JSON.stringify({username:${JSON.stringify(b)},nickname:'同步修士乙',permission:1}));true`)
  const pages=['/home','/characters','/leaderboard','/realms','/quests','/shop','/auction','/cultivation','/friends','/battle','/daily','/profile','/friends/chat?user='+a]
  for(const p of pages){await goto(p);ok('导航头像 '+p,await ev(`document.querySelector('.nav-user .user-avatar img')?.tagName==='IMG'`))}
  await goto('/friends')
  ok('好友列表头像',await ev(`document.querySelector('.friend-item .user-avatar img')?.tagName==='IMG'`))
  ok('好友头像加载成功',await ev(`document.querySelector('.friend-item .user-avatar img')?.naturalWidth===64`))
  await ev(`document.querySelector('.search-line input').value=${JSON.stringify(a)};document.querySelector('.search-line input').dispatchEvent(new Event('input'));[...document.querySelectorAll('button')].find(b=>b.textContent==='寻访')?.click()`)
  await sleep(1000);ok('好友搜索头像',await ev(`document.querySelector('.search-item .user-avatar img')?.tagName==='IMG'`));await shot('全站头像-好友.png')
  await goto('/friends/chat?user='+a);ok('聊天对象头像',await ev(`document.querySelector('.peer-tag .user-avatar img')?.tagName==='IMG'`));await shot('全站头像-聊天.png')
  await goto('/leaderboard')
  ok('排行榜头像图片',await ev(`[...document.querySelectorAll('.who-av img,.me-av img')].length>0`))
  ok('排行榜头像加载',await ev(`[...document.querySelectorAll('.who-av img,.me-av img')].some(i=>i.naturalWidth===64)`));await shot('全站头像-排行榜.png')
  await goto('/login');await ev(`localStorage.setItem('ss_token',${JSON.stringify(ta)});localStorage.setItem('ss_session',JSON.stringify({username:${JSON.stringify(a)},nickname:'同步修士甲',permission:1}));true`)
  await goto('/battle');ok('斗法大厅头像',await ev(`document.querySelector('.me-avatar img')?.tagName==='IMG'`))
  await ev(`document.querySelector('.btn-fight')?.click()`);await sleep(1400)
  ok('斗法战斗头像',await ev(`document.querySelector('.fighter:not(.foe) .f-avatar img')?.tagName==='IMG'`));await shot('全站头像-斗法.png')
  await goto('/login');await ev(`localStorage.setItem('ss_admin_token',${JSON.stringify(admin)});localStorage.setItem('ss_admin_session',JSON.stringify({username:'admin',nickname:'管理员',role:'admin'}));true`)
  await goto('/admin/users');ok('后台用户头像组件',await ev(`!!document.querySelector('.user-avatar')`))
  console.log(`\n===== 结果：${pass} PASS / ${fail} FAIL =====`)
}catch(e){console.error('测试异常:',e);fail++}
finally{
  if(admin){const users=(await api('GET','/admin/users/list',admin)).data||[];for(const u of users){if([a,b].includes(u.username)){await api('DELETE','/admin/users/'+u.id,admin);ids.push(u.username)}}}
  if(ws)ws.close();if(chrome)chrome.kill();console.log('已清理测试账号:',ids.join(',')||'无')
}
process.exit(fail?1:0)
