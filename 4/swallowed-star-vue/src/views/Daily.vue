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
      <button class="nav-item" @click="goLeaderboard">全服排行榜</button>
      <button class="nav-item" @click="goRealms">秘境首页</button>
      <button class="nav-item" @click="goQuests">任务接取</button>
      <button class="nav-item" @click="goShop">商店兑换</button>
      <button class="nav-item" @click="goAuction">拍卖行</button>
      <button class="nav-item" @click="goCultivation">修炼境界</button>
      <button class="nav-item" @click="goFriends">好友</button>
      <button class="nav-item" @click="goBattle">大荒斗法</button>
      <button class="nav-item active">每日签到</button>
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

  <!-- ===== 主体（可滚动） ===== -->
  <main class="daily-shell">
    <!-- 题头 -->
    <section class="daily-hero">
      <div class="hero-deco">朝 暮 有 常 · 勤 修 不 辍</div>
      <h2>每日签到 · 日常修行</h2>
      <p class="sub">每日签到领取积分 · 连续签到奖励递增 · 完成任务引导，玩遍大荒诸境 · 今日可用修士积分为 <b>✦ {{ myPoints }}</b></p>
    </section>

    <!-- 签到卡 -->
    <section class="sign-card" :class="{ signed: sign.signedToday }">
      <div class="sign-glow"></div>
      <div class="sign-left">
        <div class="sign-caption">连续签到</div>
        <div class="streak-num">{{ sign.streak }}<small>天</small></div>
        <div class="sign-sub">
          <template v-if="sign.signedToday">今日已签到 · 明日继续可得 <b>✦ {{ nextPreview }}</b></template>
          <template v-else>今日签到可得 <b class="gold">✦ {{ sign.todayPoints }}</b></template>
        </div>
        <!-- 七日进度 -->
        <div class="week-track">
          <span
            v-for="d in 7"
            :key="d"
            class="week-dot"
            :class="{ on: d <= (sign.streak % 7 === 0 && sign.streak > 0 ? 7 : sign.streak % 7) }"
          >{{ d }}</span>
        </div>
        <div class="week-tip">每满 7 天额外 +{{ sign.streak7Bonus }} 积分 · 当前档 +{{ sign.base }} 起，每日 +{{ sign.step }}，上限 +{{ sign.cap }}</div>
      </div>

      <div class="sign-right">
        <button
          class="btn-checkin"
          :disabled="sign.signedToday || busyCheckin"
          @click="doCheckin"
        >
          <span class="ico">{{ sign.signedToday ? '✓' : '☀' }}</span>
          {{ sign.signedToday ? '今日已签' : (busyCheckin ? '签到中…' : '立即签到') }}
        </button>
        <div class="reward-preview">
          <span class="rp-label">今日奖励</span>
          <b>✦ {{ sign.todayPoints }}</b>
        </div>
        <div v-if="sign.streak7Today" class="bonus-flag">七七之期 · 额外 +{{ sign.streak7Bonus }}</div>
      </div>
    </section>

    <!-- 任务区 -->
    <section class="task-zone">
      <div class="zone-head">
        <div>
          <h3>日常修行 · 任务引导</h3>
          <p>完成对应行为即可领取积分，每个任务每日一次 · 今日已完成 <b>{{ doneCount }}/{{ totalTasks }}</b> · 可领 <b class="gold">{{ claimableCount }}</b> 项</p>
        </div>
        <div class="zone-progress">
          <div class="pg-bar"><span :style="{ width: progressPct + '%' }"></span></div>
          <div class="pg-label">{{ claimedCount }} / {{ totalTasks }} 已领奖</div>
        </div>
      </div>

      <div v-if="loading" class="empty-box">正在翻阅日常修行录…</div>
      <div v-else class="task-grid">
        <article
          v-for="t in tasks"
          :key="t.code"
          class="task-card"
          :class="{ done: t.done, claimed: t.claimed, claimable: t.claimable }"
        >
          <div class="task-icon">{{ t.icon }}</div>
          <div class="task-body">
            <div class="task-title">
              <h4>{{ t.name }}</h4>
              <span class="task-pts">+{{ t.points }}</span>
            </div>
            <p class="task-desc">{{ t.desc }}</p>
            <div class="task-status">
              <span v-if="t.claimed" class="st claimed">✓ 今日已领取</span>
              <span v-else-if="t.claimable" class="st claimable">● 可领取</span>
              <span v-else-if="t.done" class="st done">已完成 · 待领取</span>
              <span v-else class="st todo">未完成</span>
            </div>
          </div>
          <div class="task-action">
            <button
              v-if="t.claimable"
              class="btn-claim"
              :disabled="busyCode === t.code"
              @click="doClaim(t)"
            >{{ busyCode === t.code ? '领取中…' : '领取' }}</button>
            <button
              v-else-if="!t.claimed"
              class="btn-go"
              @click="router.push(t.route)"
            >去完成 →</button>
            <span v-else class="done-mark">✓</span>
          </div>
        </article>
      </div>
    </section>

    <!-- 积分账本 -->
    <section class="ledger">
      <div class="ledger-item"><span>签到累计</span><b>✦ {{ signPoints }}</b></div>
      <div class="ledger-item"><span>任务累计</span><b>✦ {{ taskPoints }}</b></div>
      <div class="ledger-item"><span>今日任务所得</span><b>✦ {{ todayTaskPoints }}</b></div>
      <div class="ledger-item total"><span>日常修行总计</span><b>✦ {{ signPoints + taskPoints }}</b></div>
    </section>
  </main>
</template>

<script setup>
import UserAvatar from '../components/UserAvatar.vue'
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { getSession, fetchMe, logout } from '../composables/useAuth.js'
import { useToast } from '../composables/useToast.js'
import { overviewApi, checkinApi, claimApi } from '../api/daily.js'
import { pointsApi } from '../api/quest.js'

const router = useRouter()
const { show } = useToast()

/* ===== 用户会话 ===== */
const session = getSession()
const nickname = ref((session && (session.nickname || session.username)) || '无名修士')
const avatarChar = ref((nickname.value || '荒')[0])
const selfAvatar = ref((session && session.avatar) || '')
const clock = ref('')
let timer = null

/* ===== 状态 ===== */
const loading = ref(true)
const sign = ref({
  signedToday: false, streak: 0, nextStreak: 1, todayPoints: 10,
  base: 10, step: 5, cap: 60, streak7Bonus: 30, streak7Today: false, lastCheckinAt: null
})
const tasks = ref([])
const totalTasks = ref(0)
const doneCount = ref(0)
const claimableCount = ref(0)
const claimedCount = ref(0)
const todayTaskPoints = ref(0)
const signPoints = ref(0)
const taskPoints = ref(0)
const myPoints = ref(0)
const busyCheckin = ref(false)
const busyCode = ref('')

const progressPct = computed(() => totalTasks.value ? Math.round(claimedCount.value * 100 / totalTasks.value) : 0)
const nextPreview = computed(() => {
  const n = sign.value.nextStreak + 1
  const base = sign.value.base
  const raw = base + (n - 1) * sign.value.step
  return Math.min(sign.value.cap, raw)
})

function tick() {
  const d = new Date()
  const p = (n) => String(n).padStart(2, '0')
  clock.value = `${d.getFullYear()}.${p(d.getMonth() + 1)}.${p(d.getDate())} ${p(d.getHours())}:${p(d.getMinutes())}:${p(d.getSeconds())}`
}

async function load() {
  try {
    const [o, pt] = await Promise.all([overviewApi(), pointsApi()])
    const d = o.data || {}
    sign.value = d.sign || sign.value
    tasks.value = d.tasks || []
    totalTasks.value = d.totalTasks || 0
    doneCount.value = d.doneCount || 0
    claimableCount.value = d.claimableCount || 0
    claimedCount.value = d.claimedCount || 0
    todayTaskPoints.value = d.todayTaskPoints || 0
    signPoints.value = d.checkinPoints || 0
    taskPoints.value = d.taskPoints || 0
    myPoints.value = (pt.data && pt.data.points) || 0
  } catch (e) {
    show(e.message || '加载签到信息失败，请稍后再试', 'err')
  } finally {
    loading.value = false
  }
}

async function doCheckin() {
  if (busyCheckin.value) return
  busyCheckin.value = true
  try {
    const res = await checkinApi()
    show(res.data?.message || '签到成功', 'ok')
    await load()
  } catch (e) {
    show(e.message || '签到失败，请稍后再试', 'err')
  } finally {
    busyCheckin.value = false
  }
}

async function doClaim(t) {
  if (busyCode.value) return
  busyCode.value = t.code
  try {
    const res = await claimApi(t.code)
    show(res.data?.message || `领取「${t.name}」奖励成功`, 'ok')
    await load()
  } catch (e) {
    show(e.message || '领取失败，请稍后再试', 'err')
  } finally {
    busyCode.value = ''
  }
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
  await load()
})
onBeforeUnmount(() => clearInterval(timer))

/* ===== 导航 ===== */
const goHome = () => router.push('/home')
const goCharacters = () => router.push('/characters')
const goLeaderboard = () => router.push('/leaderboard')
const goRealms = () => router.push('/realms')
const goQuests = () => router.push('/quests')
const goShop = () => router.push('/shop')
const goAuction = () => router.push('/auction')
const goCultivation = () => router.push('/cultivation')
const goFriends = () => router.push('/friends')
const goBattle = () => router.push('/battle')
const goProfile = () => router.push('/profile')
const goLogout = () => { logout(); router.push('/login') }
</script>

<style scoped>
/* 主体壳层（与首页同款滚动布局） */
.daily-shell{
  position:fixed;inset:0;z-index:2;
  overflow-y:auto;overflow-x:hidden;
  padding:100px 18px 60px;
  scrollbar-width:thin;scrollbar-color:rgba(255,214,130,.25) transparent;
}
.daily-shell::-webkit-scrollbar{width:6px}
.daily-shell::-webkit-scrollbar-thumb{background:rgba(255,214,130,.25);border-radius:3px}
.topnav .spacer{flex:1}

/* 题头 */
.daily-hero{text-align:center;max-width:900px;margin:4vh auto 30px;animation:rise .7s cubic-bezier(.2,.8,.2,1) both}
.daily-hero .hero-deco{font-size:12px;letter-spacing:10px;color:var(--cyan);opacity:.85;margin-bottom:12px}
.daily-hero h2{
  font-size:32px;letter-spacing:6px;font-weight:800;
  background:linear-gradient(90deg,var(--grad-start),var(--gold));
  -webkit-background-clip:text;background-clip:text;color:transparent;
  text-shadow:0 0 18px rgba(255,224,138,.25);
}
.daily-hero .sub{margin-top:12px;color:var(--muted);font-size:13px;letter-spacing:1px;line-height:1.9}
.daily-hero .sub b{color:var(--cyan)}
.daily-hero .sub b.gold{color:var(--gold)}
@keyframes rise{from{opacity:0;transform:translateY(26px) scale(.98)}to{opacity:1;transform:none}}

/* 签到卡 */
.sign-card{
  position:relative;max-width:900px;margin:0 auto 30px;
  display:grid;grid-template-columns:1fr auto;gap:24px;align-items:center;
  padding:28px 32px;border-radius:20px;overflow:hidden;
  background:var(--panel);border:1px solid var(--panel-line);
  backdrop-filter:blur(18px) saturate(140%);-webkit-backdrop-filter:blur(18px) saturate(140%);
  box-shadow:var(--shadow);
}
.sign-card::before{
  content:"";position:absolute;inset:0;border-radius:20px;padding:1px;pointer-events:none;
  background:linear-gradient(140deg,rgba(255,224,138,.6),rgba(140,232,184,.25) 45%,rgba(224,168,60,.5));
  -webkit-mask:linear-gradient(#000 0 0) content-box,linear-gradient(#000 0 0);
  -webkit-mask-composite:xor;mask-composite:exclude;opacity:.8;
}
.sign-glow{
  position:absolute;width:360px;height:360px;right:-120px;top:-160px;border-radius:50%;
  background:radial-gradient(circle,rgba(255,224,138,.22),transparent 70%);pointer-events:none;
}
.sign-card.signed .sign-glow{background:radial-gradient(circle,rgba(140,232,184,.2),transparent 70%)}
.sign-left{position:relative;z-index:1}
.sign-caption{font-size:12px;letter-spacing:4px;color:var(--muted)}
.streak-num{font-size:56px;font-weight:800;line-height:1.1;color:var(--gold);text-shadow:0 0 22px rgba(255,224,138,.35)}
.streak-num small{font-size:18px;margin-left:6px;color:var(--muted);font-weight:600}
.sign-sub{margin-top:6px;font-size:13px;color:var(--muted)}
.sign-sub b{color:var(--gold)}
.week-track{display:flex;gap:8px;margin-top:16px}
.week-dot{
  width:30px;height:30px;border-radius:50%;display:grid;place-items:center;
  font-size:12px;color:var(--muted);border:1px solid var(--panel-line);background:rgba(255,255,255,.04);
}
.week-dot.on{
  color:#241a05;font-weight:700;border-color:transparent;
  background:linear-gradient(135deg,var(--gold),var(--gold-2));
  box-shadow:0 0 12px rgba(255,224,138,.45);
}
.week-tip{margin-top:10px;font-size:11px;color:var(--muted);opacity:.85;letter-spacing:.5px}
.sign-right{position:relative;z-index:1;display:flex;flex-direction:column;align-items:center;gap:12px}
.btn-checkin{
  min-width:180px;height:56px;border:0;border-radius:14px;cursor:pointer;
  font-size:17px;font-weight:800;letter-spacing:4px;color:#241a05;
  background:linear-gradient(135deg,var(--gold),var(--gold-2));
  box-shadow:0 12px 28px rgba(224,168,60,.4),inset 0 1px 0 rgba(255,255,255,.5);
  transition:transform .15s,box-shadow .25s,filter .25s;
}
.btn-checkin:hover:not(:disabled){transform:translateY(-2px);box-shadow:0 16px 36px rgba(224,168,60,.55)}
.btn-checkin:active:not(:disabled){transform:translateY(0)}
.btn-checkin:disabled{filter:grayscale(.5) brightness(.85);cursor:default;opacity:.75}
.btn-checkin .ico{margin-right:6px}
.reward-preview{font-size:12px;color:var(--muted);display:flex;gap:8px;align-items:baseline}
.reward-preview b{font-size:16px;color:var(--gold)}
.bonus-flag{font-size:11px;color:var(--cyan);letter-spacing:1px}

/* 任务区 */
.task-zone{max-width:1120px;margin:0 auto}
.zone-head{display:flex;justify-content:space-between;align-items:flex-end;gap:20px;margin-bottom:18px;flex-wrap:wrap}
.zone-head h3{font-size:18px;letter-spacing:3px;color:var(--text)}
.zone-head p{margin-top:6px;font-size:12px;color:var(--muted);letter-spacing:.5px}
.zone-head p b{color:var(--cyan)}
.zone-head p b.gold{color:var(--gold)}
.zone-progress{min-width:180px}
.pg-bar{height:8px;border-radius:999px;background:rgba(255,255,255,.08);overflow:hidden;border:1px solid var(--panel-line)}
.pg-bar span{display:block;height:100%;background:linear-gradient(90deg,var(--cyan),var(--gold));transition:width .5s}
.pg-label{margin-top:6px;font-size:11px;color:var(--muted);text-align:right}

.task-grid{display:grid;grid-template-columns:repeat(auto-fill,minmax(300px,1fr));gap:14px}
.task-card{
  display:flex;gap:14px;align-items:center;padding:16px 16px;border-radius:16px;
  background:var(--panel);border:1px solid var(--panel-line);
  backdrop-filter:blur(12px);-webkit-backdrop-filter:blur(12px);
  box-shadow:0 8px 24px rgba(var(--ink),.3);
  transition:transform .2s,border-color .25s,box-shadow .25s;
  animation:rise .5s cubic-bezier(.2,.8,.2,1) both;
}
.task-card:hover{transform:translateY(-3px);border-color:rgba(255,224,138,.45)}
.task-card.claimed{opacity:.72}
.task-card.claimable{border-color:rgba(140,232,184,.55);box-shadow:0 0 20px rgba(140,232,184,.16)}
.task-icon{
  flex:0 0 48px;width:48px;height:48px;border-radius:14px;display:grid;place-items:center;font-size:24px;
  background:rgba(255,224,138,.1);border:1px solid var(--panel-line);
}
.task-card.done .task-icon{background:rgba(140,232,184,.12)}
.task-body{flex:1;min-width:0}
.task-title{display:flex;align-items:center;justify-content:space-between;gap:8px}
.task-title h4{font-size:15px;color:var(--text);letter-spacing:1px}
.task-pts{font-size:12px;font-weight:700;color:var(--gold);white-space:nowrap}
.task-desc{margin-top:4px;font-size:11.5px;color:var(--muted);line-height:1.6}
.task-status{margin-top:8px}
.st{font-size:11px;letter-spacing:.5px}
.st.todo{color:var(--muted)}
.st.done{color:var(--cyan)}
.st.claimable{color:var(--gold);font-weight:700}
.st.claimed{color:var(--muted)}
.task-action{flex:0 0 auto}
.btn-go,.btn-claim{
  padding:8px 14px;border-radius:10px;cursor:pointer;font-size:12px;font-weight:700;
  font-family:inherit;letter-spacing:1px;transition:.2s;
}
.btn-go{background:transparent;border:1px solid var(--panel-line);color:var(--cyan)}
.btn-go:hover{border-color:var(--cyan);background:rgba(140,232,184,.08)}
.btn-claim{background:linear-gradient(135deg,var(--gold),var(--gold-2));border:0;color:#241a05}
.btn-claim:hover:not(:disabled){filter:brightness(1.08);transform:translateY(-1px)}
.btn-claim:disabled{cursor:default;opacity:.7}
.done-mark{font-size:20px;color:var(--cyan)}

/* 账本 */
.ledger{max-width:1120px;margin:26px auto 0;display:grid;grid-template-columns:repeat(4,1fr);gap:12px}
.ledger-item{
  padding:14px 16px;border-radius:14px;text-align:center;
  background:var(--panel);border:1px solid var(--panel-line);backdrop-filter:blur(12px);
}
.ledger-item span{display:block;font-size:11px;color:var(--muted);letter-spacing:1px}
.ledger-item b{display:block;margin-top:6px;font-size:18px;color:var(--gold)}
.ledger-item.total b{color:var(--cyan)}
.empty-box{text-align:center;padding:50px 0;color:var(--muted);font-size:13px;letter-spacing:2px}

@media(max-width:760px){
  .sign-card{grid-template-columns:1fr;text-align:center}
  .week-track{justify-content:center}
  .sign-right{margin-top:6px}
  .ledger{grid-template-columns:repeat(2,1fr)}
  .daily-hero h2{font-size:24px;letter-spacing:3px}
}
@media(max-width:1280px){
  .topnav .clock{display:none}
  .nav-item{padding:8px 9px;font-size:12px;letter-spacing:0}
}
@media(max-width:1180px){
  .nav-menu{gap:2px;margin-left:2px}
}
</style>
