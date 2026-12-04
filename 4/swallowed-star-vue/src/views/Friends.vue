<template>
  <!-- ===== 顶部导航栏（复用全局 topnav 样式） ===== -->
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
      <button class="nav-item" @click="goRealms">秘境首页</button>
      <button class="nav-item" @click="goQuests">任务接取</button>
      <button class="nav-item" @click="goShop">商店兑换</button>
      <button class="nav-item" @click="goAuction">拍卖行</button>
      <button class="nav-item" @click="goCultivation">修炼境界</button>
      <button class="nav-item active">好友</button>
      <button class="nav-item" @click="goBattle">大荒斗法</button>
      <button class="nav-item" @click="goProfile">我的主页</button>
    </div>

    <span class="spacer"></span>
    <span class="clock">{{ clock }}</span>

    <div class="nav-user">
      <span class="avatar avatar-img" :title="nickname">
        <span class="fallback">{{ avatarChar }}</span>
        <img v-if="selfAvatar" :src="selfAvatar" :alt="nickname" @error="$event.target.style.display='none'">
      </span>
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

  <!-- ===== 交友录主体（可滚动） ===== -->
  <main class="fr-shell">
    <section class="fr-hero">
      <div class="hero-deco">大 荒 交 友 录</div>
      <h2>大荒交友录</h2>
      <p class="sub">结识道友 · 点道友卡上的「论道」进入私聊页面</p>
    </section>

    <div class="fr-body">
      <!-- ===== 左栏：寻访 + 申请 ===== -->
      <aside class="fr-side">
        <!-- 搜索添加好友 -->
        <div class="panel">
          <h3>✦ 寻访修士</h3>
          <div class="search-line">
            <input v-model="searchKw" type="text" placeholder="输入账号或昵称检索" maxlength="32" @keyup.enter="doSearch">
            <button class="btn-mini gold" @click="doSearch">寻访</button>
          </div>
          <div v-if="searchResults.length" class="search-list">
            <div v-for="u in searchResults" :key="u.username" class="search-item">
              <span class="s-avatar s-avatar-img">
                <span class="fallback">{{ (u.nickname || u.username)[0] }}</span>
                <img v-if="userAvatar(u.username)" :src="userAvatar(u.username)" :alt="u.nickname" loading="lazy" @error="$event.target.style.display='none'">
              </span>
              <span class="s-info">
                <b>{{ u.nickname }}</b>
                <small>@{{ u.username }}</small>
              </span>
              <span v-if="u.isFriend" class="tag-ok">已是道友</span>
              <span v-else-if="u.requestStatus === 'PENDING'" class="tag-wait">{{ u.requestDir === 'OUT' ? '待对方通过' : '对方已申请' }}</span>
              <button v-else class="btn-mini" @click="addFriend(u)">+ 结交</button>
            </div>
          </div>
          <p v-else-if="searched" class="empty-tip">未寻访到相关修士</p>
        </div>

        <!-- 收到的申请 -->
        <div class="panel">
          <h3>✦ 收到的申请 <span v-if="incoming.length" class="badge">{{ incoming.length }}</span></h3>
          <div v-if="incoming.length" class="req-list">
            <div v-for="r in incoming" :key="r.id" class="req-item">
              <span class="s-avatar s-avatar-img">
                <span class="fallback">{{ (r.userNickname || r.user)[0] }}</span>
                <img v-if="userAvatar(r.user)" :src="userAvatar(r.user)" :alt="r.userNickname" loading="lazy" @error="$event.target.style.display='none'">
              </span>
              <span class="s-info"><b>{{ r.userNickname }}</b><small>@{{ r.user }}</small></span>
              <span class="btn-group">
                <button class="btn-mini gold" @click="acceptReq(r)">通过</button>
                <button class="btn-mini danger" @click="declineReq(r)">拒绝</button>
              </span>
            </div>
          </div>
          <p v-else class="empty-tip">暂无待处理的好友申请</p>
        </div>
      </aside>

      <!-- ===== 右栏：好友列表 ===== -->
      <aside class="fr-side">
        <div class="panel grow">
          <h3>✦ 我的道友 <span class="cnt">{{ friends.length }}</span></h3>
          <div v-if="friends.length" class="friend-list">
            <div v-for="f in friends" :key="f.username" class="friend-item">
              <span class="s-avatar s-avatar-img">
                <span class="fallback">{{ (f.nickname || f.username)[0] }}</span>
                <img v-if="userAvatar(f.username)" :src="userAvatar(f.username)" :alt="f.nickname" loading="lazy" @error="$event.target.style.display='none'">
              </span>
              <span class="s-info">
                <b>{{ f.nickname }}</b>
                <small>@{{ f.username }}</small>
              </span>
              <span v-if="unread[f.username]" class="unread-badge">{{ unread[f.username] }}</span>
              <span class="btn-group">
                <button class="btn-mini gold" title="进入论道" @click.stop="goChat(f)">论道</button>
                <button class="btn-mini danger" title="删除好友" @click.stop="delFriend(f)">✕</button>
              </span>
            </div>
          </div>
          <p v-else class="empty-tip">还未结交道友，先去寻访吧</p>
        </div>
      </aside>
    </div>
  </main>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { getSession, fetchMe, logout } from '../composables/useAuth.js'
import { useToast } from '../composables/useToast.js'
import { pointsApi } from '../api/quest.js'
import {
  acceptFriendRequestApi, chatUnreadApi,
  declineFriendRequestApi, friendListApi, friendRequestsApi, removeFriendApi,
  searchUsersApi, sendFriendRequestApi
} from '../api/friend.js'

const router = useRouter()
const { show } = useToast()

/* ===== 用户会话 ===== */
const session = getSession()
const nickname = ref((session && (session.nickname || session.username)) || '无名修士')
const avatarChar = ref((nickname.value || '荒')[0])
const AVATARS = ['shihao','huolinger','liushen','shiyi','yunxi','yuechan','qinhao','caoyusheng',
  'damoshen','huangjingshizi','huohuang','kunpeng','mengtianzheng','qilin','qinyining','shencan',
  'shiyunfeng','shizhongtian','suanni','tianjiaoyi','xiaota','zhenhuang']
function userAvatar(name) {
  if (!name) return ''
  let h = 0
  for (let i = 0; i < name.length; i++) h = (h * 31 + name.charCodeAt(i)) >>> 0
  return `/avatars/${AVATARS[h % AVATARS.length]}.jpg`
}
const selfAvatar = computed(() => userAvatar(session && session.username))
const myPoints = ref(0)
const clock = ref('')
let timer = null

/* ===== 好友 / 申请 / 搜索 ===== */
const friends = ref([])
const incoming = ref([])
const outgoing = ref([])
const searchKw = ref('')
const searched = ref('')
const searchResults = ref([])
const unread = ref({})

/* ===== 数据加载 ===== */
async function loadPoints() {
  try {
    const res = await pointsApi()
    myPoints.value = (res.data && res.data.points) || 0
  } catch { myPoints.value = 0 }
}

async function loadFriends() {
  try {
    const res = await friendListApi()
    friends.value = res.data || []
  } catch { friends.value = [] }
}

async function loadRequests() {
  try {
    const res = await friendRequestsApi()
    incoming.value = (res.data && res.data.incoming) || []
    outgoing.value = (res.data && res.data.outgoing) || []
  } catch { incoming.value = []; outgoing.value = [] }
}

async function loadUnread() {
  try {
    const res = await chatUnreadApi()
    unread.value = res.data || {}
  } catch { unread.value = {} }
}

async function reloadAll() {
  await Promise.all([loadFriends(), loadRequests(), loadUnread(), loadPoints()])
}

/* ===== 搜索与申请 ===== */
async function doSearch() {
  const k = searchKw.value.trim()
  if (!k) { show('请输入账号或昵称再寻访', 'ok'); return }
  searched.value = k
  try {
    const res = await searchUsersApi(k)
    searchResults.value = res.data || []
  } catch (e) { show(e.message, 'err') }
}

async function addFriend(u) {
  try {
    await sendFriendRequestApi(u.username)
    show(`已向 ${u.nickname} 递上交友名帖，静候回应`, 'ok')
    await doSearch()
    await loadRequests()
  } catch (e) { show(e.message, 'err') }
}

async function acceptReq(r) {
  try {
    await acceptFriendRequestApi(r.id)
    show(`已与 ${r.userNickname} 结为道友`, 'ok')
    await reloadAll()
  } catch (e) { show(e.message, 'err') }
}

async function declineReq(r) {
  try {
    await declineFriendRequestApi(r.id)
    show('已婉拒该申请', 'ok')
    await loadRequests()
  } catch (e) { show(e.message, 'err') }
}

async function delFriend(f) {
  if (!window.confirm(`确定与 ${f.nickname} 绝交吗？聊天记录将保留，但无法继续私聊。`)) return
  try {
    await removeFriendApi(f.username)
    show('已绝交', 'ok')
    await reloadAll()
  } catch (e) { show(e.message, 'err') }
}

/* ===== 论道（跳转独立聊天页） ===== */
function goChat(f) {
  router.push({ path: '/friends/chat', query: { user: f.username } })
}

/* ===== 导航跳转 ===== */
const goHome = () => router.push('/home')
const goCharacters = () => router.push('/characters')
const goRealms = () => router.push('/realms')
const goQuests = () => router.push('/quests')
const goShop = () => router.push('/shop')
const goAuction = () => router.push('/auction')
const goCultivation = () => router.push('/cultivation')
const goBattle = () => router.push('/battle')
const goProfile = () => router.push('/profile')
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

  await reloadAll()
  // 未读消息轮询：新私信角标实时可见
  setInterval(() => { loadUnread(); loadPoints() }, 5000)
})
onBeforeUnmount(() => {
  clearInterval(timer)
})
</script>

<style scoped>
/* ===== 主体壳层（与其他页面同款滚动布局） ===== */
.fr-shell{
  position:fixed;inset:0;z-index:2;
  overflow-y:auto;overflow-x:hidden;
  padding:100px 18px 46px;
  scrollbar-width:thin;scrollbar-color:rgba(255,214,130,.25) transparent;
}
.fr-shell::-webkit-scrollbar{width:6px}
.fr-shell::-webkit-scrollbar-thumb{background:rgba(255,214,130,.25);border-radius:3px}
.topnav .spacer{flex:1}

/* ===== 首屏题头 ===== */
.fr-hero{
  max-width:1720px;margin:0 auto 22px;text-align:center;
  padding:34px 22px 20px;position:relative;
}
.hero-deco{
  position:absolute;top:6px;left:50%;transform:translateX(-50%);
  font-size:64px;font-weight:800;letter-spacing:18px;white-space:nowrap;
  color:rgba(255,224,138,.06);pointer-events:none;user-select:none;
}
.fr-hero h2{
  font-size:30px;letter-spacing:8px;font-weight:800;
  background:linear-gradient(90deg,#fff,var(--gold));
  -webkit-background-clip:text;background-clip:text;color:transparent;
}
.fr-hero .sub{color:var(--muted);margin-top:10px;font-size:13px;letter-spacing:2px}
.fr-hero .sub b{color:var(--gold)}

/* ===== 双栏主体 ===== */
.fr-body{
  max-width:980px;margin:0 auto;
  display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:18px;
  align-items:stretch;
}
.panel{
  padding:18px 16px;border-radius:var(--radius);
  background:var(--panel);border:1px solid var(--panel-line);
  box-shadow:var(--shadow);
  display:flex;flex-direction:column;gap:10px;min-width:0;
}
.panel.grow{flex:1;min-height:220px}
.panel h3{font-size:14.5px;letter-spacing:2px;color:var(--gold);font-weight:700;display:flex;align-items:center;gap:8px}
.panel h3 .badge{
  padding:1px 8px;border-radius:999px;font-size:11px;
  color:#1a1305;background:linear-gradient(135deg,var(--gold),var(--gold-2));
}
.panel h3 .cnt{font-size:12px;color:var(--muted);font-weight:400}

/* ===== 搜索 ===== */
.search-line{display:flex;gap:8px}
.search-line input{
  flex:1;height:36px;padding:0 12px;border-radius:10px;min-width:0;
  border:1px solid var(--panel-line);outline:0;
  background:rgba(255,255,255,.04);color:var(--text);font-size:13px;
}
.search-line input:focus{border-color:rgba(255,224,138,.5)}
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
.btn-mini.danger{color:var(--danger);border-color:rgba(255,107,129,.4);background:rgba(255,107,129,.08)}
.btn-mini.danger:hover{background:rgba(255,107,129,.18)}
.btn-group{display:flex;gap:6px;margin-left:auto}

.search-list,.req-list,.friend-list{display:flex;flex-direction:column;gap:8px;overflow-y:auto;scrollbar-width:thin}
.search-item,.req-item,.friend-item{
  display:flex;align-items:center;gap:10px;
  padding:8px 10px;border-radius:12px;
  background:rgba(255,255,255,.03);border:1px solid rgba(255,214,130,.1);
}
.friend-item{transition:.2s}
.friend-item:hover{background:rgba(255,224,138,.08)}
.s-avatar{
  flex:none;width:34px;height:34px;border-radius:50%;
  display:flex;align-items:center;justify-content:center;
  font-size:15px;font-weight:800;color:var(--gold);
  background:rgba(255,224,138,.12);border:1px solid rgba(255,224,138,.35);
}
.s-avatar-img{position:relative;overflow:hidden}
.s-avatar-img .fallback{position:absolute;inset:0;display:flex;align-items:center;justify-content:center}
.s-avatar-img img{position:absolute;inset:0;width:100%;height:100%;object-fit:cover;object-position:center 15%;z-index:1}
.nav-user .avatar-img{position:relative;overflow:hidden}
.nav-user .avatar-img .fallback{position:absolute;inset:0;display:flex;align-items:center;justify-content:center}
.nav-user .avatar-img img{position:absolute;inset:0;width:100%;height:100%;object-fit:cover;object-position:center 15%;z-index:1}
.s-info{display:flex;flex-direction:column;gap:1px;min-width:0;flex:1}
.s-info b{font-size:13px;color:var(--text);white-space:nowrap;overflow:hidden;text-overflow:ellipsis}
.s-info small{font-size:11px;color:var(--muted)}
.tag-ok,.tag-wait{font-size:11px;color:var(--cyan);white-space:nowrap}
.tag-wait{color:var(--muted)}
.unread-badge{
  flex:none;min-width:20px;height:20px;padding:0 6px;border-radius:999px;
  display:flex;align-items:center;justify-content:center;
  font-size:11px;font-weight:700;color:#1a1305;
  background:linear-gradient(135deg,var(--danger),#ff9d7a);
}
.empty-tip{font-size:12px;color:var(--muted);letter-spacing:1px;padding:6px 2px}

.fade-enter-active,.fade-leave-active{transition:opacity .25s}
.fade-enter-from,.fade-leave-to{opacity:0}

@media (max-width:760px){
  .fr-body{grid-template-columns:1fr}
}
</style>
