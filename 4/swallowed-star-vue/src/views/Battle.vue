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
      <button class="nav-item active">大荒斗法</button>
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

  <!-- ===== 斗法主体 ===== -->
  <main class="battle-shell">
    <!-- ===== 大厅：选对手 ===== -->
    <template v-if="phase === 'lobby'">
      <section class="battle-hero">
        <div class="hero-deco">大 荒 斗 法</div>
        <h2>大荒斗法</h2>
        <p class="sub">以战养战 · 你的战力就是你的刀锋 · 攻击 <b>{{ me.attack || 0 }}</b> · 血量 <b>{{ me.maxHp || 0 }}</b> · 当前连胜 <b class="streak">{{ winStreak }}</b></p>
        <p class="rule-line">普通攻击无冷却 · 已参悟功法化为技能（品阶越高倍率越高）· 装备武器解锁专属杀技 · 丹药战斗中可用（真实消耗）· 暴击 15% / 连击 20% / 敌方残血狂暴</p>
      </section>

      <!-- 我的面板 -->
      <section class="me-panel">
        <UserAvatar class="me-avatar" :style="meAvatarStyle" :avatar="me.avatar" :name="me.nickname || nickname" />
        <div class="me-info">
          <b>{{ me.nickname || nickname }}</b>
          <span>{{ me.realmName || '搬血' }}境 · 攻击 {{ me.attack || 0 }} · 血量 {{ me.maxHp || 0 }}</span>
          <div class="me-chips">
            <span v-if="me.weapon" class="chip weapon">⚔ {{ me.weapon.name }} +{{ me.weapon.power }}</span>
            <span v-for="(b, i) in (me.buffs || [])" :key="'bf' + i" class="chip buff">🧪 {{ b.name }} +{{ b.value }}</span>
            <span v-if="!(me.weapon || []).length && !(me.buffs || []).length" class="chip">未装备武器 · 无丹药增益</span>
          </div>
        </div>
        <div class="me-stats">
          <div><b>{{ stats.total || 0 }}</b><span>总场次</span></div>
          <div><b>{{ stats.wins || 0 }}</b><span>胜</span></div>
          <div><b>{{ stats.losses || 0 }}</b><span>负</span></div>
          <div><b>{{ winStreak }}</b><span>连胜</span></div>
        </div>
      </section>

      <!-- 对手图鉴 -->
      <div class="result-head">
        <h3>择敌开战 · 共 <b>{{ opponents.length }}</b> 档对手</h3>
        <span>档位越高，奖励修为越丰</span>
      </div>
      <div class="opp-grid">
        <article v-for="o in opponents" :key="o.id" class="opp-card" :style="oppStyle(o)">
          <div class="opp-portrait">
            <span class="opp-glyph fallback">{{ o.glyph }}</span>
            <img v-if="oppCover(o)" :src="oppCover(o)" :alt="o.name + '立绘'" loading="lazy" @error="$event.target.style.display='none'">
          </div>
          <h4>{{ o.name }}</h4>
          <span class="tier-badge" :style="tierStyle(o.tier)">{{ o.tier }}</span>
          <p class="opp-desc">{{ o.desc }}</p>
          <div class="opp-bars">
            <div class="obar"><span>血量 {{ o.hp }}</span><div class="obar-fill hp" :style="{ width: (o.hp / 18000 * 100) + '%' }"></div></div>
            <div class="obar"><span>攻击 {{ o.atk }}</span><div class="obar-fill atk" :style="{ width: (o.atk / 1300 * 100) + '%' }"></div></div>
          </div>
          <div class="opp-foot">
            <span class="reward">🏆 得胜修为 +{{ o.expReward }}</span>
            <button class="btn-fight" @click="startBattle(o)">开 战</button>
          </div>
        </article>
      </div>

      <!-- 战绩 -->
      <section class="log-zone">
        <div class="order-head">
          <h3>✦ 斗法战绩</h3>
          <span v-if="logs.length">最近 {{ logs.length }} 场</span>
          <span v-else>尚无战绩 · 择一对手开战</span>
        </div>
        <div v-if="logs.length" class="blog-list">
          <div v-for="l in logs" :key="l.id" class="blog-item" :class="'r-' + l.result">
            <span class="b-res">{{ resultText(l.result) }}</span>
            <div class="b-main">
              <b>vs {{ l.opponentName }}</b>
              <span>{{ l.opponentTier }} · {{ l.rounds }} 回合 · {{ fmtTime(l.createdAt) }}</span>
            </div>
            <span class="b-exp" :class="{ dim: !l.expGain }">{{ l.expGain > 0 ? '修为 +' + l.expGain : '—' }}</span>
          </div>
        </div>
      </section>
    </template>

    <!-- ===== 竞技场：战斗中 ===== -->
    <template v-else>
      <section class="arena-head">
        <h2>⚔ 第 {{ st.round }} 回合</h2>
        <button class="btn-flee" :disabled="busy" @click="doFlee">🏳 收势撤离</button>
      </section>

      <!-- 战场 -->
      <div class="arena">
        <!-- 我方 -->
        <div class="fighter" :class="[playerAnimClass, { hurtFx: playerHit, healFx: playerHeal }]" :style="playerSideStyle">
          <UserAvatar class="f-avatar" :style="meAvatarStyle" :avatar="st.player?.avatar" :name="st.player?.nickname || nickname" />
          <b class="f-name">{{ st.player?.nickname }}</b>
          <span class="f-sub">{{ st.player?.realmName }}境 · 攻击 {{ st.player?.attack }}</span>
          <div class="hp-bar"><div class="hp-fill mine" :style="{ width: playerHpPct + '%' }"></div><span class="hp-num">{{ localHp }} / {{ st.player?.maxHp }}</span></div>
          <div class="f-chips">
            <span v-for="(b, i) in (st.player?.buffs || [])" :key="'pb' + i" class="chip buff">🧪 {{ b.name }}</span>
          </div>
          <div class="fx-layer">
            <span v-for="f in floaters.filter(x => x.side === 'player')" :key="f.id" class="float-dmg" :class="f.cls">{{ f.text }}</span>
          </div>
        </div>

        <!-- VS -->
        <div class="vs-zone">
          <span class="vs-mark">VS</span>
          <span class="vs-sub">斗法中</span>
        </div>

        <!-- 敌方 -->
        <div class="fighter foe" :class="[oppAnimClass, { hurtFx: oppHit, dead: oppHp <= 0 }]">
          <div class="f-avatar foe-avatar" :style="oppAvatarStyle">
            <span class="fallback">{{ st.opp?.glyph }}</span>
            <img v-if="oppCover(st.opp)" :src="oppCover(st.opp)" :alt="st.opp?.name + '立绘'" @error="$event.target.style.display='none'">
          </div>
          <b class="f-name">{{ st.opp?.name }}</b>
          <span class="f-sub">{{ st.opp?.tier }} · 攻击 {{ st.opp?.atk }}<template v-if="st.opp?.enraged"> · 🔥 狂暴</template></span>
          <div class="hp-bar"><div class="hp-fill foe-fill" :style="{ width: oppHpPct + '%' }"></div><span class="hp-num">{{ localOppHp }} / {{ st.opp?.maxHp }}</span></div>
          <div class="fx-layer">
            <span v-if="oppFx === 'slash'" class="slash-fx"></span>
            <span v-if="oppFx === 'orb'" class="orb-hit"></span>
            <span v-for="f in floaters.filter(x => x.side === 'opp')" :key="f.id" class="float-dmg" :class="f.cls">{{ f.text }}</span>
          </div>
        </div>

        <!-- 飞行法球（功法技） -->
        <span v-if="orbFlying" class="orb-fly"></span>
      </div>

      <!-- 技能区 -->
      <section class="action-zone">
        <div class="skill-row">
          <button
            v-for="s in st.skills"
            :key="s.id"
            class="skill-btn"
            :class="{ 'on-cd': s.cdLeft > 0, gongfa: s.kind === 'gongfa', weapon: s.kind === 'weapon' }"
            :style="s.kind === 'gongfa' ? gradeBtnStyle(s.grade) : null"
            :disabled="busy || s.cdLeft > 0 || phase !== 'arena' || ended"
            @click="castSkill(s)"
          >
            <span class="s-glyph">{{ s.glyph }}</span>
            <span class="s-body">
              <b>{{ s.name }}</b>
              <i>{{ s.mult }}×{{ s.cdLeft > 0 ? ' · 调息 ' + s.cdLeft : s.cd > 0 ? ' · 冷却 ' + s.cd + ' 回合' : ' · 无冷却' }}</i>
            </span>
            <span v-if="s.cdLeft > 0" class="cd-mask">{{ s.cdLeft }}</span>
          </button>
        </div>

        <div v-if="(st.pills || []).length" class="pill-row">
          <span class="pill-label">丹药（真实消耗 · 不耗回合）</span>
          <button
            v-for="p in st.pills"
            :key="p.itemId"
            class="pill-btn"
            :disabled="busy"
            @click="usePill(p)"
          >
            <span class="s-glyph">{{ p.glyph }}</span>
            <b>{{ p.name }} ×{{ p.remaining }}</b>
            <i>{{ p.battleTip }}</i>
          </button>
        </div>
      </section>

      <!-- 战斗日志 -->
      <section class="blog-live">
        <h3>✦ 战况实录</h3>
        <div class="blog-scroll">
          <p v-for="(l, i) in liveLogs" :key="'lg' + i" :class="{ hot: i === liveLogs.length - 1 }">
            <em v-if="l.round > 0">【R{{ l.round }}】</em>{{ l.text }}
          </p>
        </div>
      </section>

      <!-- 结算弹层 -->
      <transition name="fade">
        <div v-if="showResult" class="result-mask">
          <div class="result-panel" :class="'r-' + st.status">
            <span class="r-icon">{{ st.status === 'WIN' ? '🏆' : st.status === 'LOSE' ? '💀' : '🏳' }}</span>
            <h3>{{ st.status === 'WIN' ? '斗法得胜' : st.status === 'LOSE' ? '力有不逮' : '战术撤退' }}</h3>
            <p class="r-line">
              {{ st.status === 'WIN'
                ? `击败「${st.opp?.name}」· 修为 +${st.expGain}（已入账问道台）`
                : st.status === 'LOSE' ? `败于「${st.opp?.name}」之手 · 无奖励，修炼再来` : `已撤离战场 · 无奖励` }}
            </p>
            <p class="r-sub">当前连胜 {{ st.winStreak || 0 }} 场</p>
            <div class="r-btns">
              <button class="btn-fight" @click="backLobby">再 战</button>
              <button class="btn-ghost" @click="backLobby">返回大厅</button>
            </div>
          </div>
        </div>
      </transition>
    </template>
  </main>
</template>

<script setup>
import UserAvatar from '../components/UserAvatar.vue'
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { getSession, fetchMe, logout } from '../composables/useAuth.js'
import { lobbyApi, startApi, skillApi, pillApi, fleeApi, stateApi, battleLogsApi } from '../api/battle.js'

const router = useRouter()

/* ===== 会话 ===== */
const session = getSession()
const nickname = ref((session && (session.nickname || session.username)) || '无名修士')
const avatarChar = ref((nickname.value || '荒')[0])
const selfAvatar = ref((session && session.avatar) || '')
const myPoints = ref(0)
const clock = ref('')
let timer = null

/* ===== 大厅数据 ===== */
const phase = ref('lobby')
const opponents = ref([])
const me = ref({})
const winStreak = ref(0)
const stats = ref({})
const logs = ref([])

/* ===== 战斗状态 ===== */
const st = ref({})
const busy = ref(false)
const ended = computed(() => st.value.status && st.value.status !== 'FIGHTING')
const showResult = ref(false)
const liveLogs = ref([])

/* 本地血量（播放动画时逐步扣减，结束后以后端为准） */
const localHp = ref(0)
const localOppHp = ref(0)
const playerHpPct = computed(() => st.value.player?.maxHp ? Math.max(0, Math.round(localHp.value / st.value.player.maxHp * 100)) : 0)
const oppHpPct = computed(() => st.value.opp?.maxHp ? Math.max(0, Math.round(localOppHp.value / st.value.opp.maxHp * 100)) : 0)

/* 动画状态 */
const playerAnim = ref('')
const oppAnim = ref('')
const playerHit = ref(false)
const oppHit = ref(false)
const playerHeal = ref(false)
const oppFx = ref('') // slash / orb
const orbFlying = ref(false)
const floaters = ref([])
let floatId = 0

const playerAnimClass = computed(() => ({
  lungeL: playerAnim.value === 'lunge',
  glowGold: playerAnim.value === 'glow'
}))
const oppAnimClass = computed(() => ({
  lungeR: oppAnim.value === 'lunge',
  glowRed: oppAnim.value === 'glow',
  dieFade: oppAnim.value === 'die'
}))

const TIER_COLORS = { 上古: '#8ce8b8', 真仙: '#ff9d7a', 仙王: '#9fd8ff', 仙帝: '#ffe08a' }
const GRADE_COLORS = { 绝世: '#ffe08a', 绝顶: '#ff9d7a', 一流: '#9fd8ff', 上乘: '#8ce8b8', 中乘: '#b3a684' }

const sleep = (ms) => new Promise((r) => setTimeout(r, ms))

/* ===== 数据加载 ===== */
async function loadLobby() {
  const res = await lobbyApi()
  const d = res.data || {}
  opponents.value = d.opponents || []
  me.value = d.me || {}
  winStreak.value = d.winStreak || 0
  stats.value = d.stats || {}
}
async function loadLogs() {
  const res = await battleLogsApi(10)
  logs.value = res.data || []
}

/* ===== 开战 / 重连 ===== */
async function startBattle(opp) {
  try {
    const res = await startApi(opp.id)
    enterArena(res.data)
  } catch (e) {
    // 已有战斗进行中：恢复会话
    if ((e.message || '').includes('已有战斗')) {
      const s = await stateApi()
      if (s.data && s.data.status === 'FIGHTING') enterArena(s.data)
    }
    alert(e.message || '开战失败')
  }
}

function enterArena(data) {
  st.value = data
  liveLogs.value = [...(data.logs || [])]
  localHp.value = data.player?.hp ?? 0
  localOppHp.value = data.opp?.hp ?? 0
  showResult.value = false
  phase.value = 'arena'
}

async function resumeOrLobby() {
  try {
    const s = await stateApi()
    if (s.data && s.data.status === 'FIGHTING') {
      enterArena(s.data)
      return
    }
  } catch { /* 忽略 */ }
  phase.value = 'lobby'
}

/* ===== 技能 / 丹药 / 逃跑 ===== */
async function castSkill(skill) {
  if (busy.value || ended.value) return
  busy.value = true
  try {
    const res = await skillApi(skill.id)
    await playEvents(res.data.events || [], skill.kind)
    applyFinal(res.data)
  } catch (e) {
    alert(e.message || '出招失败')
  } finally {
    busy.value = false
  }
}

async function usePill(pill) {
  if (busy.value || ended.value) return
  busy.value = true
  try {
    const res = await pillApi(pill.itemId)
    await playEvents(res.data.events || [], 'pill')
    applyFinal(res.data)
  } catch (e) {
    alert(e.message || '服丹失败')
  } finally {
    busy.value = false
  }
}

async function doFlee() {
  if (busy.value || ended.value) return
  if (!confirm('确认收势撤离？本场无奖励。')) return
  busy.value = true
  try {
    const res = await fleeApi()
    st.value = res.data
    showResult.value = true
  } finally {
    busy.value = false
  }
}

function applyFinal(data) {
  st.value = data
  liveLogs.value = [...(data.logs || [])]
  localHp.value = data.player?.hp ?? localHp.value
  localOppHp.value = data.opp?.hp ?? localOppHp.value
  if (data.status && data.status !== 'FIGHTING') {
    setTimeout(() => { showResult.value = true }, 500)
    loadLobby()
    loadLogs()
  }
}

function backLobby() {
  showResult.value = false
  phase.value = 'lobby'
  loadLobby()
  loadLogs()
}

/* ===== 动画播放（按事件流顺序演出） ===== */
async function playEvents(events, kind) {
  for (const ev of events) {
    await playOne(ev, kind)
  }
}

async function playOne(ev, kind) {
  const isPlayer = ev.actor === 'player'
  const targetSide = isPlayer ? 'opp' : 'player'

  // 非伤害事件：增益 / 治疗 / 狂暴 / 阵亡
  if (['heal', 'buff', 'enrage', 'die'].includes(ev.type)) {
    if (isPlayer) {
      if (ev.type === 'heal') playerHeal.value = true
      else playerAnim.value = 'glow'
    } else {
      oppAnim.value = ev.type === 'die' ? 'die' : 'glow'
    }
    pushFloat(targetSide === 'opp' ? 'opp' : 'player', ev, ev.type)
    liveLogs.value = [...liveLogs.value, { round: st.value.round, text: ev.text }]
    await sleep(750)
    playerAnim.value = ''; oppAnim.value = ''; playerHeal.value = false
    return
  }

  // 闪避事件：攻击方扑空
  if (ev.type === 'dodge') {
    if (isPlayer) playerAnim.value = 'lunge'; else oppAnim.value = 'lunge'
    await sleep(240)
    pushFloat(isPlayer ? 'opp' : 'player', ev, 'miss')
    liveLogs.value = [...liveLogs.value, { round: st.value.round, text: ev.text }]
    await sleep(520)
    playerAnim.value = ''; oppAnim.value = ''
    return
  }

  // 伤害事件：skill / crit / combo / attack
  if (isPlayer) playerAnim.value = 'lunge'; else oppAnim.value = 'lunge'
  await sleep(220)
  // 攻击特效：功法=飞行法球，武器/普攻=斩击，敌方=红爪痕
  if (isPlayer && kind === 'gongfa') {
    orbFlying.value = true
    await sleep(420)
    orbFlying.value = false
    oppFx.value = 'orb'
  } else {
    if (targetSide === 'opp') oppFx.value = 'slash'
    await sleep(200)
  }
  // 命中：抖动 + 飘字 + 扣血
  if (targetSide === 'opp') { oppHit.value = true } else { playerHit.value = true }
  const cls = ev.type === 'crit' ? 'crit' : isPlayer ? 'dmg' : 'hurt'
  const label = ev.type === 'combo' ? '连击 -' : ''
  pushFloat(targetSide, { text: label + ev.damage, type: ev.type }, cls)
  if (isPlayer) localOppHp.value = Math.max(0, localOppHp.value - ev.damage)
  else localHp.value = Math.max(0, localHp.value - ev.damage)
  liveLogs.value = [...liveLogs.value, { round: st.value.round, text: ev.text }]
  await sleep(560)
  playerAnim.value = ''; oppAnim.value = ''
  oppHit.value = false; playerHit.value = false; oppFx.value = ''
}

/** 飘字 */
function pushFloat(side, ev, cls) {
  const id = ++floatId
  const text = cls === 'heal' ? '+' + ev.damage
    : cls === 'buff' ? '战力 +' + ev.damage
    : cls === 'miss' ? '闪 避'
    : cls === 'enrage' ? '🔥 狂暴'
    : ev.text
  floaters.value.push({ id, side, text, cls })
  setTimeout(() => { floaters.value = floaters.value.filter((f) => f.id !== id) }, 1100)
}

/* ===== 展示辅助 ===== */
const TIER_BAR = { 上古: '#8ce8b8', 真仙: '#ff9d7a', 仙王: '#9fd8ff', 仙帝: '#ffe08a' }
function tierStyle(t) {
  const c = TIER_COLORS[t] || '#b3a684'
  return { color: c, borderColor: c + '55', background: c + '14' }
}
function oppStyle(o) {
  const c = TIER_BAR[o.tier] || '#b3a684'
  return { '--opp-c': c }
}
function oppCover(o) {
  if (!o || !o.id) return ''
  return o.cover || `/battle/${o.id}.jpg`
}
function oppAvatarStyle() {
  const c = TIER_BAR[st.value.opp?.tier] || '#b3a684'
  return { color: c, background: c + '14', border: '1px solid ' + c + '55', boxShadow: `0 0 24px ${c}33` }
}
function playerSideStyle() {
  return { '--side-c': '#ffe08a' }
}
const meAvatarStyle = {
  color: '#ffe08a',
  background: 'rgba(255,224,138,.1)',
  border: '1px solid rgba(255,224,138,.45)',
  boxShadow: '0 0 24px rgba(255,224,138,.25)'
}
function gradeBtnStyle(grade) {
  const c = GRADE_COLORS[grade] || '#b3a684'
  return { borderColor: c + '66', color: c }
}
function resultText(r) {
  return r === 'WIN' ? '胜' : r === 'LOSE' ? '负' : '逃'
}
function fmtTime(t) {
  if (!t) return '—'
  return String(t).replace('T', ' ').slice(5, 16)
}

/* ===== 时钟 + 登录态 ===== */
function tick() {
  const d = new Date()
  const p = (n) => String(n).padStart(2, '0')
  clock.value = `${d.getFullYear()}.${p(d.getMonth() + 1)}.${p(d.getDate())} ${p(d.getHours())}:${p(d.getMinutes())}:${p(d.getSeconds())}`
}

onMounted(async () => {
  tick()
  timer = setInterval(tick, 1000)
  const meRes = await fetchMe()
  if (!meRes) {
    logout()
    router.push('/login')
    return
  }
  nickname.value = meRes.nickname || meRes.username || nickname.value
  avatarChar.value = (nickname.value || '荒')[0]
  selfAvatar.value = meRes.avatar || ''
  myPoints.value = meRes.points ?? myPoints.value
  await loadLobby()
  loadLogs()
  resumeOrLobby()
})
onBeforeUnmount(() => clearInterval(timer))

const goHome = () => router.push('/home')
const goCharacters = () => router.push('/characters')
const goLeaderboard = () => router.push('/leaderboard')
const goRealms = () => router.push('/realms')
const goQuests = () => router.push('/quests')
const goShop = () => router.push('/shop')
const goAuction = () => router.push('/auction')
const goCultivation = () => router.push('/cultivation')
const goFriends = () => router.push('/friends')
const goDaily = () => router.push('/daily')
const goProfile = () => router.push('/profile')
const goLogout = () => { logout(); router.push('/login') }
</script>

<style scoped>
.battle-shell{
  position:fixed;inset:0;z-index:2;
  overflow-y:auto;overflow-x:hidden;
  padding:100px 18px 46px;
  scrollbar-width:thin;scrollbar-color:rgba(255,214,130,.25) transparent;
}
.battle-shell::-webkit-scrollbar{width:6px}
.battle-shell::-webkit-scrollbar-thumb{background:rgba(255,214,130,.25);border-radius:3px}
.topnav .spacer{flex:1}
.points-chip{
  display:inline-flex;align-items:center;gap:4px;padding:4px 12px;border-radius:999px;
  font-size:12px;font-weight:700;color:var(--gold);background:rgba(255,224,138,.1);
  border:1px solid rgba(255,224,138,.35);letter-spacing:1px;white-space:nowrap;cursor:pointer;
}

/* ===== 题头 ===== */
.battle-hero{max-width:1200px;margin:0 auto 20px;text-align:center;padding:40px 22px 20px;position:relative}
.hero-deco{
  position:absolute;top:2px;left:50%;transform:translateX(-50%);
  font-size:64px;font-weight:800;letter-spacing:18px;white-space:nowrap;
  color:rgba(255,224,138,.06);pointer-events:none;user-select:none;
}
.battle-hero h2{
  font-size:30px;letter-spacing:6px;font-weight:800;
  background:linear-gradient(90deg,#fff,var(--gold));
  -webkit-background-clip:text;background-clip:text;color:transparent;
}
.battle-hero .sub{margin-top:10px;font-size:13px;color:var(--muted);letter-spacing:1px}
.battle-hero .sub b{color:var(--gold)}
.battle-hero .sub .streak{color:#ff9d7a;text-shadow:0 0 10px rgba(255,157,122,.5)}
.rule-line{margin-top:8px;font-size:11.5px;color:rgba(179,166,132,.8);letter-spacing:.5px}

/* ===== 我的面板 ===== */
.me-panel{
  max-width:1200px;margin:0 auto 22px;padding:16px 22px;border-radius:16px;
  display:flex;align-items:center;gap:18px;flex-wrap:wrap;
  background:var(--panel);border:1px solid var(--panel-line);box-shadow:var(--shadow);
  backdrop-filter:blur(12px);-webkit-backdrop-filter:blur(12px);
}
.me-avatar{
  width:64px;height:64px;flex:none;border-radius:50%;
  display:flex;align-items:center;justify-content:center;
  font-size:28px;font-weight:800;
}
.me-info b{font-size:16px;letter-spacing:2px;color:var(--text)}
.me-info span{display:block;margin-top:4px;font-size:12px;color:var(--muted);letter-spacing:1px}
.me-chips{display:flex;gap:8px;margin-top:8px;flex-wrap:wrap}
.chip{
  padding:2px 10px;border-radius:999px;font-size:11px;letter-spacing:1px;
  color:var(--muted);border:1px solid rgba(255,255,255,.12);background:rgba(255,255,255,.04);
}
.chip.weapon{color:#ff9d7a;border-color:rgba(255,157,122,.4);background:rgba(255,157,122,.08)}
.chip.buff{color:#8ce8b8;border-color:rgba(140,232,184,.4);background:rgba(140,232,184,.08)}
.me-stats{margin-left:auto;display:flex;gap:22px;text-align:center}
.me-stats b{
  display:block;font-size:20px;font-weight:800;
  background:linear-gradient(90deg,#fff,var(--gold));
  -webkit-background-clip:text;background-clip:text;color:transparent;
}
.me-stats span{font-size:11px;color:var(--muted);letter-spacing:2px}

/* ===== 对手卡 ===== */
.result-head{max-width:1200px;margin:0 auto 14px;display:flex;justify-content:space-between;align-items:baseline}
.result-head h3{font-size:15px;letter-spacing:3px;color:var(--gold);font-weight:700}
.result-head h3 b{color:var(--gold)}
.result-head span{font-size:11.5px;color:var(--muted);letter-spacing:1px}
.opp-grid{
  max-width:1200px;margin:0 auto 24px;
  display:grid;grid-template-columns:repeat(auto-fit,minmax(250px,1fr));gap:16px;
}
.opp-card{
  padding:0 18px 16px;border-radius:16px;text-align:center;position:relative;overflow:hidden;
  background:var(--panel);border:1px solid var(--panel-line);box-shadow:var(--shadow);
  transition:.25s;animation:cardIn .5s both;
}
@keyframes cardIn{from{opacity:0;transform:translateY(10px)}to{opacity:1;transform:none}}
.opp-card:hover{transform:translateY(-3px);border-color:var(--opp-c, var(--gold))}
.opp-portrait{
  position:relative;width:calc(100% + 36px);margin:0 -18px 12px;
  aspect-ratio:4/3;overflow:hidden;background:rgba(255,255,255,.04);
  border-bottom:1px solid var(--panel-line);
}
.opp-portrait img{display:block;width:100%;height:100%;object-fit:cover;object-position:center 22%;position:absolute;inset:0;z-index:2;transition:transform .4s}
.opp-card:hover .opp-portrait img{transform:scale(1.05)}
.opp-portrait::after{
  content:"";position:absolute;inset:0;pointer-events:none;z-index:3;
  background:linear-gradient(180deg,rgba(16,13,7,.28) 0%,rgba(16,13,7,0) 42%,rgba(16,13,7,.6) 100%);
}
.opp-glyph{font-size:44px;filter:drop-shadow(0 0 12px var(--opp-c, var(--gold)))}
.opp-portrait .opp-glyph.fallback{
  position:absolute;inset:0;display:flex;align-items:center;justify-content:center;font-size:56px;
}
.opp-card h4{margin-top:0;font-size:17px;letter-spacing:3px;color:var(--text)}
.tier-badge{
  display:inline-block;margin-top:6px;padding:2px 12px;border-radius:999px;
  font-size:11px;font-weight:700;letter-spacing:2px;border:1px solid transparent;
}
.opp-desc{margin-top:8px;font-size:11.5px;line-height:1.7;color:var(--muted);letter-spacing:.5px;min-height:52px}
.opp-bars{margin-top:6px;display:flex;flex-direction:column;gap:6px;text-align:left}
.obar{position:relative;height:16px;border-radius:999px;background:rgba(255,255,255,.05);overflow:hidden;border:1px solid rgba(255,255,255,.08)}
.obar span{
  position:absolute;inset:0;display:flex;align-items:center;justify-content:center;
  font-size:10px;color:#fdf6e3;letter-spacing:1px;z-index:2;
}
.obar-fill{height:100%;border-radius:999px;transition:width .6s}
.obar-fill.hp{background:linear-gradient(90deg,#b33a3a,#ff7a5c)}
.obar-fill.atk{background:linear-gradient(90deg,#8a6a1f,var(--gold))}
.opp-foot{margin-top:12px;display:flex;justify-content:space-between;align-items:center}
.reward{font-size:11.5px;color:var(--gold);letter-spacing:1px}
.btn-fight{
  padding:7px 20px;border-radius:10px;cursor:pointer;border:none;
  font-family:inherit;font-size:12.5px;font-weight:700;letter-spacing:3px;color:#1a1305;
  background:linear-gradient(135deg,var(--gold),var(--gold-2));transition:.2s;
}
.btn-fight:hover{box-shadow:0 0 18px rgba(255,214,130,.5);transform:translateY(-1px)}
.btn-ghost{
  padding:7px 20px;border-radius:10px;cursor:pointer;font-family:inherit;font-size:12.5px;
  letter-spacing:2px;color:var(--muted);background:rgba(255,255,255,.05);
  border:1px solid rgba(255,255,255,.14);transition:.2s;
}
.btn-ghost:hover{color:var(--text);border-color:rgba(255,255,255,.3)}

/* ===== 战绩 ===== */
.log-zone{max-width:1200px;margin:0 auto;padding-bottom:20px}
.order-head{display:flex;gap:14px;align-items:baseline;margin-bottom:12px}
.order-head h3{font-size:15px;letter-spacing:3px;color:var(--gold)}
.order-head span{font-size:11.5px;color:var(--muted)}
.blog-list{display:flex;flex-direction:column;gap:8px}
.blog-item{
  display:flex;align-items:center;gap:14px;padding:10px 14px;border-radius:12px;
  background:rgba(255,255,255,.03);border:1px solid rgba(255,214,130,.1);
}
.blog-item .b-res{
  flex:none;width:36px;height:36px;border-radius:10px;
  display:flex;align-items:center;justify-content:center;
  font-size:15px;font-weight:800;
}
.blog-item.r-WIN .b-res{color:#8ce8b8;background:rgba(140,232,184,.12);border:1px solid rgba(140,232,184,.4)}
.blog-item.r-LOSE .b-res{color:#ff7a5c;background:rgba(255,122,92,.12);border:1px solid rgba(255,122,92,.4)}
.blog-item.r-FLEE .b-res{color:var(--muted);background:rgba(255,255,255,.05);border:1px solid rgba(255,255,255,.14)}
.b-main{flex:1;min-width:0}
.b-main b{display:block;font-size:13.5px;letter-spacing:1px}
.b-main span{font-size:11px;color:var(--muted)}
.b-exp{font-size:13px;font-weight:700;color:#8ce8b8;flex:none}
.b-exp.dim{color:var(--muted);font-weight:400}

/* ===== 竞技场 ===== */
.arena-head{max-width:1200px;margin:0 auto 14px;display:flex;justify-content:space-between;align-items:center}
.arena-head h2{
  font-size:22px;letter-spacing:4px;font-weight:800;
  background:linear-gradient(90deg,#fff,var(--gold));
  -webkit-background-clip:text;background-clip:text;color:transparent;
}
.btn-flee{
  padding:7px 16px;border-radius:10px;cursor:pointer;font-family:inherit;font-size:12px;
  letter-spacing:2px;color:var(--muted);background:rgba(255,255,255,.05);
  border:1px solid rgba(255,255,255,.14);transition:.2s;
}
.btn-flee:hover:not(:disabled){color:#ff9d7a;border-color:rgba(255,157,122,.4)}
.btn-flee:disabled{opacity:.45;cursor:not-allowed}

.arena{
  max-width:1200px;margin:0 auto 18px;position:relative;
  display:grid;grid-template-columns:1fr 110px 1fr;gap:0;align-items:stretch;
  padding:18px;border-radius:18px;
  background:var(--panel);border:1px solid var(--panel-line);box-shadow:var(--shadow);
  backdrop-filter:blur(12px);-webkit-backdrop-filter:blur(12px);
  min-height:300px;
}
.fighter{
  position:relative;padding:16px;border-radius:14px;text-align:center;
  background:rgba(255,255,255,.03);border:1px solid rgba(255,214,130,.12);
  display:flex;flex-direction:column;align-items:center;gap:8px;overflow:hidden;
}
.fighter.foe{border-color:rgba(255,122,92,.18)}
.f-avatar{
  width:78px;height:78px;border-radius:50%;
  display:flex;align-items:center;justify-content:center;
  font-size:36px;font-weight:800;position:relative;overflow:hidden;
}
.f-avatar.foe-avatar{font-size:40px}
.f-avatar .fallback{position:absolute;inset:0;display:flex;align-items:center;justify-content:center}
.f-avatar img{position:absolute;inset:0;width:100%;height:100%;object-fit:cover;object-position:center 18%;z-index:1}
.f-name{font-size:16px;letter-spacing:2px;color:var(--text)}
.f-sub{font-size:11.5px;color:var(--muted);letter-spacing:1px}
.f-chips{display:flex;gap:6px;flex-wrap:wrap;justify-content:center}

/* 攻击动画 */
@keyframes lungeL{0%{transform:none}40%{transform:translateX(42px) scale(1.04)}100%{transform:none}}
@keyframes lungeR{0%{transform:none}40%{transform:translateX(-42px) scale(1.04)}100%{transform:none}}
.fighter.lungeL{animation:lungeL .5s ease}
.fighter.lungeR{animation:lungeR .5s ease}
@keyframes glowGold{0%,100%{box-shadow:none}50%{box-shadow:0 0 34px rgba(255,224,138,.55),inset 0 0 24px rgba(255,224,138,.2)}}
@keyframes glowRed{0%,100%{box-shadow:none}50%{box-shadow:0 0 34px rgba(255,90,60,.55),inset 0 0 24px rgba(255,90,60,.2)}}
.fighter.glowGold{animation:glowGold .8s ease}
.fighter.glowRed{animation:glowRed .8s ease}
@keyframes dieFade{to{filter:grayscale(1) brightness(.55);transform:translateY(8px)}}
.fighter.dieFade{animation:dieFade .9s ease forwards}
@keyframes hurtShake{
  0%,100%{transform:none}
  15%{transform:translate(-9px,3px);filter:brightness(1.3) saturate(1.4)}
  35%{transform:translate(8px,-3px)}
  55%{transform:translate(-6px,2px)}
  75%{transform:translate(5px,-2px)}
}
.fighter.hurtFx{animation:hurtShake .5s ease}
@keyframes healGlow{0%,100%{box-shadow:none}50%{box-shadow:0 0 30px rgba(140,232,184,.6),inset 0 0 26px rgba(140,232,184,.25)}}
.fighter.healFx{animation:healGlow .9s ease}

/* 命中特效层 */
.fx-layer{position:absolute;inset:0;pointer-events:none;z-index:3}
@keyframes slashSweep{
  0%{opacity:0;transform:rotate(-42deg) scaleX(0)}
  35%{opacity:1;transform:rotate(-42deg) scaleX(1)}
  100%{opacity:0;transform:rotate(-42deg) scaleX(1.25)}
}
.slash-fx{
  position:absolute;top:50%;left:8%;width:84%;height:5px;border-radius:999px;
  background:linear-gradient(90deg,transparent,#fff,var(--gold),transparent);
  box-shadow:0 0 18px rgba(255,224,138,.8);
  animation:slashSweep .4s ease forwards;
}
@keyframes boom{
  0%{transform:scale(.4);opacity:.95}
  100%{transform:scale(2.4);opacity:0}
}
.orb-hit{
  position:absolute;top:42%;left:50%;width:56px;height:56px;margin:-28px;border-radius:50%;
  background:radial-gradient(circle,#fff 8%,#9fd8ff 40%,transparent 72%);
  box-shadow:0 0 30px rgba(159,216,255,.9);
  animation:boom .45s ease forwards;
}
/* 法球飞行 */
@keyframes orbFly{
  0%{left:16%;top:46%;transform:scale(.7);opacity:.85}
  55%{top:30%}
  100%{left:80%;top:46%;transform:scale(1.15);opacity:1}
}
.orb-fly{
  position:absolute;z-index:4;width:34px;height:34px;border-radius:50%;pointer-events:none;
  background:radial-gradient(circle,#fff 10%,#ffe08a 45%,rgba(255,157,122,.6) 75%,transparent);
  box-shadow:0 0 26px rgba(255,214,130,.95);
  animation:orbFly .42s ease-in forwards;
}

/* 飘字 */
@keyframes floatUp{
  0%{opacity:0;transform:translateY(10px) scale(.7)}
  18%{opacity:1;transform:translateY(0) scale(1.15)}
  100%{opacity:0;transform:translateY(-52px) scale(1)}
}
.float-dmg{
  position:absolute;left:50%;top:34%;margin-left:-40px;width:80px;
  font-size:20px;font-weight:800;letter-spacing:1px;white-space:nowrap;
  text-align:center;pointer-events:none;
  animation:floatUp 1s ease forwards;
  text-shadow:0 2px 8px rgba(0,0,0,.5);
}
.float-dmg.dmg{color:#ffd76a}
.float-dmg.crit{color:#ff5a3c;font-size:26px}
.float-dmg.hurt{color:#ff7a5c}
.float-dmg.heal{color:#8ce8b8}
.float-dmg.buff{color:#ffe08a}
.float-dmg.miss{color:#b3a684;font-size:15px}
.float-dmg.enrage{color:#ff5a3c;font-size:15px}

/* VS */
.vs-zone{display:flex;flex-direction:column;align-items:center;justify-content:center;gap:6px}
.vs-mark{
  font-size:30px;font-weight:900;letter-spacing:2px;font-style:italic;
  background:linear-gradient(90deg,#ff9d7a,var(--gold));
  -webkit-background-clip:text;background-clip:text;color:transparent;
  text-shadow:0 0 22px rgba(255,157,122,.35);
}
.vs-sub{font-size:10.5px;color:var(--muted);letter-spacing:3px}

/* 血条 */
.hp-bar{
  position:relative;width:100%;height:20px;border-radius:999px;overflow:hidden;
  background:rgba(0,0,0,.35);border:1px solid rgba(255,255,255,.12);
}
.hp-fill{height:100%;border-radius:999px;transition:width .45s cubic-bezier(.22,1,.36,1)}
.hp-fill.mine{background:linear-gradient(90deg,#2e8b57,#8ce8b8);box-shadow:0 0 12px rgba(140,232,184,.5)}
.hp-fill.foe-fill{background:linear-gradient(90deg,#b33a3a,#ff7a5c);box-shadow:0 0 12px rgba(255,122,92,.5)}
.hp-num{
  position:absolute;inset:0;display:flex;align-items:center;justify-content:center;
  font-size:10.5px;color:#fdf6e3;letter-spacing:1px;
}
.fighter.dead{filter:grayscale(1) brightness(.5)}

/* ===== 技能 / 丹药 ===== */
.action-zone{max-width:1200px;margin:0 auto 18px;display:flex;flex-direction:column;gap:12px}
.skill-row{display:grid;grid-template-columns:repeat(auto-fit,minmax(210px,1fr));gap:10px}
.skill-btn{
  position:relative;display:flex;align-items:center;gap:12px;padding:12px 14px;
  border-radius:14px;cursor:pointer;text-align:left;font-family:inherit;
  background:rgba(255,255,255,.04);border:1px solid rgba(255,214,130,.3);transition:.2s;
}
.skill-btn:hover:not(:disabled){background:rgba(255,224,138,.1);transform:translateY(-2px);box-shadow:0 8px 20px rgba(255,214,130,.15)}
.skill-btn:disabled{opacity:.5;cursor:not-allowed}
.skill-btn.weapon{border-color:rgba(255,157,122,.45)}
.skill-btn.on-cd{filter:saturate(.3)}
.s-glyph{font-size:24px;flex:none}
.s-body{flex:1;min-width:0}
.s-body b{display:block;font-size:13px;letter-spacing:1px;color:var(--text);white-space:nowrap;overflow:hidden;text-overflow:ellipsis}
.s-body i{display:block;margin-top:3px;font-size:10.5px;font-style:normal;color:var(--muted);letter-spacing:.5px}
.cd-mask{
  position:absolute;inset:0;border-radius:14px;display:flex;align-items:center;justify-content:center;
  font-size:22px;font-weight:900;color:var(--gold);background:rgba(10,8,4,.55);
}
.pill-row{display:flex;gap:10px;align-items:center;flex-wrap:wrap}
.pill-label{font-size:11.5px;color:var(--muted);letter-spacing:1px;flex:none}
.pill-btn{
  display:flex;align-items:center;gap:8px;padding:8px 12px;border-radius:12px;cursor:pointer;
  font-family:inherit;background:rgba(140,232,184,.06);border:1px solid rgba(140,232,184,.3);transition:.2s;
}
.pill-btn:hover:not(:disabled){background:rgba(140,232,184,.14);transform:translateY(-1px)}
.pill-btn:disabled{opacity:.5;cursor:not-allowed}
.pill-btn b{font-size:12px;color:#8ce8b8;letter-spacing:1px}
.pill-btn i{font-size:10px;font-style:normal;color:var(--muted)}

/* ===== 战斗日志 ===== */
.blog-live{
  max-width:1200px;margin:0 auto;padding:16px 18px;border-radius:16px;
  background:var(--panel);border:1px solid var(--panel-line);
}
.blog-live h3{font-size:14px;letter-spacing:3px;color:var(--gold);margin-bottom:10px}
.blog-scroll{max-height:200px;overflow-y:auto;display:flex;flex-direction:column;gap:6px;padding-right:6px;
  scrollbar-width:thin;scrollbar-color:rgba(255,214,130,.25) transparent}
.blog-scroll::-webkit-scrollbar{width:5px}
.blog-scroll::-webkit-scrollbar-thumb{background:rgba(255,214,130,.25);border-radius:3px}
.blog-scroll p{font-size:12px;line-height:1.7;color:rgba(253,246,227,.75);letter-spacing:.5px}
.blog-scroll p em{font-style:normal;color:rgba(255,214,130,.6)}
.blog-scroll p.hot{color:var(--gold)}

/* ===== 结算 ===== */
.result-mask{
  position:fixed;inset:0;z-index:30;display:flex;align-items:center;justify-content:center;
  background:rgba(8,6,2,.6);backdrop-filter:blur(6px);-webkit-backdrop-filter:blur(6px);
}
.result-panel{
  width:min(420px,92vw);padding:40px 30px 30px;border-radius:20px;text-align:center;
  background:var(--panel);border:1px solid var(--panel-line);box-shadow:var(--shadow);
}
.result-panel .r-icon{font-size:56px;filter:drop-shadow(0 0 20px rgba(255,214,130,.5))}
.result-panel h3{margin-top:12px;font-size:24px;letter-spacing:6px;
  background:linear-gradient(90deg,#fff,var(--gold));
  -webkit-background-clip:text;background-clip:text;color:transparent;}
.result-panel.r-LOSE h3{background:linear-gradient(90deg,#fff,#ff7a5c);-webkit-background-clip:text;background-clip:text}
.result-panel .r-line{margin-top:12px;font-size:13px;color:var(--text);letter-spacing:1px}
.result-panel .r-sub{margin-top:6px;font-size:11.5px;color:var(--muted)}
.r-btns{margin-top:20px;display:flex;gap:12px;justify-content:center}

.fade-enter-active,.fade-leave-active{transition:opacity .3s}
.fade-enter-from,.fade-leave-to{opacity:0}

/* ===== 响应式 ===== */
@media (max-width:860px){
  .arena{grid-template-columns:1fr;gap:12px}
  .vs-zone{flex-direction:row;gap:14px;padding:4px 0}
  .me-stats{margin-left:0;width:100%;justify-content:space-around}
}
</style>
