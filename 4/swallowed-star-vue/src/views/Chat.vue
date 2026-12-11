<template>
  <!-- ===== 顶部导航栏（复用全局 topnav 样式，好友高亮） ===== -->
  <nav class="topnav">
    <a class="logo" href="#" @click.prevent="goHome">
      <span class="mark">
        <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="#ffe08a" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round">
          <circle cx="12" cy="7" r="3.2"/><path d="M12 2v1.4M7.4 4.4l1 1M16.6 4.4l-1 1M5 20h14M6.5 20c0-4 2.4-7 5.5-7s5.5 3 5.5 7"/><path d="M12 17v3"/>
        </svg>
      </span>
      <b>完美世界</b>
    </a>

    <div class="nav-menu">
      <button class="nav-item" @click="goHome">功法首页</button>
      <button class="nav-item" @click="goCharacters">人物介绍</button>
      <button class="nav-item" @click="goLeaderboard">全服排行榜</button>
      <button class="nav-item" @click="goRealms">秘境首页</button>
      <button class="nav-item" @click="goQuests">任务接取</button>
      <button class="nav-item" @click="goShop">商店兑换</button>
      <button class="nav-item" @click="goAuction">拍卖行</button>
      <button class="nav-item" @click="goCultivation">修炼境界</button>
      <button class="nav-item active">好友</button>
      <button class="nav-item" @click="goBattle">大荒斗法</button>
      <button class="nav-item" @click="goDaily">每日签到</button>
      <button class="nav-item" @click="goProfile">我的主页</button>
    </div>

    <span class="spacer"></span>
    <span class="clock">{{ clock }}</span>

    <div class="nav-user">
      <UserAvatar class="avatar" :avatar="selfAvatar" :name="nickname" />
      <span class="name">{{ nickname }}</span>
      <span class="points-chip" title="查看我的主页" @click="router.push('/profile')">✦ {{ myPoints }}</span>
      <button class="btn-exit" @click="goLogout">
        <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
          <path d="M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4"/><path d="M16 17l5-5-5-5"/><path d="M21 12H9"/>
        </svg>
        退出
      </button>
    </div>
  </nav>

  <!-- ===== 论道页主体（可滚动） ===== -->
  <main class="chat-shell">
    <section class="chat-hero">
      <div class="hero-deco">论 道 台</div>
      <h2>与 <b>{{ peerNickname }}</b> 论道</h2>
      <p class="sub">私信论道 · 每 2.5 秒自动同步消息</p>
    </section>

    <div class="panel chat-panel">
      <div class="chat-topbar">
        <button class="btn-mini" @click="goBack">← 返回好友</button>
        <span class="peer-tag">
          <UserAvatar class="s-avatar sm" :avatar="peerAvatar" :name="peerNickname" />
          <span class="peer-name">{{ peerNickname }} <small v-if="peer">@{{ peer }}</small></span>
        </span>
      </div>

      <div ref="chatBox" class="chat-box">
        <div v-for="m in messages" :key="m.id" class="chat-msg" :class="{ mine: m.mine }">
          <span class="msg-bubble">{{ m.content }}</span>
          <small class="msg-time">{{ m.createdAt }}</small>
        </div>
        <p v-if="ready && !messages.length" class="empty-tip">还没有消息，打个招呼吧</p>
      </div>

      <div class="chat-input">
        <input ref="chatInput" v-model="chatDraft" type="text" placeholder="输入消息…（回车发送）" maxlength="500" @keyup.enter="sendMsg">
        <button class="btn-mini gold" @click="sendMsg">发送</button>
      </div>
    </div>
  </main>
</template>

<script setup>
import UserAvatar from '../components/UserAvatar.vue'
import { nextTick, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { getSession, fetchMe, logout } from '../composables/useAuth.js'
import { useToast } from '../composables/useToast.js'
import { pointsApi } from '../api/quest.js'
import { chatHistoryApi, friendListApi, sendChatApi } from '../api/friend.js'

const route = useRoute()
const router = useRouter()
const { show } = useToast()

/* ===== 用户会话 ===== */
const session = getSession()
const nickname = ref((session && (session.nickname || session.username)) || '无名修士')
const avatarChar = ref((nickname.value || '荒')[0])
const selfAvatar = ref((session && session.avatar) || '')
const myPoints = ref(0)
const clock = ref('')
let timer = null

/* ===== 对话对象与消息 ===== */
const peer = ref('')
const peerNickname = ref('…')
const peerAvatar = ref('')
const ready = ref(false)
const messages = ref([])
const chatDraft = ref('')
const chatBox = ref(null)
const chatInput = ref(null)
const chatMaxId = ref(0)
let chatTimer = null

/* ===== 数据加载 ===== */
async function loadPoints() {
  try {
    const res = await pointsApi()
    myPoints.value = (res.data && res.data.points) || 0
  } catch { myPoints.value = 0 }
}

/** 从好友列表解析对话对象（仅好友可论道） */
async function resolvePeer() {
  const target = String(route.query.user || '').trim()
  if (!target) {
    show('未指定论道对象', 'err')
    router.replace('/friends')
    return
  }
  try {
    const res = await friendListApi()
    const list = res.data || []
    const hit = list.find((f) => f.username === target)
    if (!hit) {
      show('只能与好友论道', 'err')
      router.replace('/friends')
      return
    }
    peer.value = hit.username
    peerNickname.value = hit.nickname || hit.username
    peerAvatar.value = hit.avatar || ''
    ready.value = true
    await pollChat(true)
    chatTimer = setInterval(() => pollChat(false), 2500)
    await nextTick()
    if (chatInput.value) chatInput.value.focus()
  } catch (e) {
    show(e.message || '加载好友失败', 'err')
    router.replace('/friends')
  }
}

/* ===== 聊天 ===== */
async function pollChat(reset) {
  if (!peer.value) return
  try {
    const res = await chatHistoryApi(peer.value, reset ? 0 : chatMaxId.value)
    const list = res.data || []
    if (reset) {
      messages.value = list
    } else if (list.length) {
      const known = new Set(messages.value.map((m) => m.id))
      for (const m of list) if (!known.has(m.id)) messages.value.push(m)
    }
    if (messages.value.length) {
      chatMaxId.value = Math.max(chatMaxId.value, ...messages.value.map((m) => m.id))
      await nextTick()
      if (chatBox.value) chatBox.value.scrollTop = chatBox.value.scrollHeight
    }
  } catch { /* 轮询失败静默 */ }
}

async function sendMsg() {
  const content = chatDraft.value.trim()
  if (!content || !peer.value) return
  try {
    await sendChatApi(peer.value, content)
    chatDraft.value = ''
    await pollChat(false)
  } catch (e) { show(e.message, 'err') }
}

/* ===== 导航跳转 ===== */
const goHome = () => router.push('/home')
const goCharacters = () => router.push('/characters')
const goLeaderboard = () => router.push('/leaderboard')
const goRealms = () => router.push('/realms')
const goQuests = () => router.push('/quests')
const goShop = () => router.push('/shop')
const goAuction = () => router.push('/auction')
const goCultivation = () => router.push('/cultivation')
const goBattle = () => router.push('/battle')
const goDaily = () => router.push('/daily')
const goProfile = () => router.push('/profile')
const goBack = () => router.push('/friends')
const goLogout = () => { logout(); router.push('/login') }

/* ===== 时钟 + 登录态校验 ===== */
function tick() {
  const d = new Date()
  const p = (n) => String(n).padStart(2, '0')
  clock.value = `${d.getFullYear()}.${p(d.getMonth() + 1)}.${p(d.getDate())} ${p(d.getHours())}:${p(d.getMinutes())}:${p(d.getSeconds())}`
}

onMounted(async () => {
  tick()
  timer = setInterval(tick, 1000)

  const me = await fetchMe()
  if (!me) {
    logout()
    router.push('/login')
    return
  }
  nickname.value = me.nickname || me.username || nickname.value
  avatarChar.value = (nickname.value || '荒')[0]
  selfAvatar.value = me.avatar || ''

  loadPoints()
  await resolvePeer()
})
onBeforeUnmount(() => {
  clearInterval(timer)
  clearInterval(chatTimer)
})
</script>

<style scoped>
/* ===== 主体壳层（与其他页面同款滚动布局） ===== */
.chat-shell{
  position:fixed;inset:0;z-index:2;
  overflow-y:auto;overflow-x:hidden;
  padding:100px 18px 46px;
  scrollbar-width:thin;scrollbar-color:rgba(255,214,130,.25) transparent;
}
.chat-shell::-webkit-scrollbar{width:6px}
.chat-shell::-webkit-scrollbar-thumb{background:rgba(255,214,130,.25);border-radius:3px}
.topnav .spacer{flex:1}

/* ===== 首屏题头 ===== */
.chat-hero{
  max-width:900px;margin:0 auto 22px;text-align:center;
  padding:34px 22px 20px;position:relative;
}
.hero-deco{
  position:absolute;top:6px;left:50%;transform:translateX(-50%);
  font-size:64px;font-weight:800;letter-spacing:18px;white-space:nowrap;
  color:rgba(255,224,138,.06);pointer-events:none;user-select:none;
}
.chat-hero h2{
  font-size:30px;letter-spacing:8px;font-weight:800;
  background:linear-gradient(90deg,#fff,var(--gold));
  -webkit-background-clip:text;background-clip:text;color:transparent;
}
.chat-hero h2 b{letter-spacing:4px}
.chat-hero .sub{color:var(--muted);margin-top:10px;font-size:13px;letter-spacing:2px}

/* ===== 聊天面板 ===== */
.panel{
  padding:18px 16px;border-radius:var(--radius);
  background:var(--panel);border:1px solid var(--panel-line);
  box-shadow:var(--shadow);
  display:flex;flex-direction:column;gap:10px;min-width:0;
}
.chat-panel{
  max-width:900px;margin:0 auto;min-height:460px;
}
.chat-topbar{
  display:flex;align-items:center;gap:12px;justify-content:space-between;
}
.btn-mini{
  padding:7px 12px;border-radius:10px;cursor:pointer;font-size:12px;
  letter-spacing:1px;font-weight:600;color:var(--gold);
  background:rgba(255,224,138,.08);border:1px solid rgba(255,224,138,.3);
  transition:.2s;white-space:nowrap;
}
.btn-mini:hover{background:rgba(255,224,138,.18)}
.btn-mini.gold{
  color:#1a1305;background:linear-gradient(135deg,var(--gold),var(--gold-2));
  border:0;box-shadow:0 6px 16px rgba(224,168,60,.3);
}
.peer-tag{display:flex;align-items:center;gap:10px;min-width:0}
.peer-name{font-size:14px;color:var(--text);white-space:nowrap;overflow:hidden;text-overflow:ellipsis}
.peer-name small{color:var(--muted);font-size:11px;margin-left:4px}
.s-avatar{
  flex:none;width:34px;height:34px;border-radius:50%;
  display:flex;align-items:center;justify-content:center;
  font-size:15px;font-weight:800;color:var(--gold);
  background:rgba(255,224,138,.12);border:1px solid rgba(255,224,138,.35);
}
.s-avatar.sm{width:30px;height:30px;font-size:13px}

.chat-box{
  flex:1;overflow-y:auto;display:flex;flex-direction:column;gap:10px;
  padding:12px;border-radius:14px;min-height:320px;
  background:rgba(255,255,255,.02);border:1px solid rgba(255,214,130,.08);
  scrollbar-width:thin;
}
.chat-msg{display:flex;flex-direction:column;align-items:flex-start;gap:2px;max-width:78%}
.chat-msg.mine{align-self:flex-end;align-items:flex-end}
.msg-bubble{
  padding:8px 13px;border-radius:14px;font-size:13px;line-height:1.6;
  color:var(--text);background:rgba(255,255,255,.06);
  border:1px solid rgba(255,214,130,.14);
  word-break:break-all;white-space:pre-wrap;
}
.chat-msg.mine .msg-bubble{
  color:#1a1305;background:linear-gradient(135deg,var(--gold),var(--gold-2));
  border:0;
}
.msg-time{font-size:10px;color:rgba(179,166,132,.6)}
.chat-input{display:flex;gap:8px}
.chat-input input{
  flex:1;height:38px;padding:0 12px;border-radius:10px;min-width:0;
  border:1px solid var(--panel-line);outline:0;
  background:rgba(255,255,255,.04);color:var(--text);font-size:13px;
}
.chat-input input:focus{border-color:rgba(255,224,138,.5)}
.empty-tip{font-size:12px;color:var(--muted);letter-spacing:1px;padding:6px 2px;text-align:center}
</style>
