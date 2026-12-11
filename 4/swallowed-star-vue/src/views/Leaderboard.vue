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
      <button class="nav-item active">全服排行榜</button>
      <button class="nav-item" @click="goRealms">秘境首页</button>
      <button class="nav-item" @click="goQuests">任务接取</button>
      <button class="nav-item" @click="goShop">商店兑换</button>
      <button class="nav-item" @click="goAuction">拍卖行</button>
      <button class="nav-item" @click="goCultivation">修炼境界</button>
      <button class="nav-item" @click="goFriends">好友</button>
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

  <!-- ===== 主体（可滚动） ===== -->
  <main class="lb-shell">
    <!-- 题头 -->
    <section class="lb-hero">
      <div class="hero-deco">四 海 八 荒 · 同 榜 论 道</div>
      <h2>全服排行榜</h2>
      <p class="sub">
        战力 · 积分 · 境界 · 天骄 四榜同观 · 在册修士 <b>{{ stats.players || 0 }}</b> 位
        · 我的天骄名次 <b class="gold">第 {{ me ? me.talentRank : '—' }}</b>
      </p>
      <button class="btn-refresh" :disabled="loading" @click="load">
        <span :class="{ spin: loading }">↻</span> {{ loading ? '正在推演…' : '刷新榜单' }}
      </button>
    </section>

    <!-- 全站概览 -->
    <section class="stat-strip">
      <div class="stat-card">
        <span class="k">在册修士</span>
        <b>{{ stats.players || 0 }}</b>
        <span class="u">位</span>
      </div>
      <div class="stat-card">
        <span class="k">战力榜首</span>
        <b class="gold">{{ stats.topPower ? stats.topPower.nickname : '—' }}</b>
        <span class="u">✦ {{ fmt(stats.topPower && stats.topPower.value) }}</span>
      </div>
      <div class="stat-card">
        <span class="k">积分榜首</span>
        <b class="gold">{{ stats.topPoints ? stats.topPoints.nickname : '—' }}</b>
        <span class="u">✦ {{ fmt(stats.topPoints && stats.topPoints.value) }}</span>
      </div>
      <div class="stat-card">
        <span class="k">天骄之首</span>
        <b class="gold">{{ stats.topTalent ? stats.topTalent.nickname : '—' }}</b>
        <span class="u">{{ fmt(stats.topTalent && stats.topTalent.value) }} 分</span>
      </div>
    </section>

    <!-- 页签 -->
    <section class="tabs">
      <button
        v-for="t in TABS"
        :key="t.key"
        class="tab"
        :class="{ on: active === t.key }"
        @click="active = t.key"
      >
        <span class="tab-ico">{{ t.icon }}</span>
        <span class="tab-txt">
          <b>{{ t.label }}</b>
          <em>{{ t.short }}</em>
        </span>
        <span v-if="me" class="tab-rank">第 {{ me[t.rankKey] }}</span>
      </button>
    </section>

    <!-- 我的名次 -->
    <section v-if="me" class="me-card">
      <div class="me-who">
        <UserAvatar class="me-av" :avatar="me.avatar" :name="me.nickname || me.username" />
        <div class="me-txt">
          <div class="me-name">
            {{ me.nickname }}
            <span class="tag-mine">我</span>
            <span class="realm-chip">{{ me.realmName }}</span>
            <span class="tier-chip" :class="'tier-' + me.talentTierKey">{{ me.talentTier }}</span>
          </div>
          <div class="me-sub">
            战力 <b>{{ fmt(me.combatPower) }}</b>
            · 累计积分 <b>{{ fmt(me.earned) }}</b>
            · 可用 <b class="gold">✦ {{ fmt(me.available) }}</b>
            · 天骄分 <b>{{ fmt(me.talentScore) }}</b>
          </div>
        </div>
      </div>
      <div class="me-metrics">
        <div class="mm" :class="{ on: active === 'power' }">
          <span>战力</span><b>{{ fmt(me.combatPower) }}</b><i>第 {{ me.powerRank }}</i>
        </div>
        <div class="mm" :class="{ on: active === 'points' }">
          <span>积分</span><b>{{ fmt(me.earned) }}</b><i>第 {{ me.pointsRank }}</i>
        </div>
        <div class="mm" :class="{ on: active === 'realm' }">
          <span>境界</span><b>{{ me.realmName }}</b><i>第 {{ me.realmRank }}</i>
        </div>
        <div class="mm" :class="{ on: active === 'talent' }">
          <span>天骄</span><b>{{ fmt(me.talentScore) }}</b><i>第 {{ me.talentRank }}</i>
        </div>
      </div>
    </section>

    <!-- 榜单主体 -->
    <section class="board">
      <div class="board-head">
        <div>
          <h3>{{ activeTab.label }}</h3>
          <p class="board-desc">{{ activeTab.desc }}</p>
        </div>
        <span class="board-count">共 {{ totalPlayers }} 位修士 · 展示前 {{ rows.length }} 名</span>
      </div>

      <div v-if="loading" class="empty-box">正在翻阅大荒名录…</div>
      <div v-else-if="!rows.length" class="empty-box">榜上暂无人登名，待修士崭露头角。</div>
      <div v-else class="board-list">
        <article
          v-for="r in rows"
          :key="r.username"
          class="lb-row"
          :class="[rankClass(r.rank), { mine: isMe(r) }]"
        >
          <div class="rank-badge">
            <span v-if="r.rank === 1">魁</span>
            <span v-else-if="r.rank === 2">亚</span>
            <span v-else-if="r.rank === 3">季</span>
            <span v-else>{{ r.rank }}</span>
          </div>

          <div class="who">
            <UserAvatar class="who-av" :avatar="r.avatar" :name="r.nickname || r.username" />
            <div class="who-txt">
              <div class="who-line">
                <b>{{ r.nickname }}</b>
                <span v-if="isMe(r)" class="tag-mine">我</span>
                <span class="realm-chip">{{ r.realmName }}</span>
                <span v-if="active === 'talent'" class="tier-chip" :class="'tier-' + r.talentTierKey">{{ r.talentTier }}</span>
              </div>
              <div class="who-sub">
                <template v-if="active === 'power'">
                  <span>境界基础 {{ r.basePower }}</span>
                  <span v-if="r.weaponPower">· {{ r.weaponName }} +{{ r.weaponPower }}</span>
                  <span v-if="r.buffPower">· 丹药 +{{ r.buffPower }}</span>
                  <span>· {{ r.realmName }}</span>
                </template>
                <template v-else-if="active === 'points'">
                  <span>可用 ✦ {{ fmt(r.available) }}</span>
                  <span>· 已耗 {{ fmt(r.spent) }}</span>
                  <span>· 任务 {{ r.questDone }} 件 / 秘境 {{ r.realmDone }} 处</span>
                </template>
                <template v-else-if="active === 'realm'">
                  <span>累计修为 {{ fmt(r.totalExp) }}</span>
                  <span>· 渡劫 {{ r.breakthroughCount }} 成 {{ r.failCount }} 败</span>
                </template>
                <template v-else>
                  <span>战力 {{ fmt(r.combatPower) }}</span>
                  <span>· 积分 {{ fmt(r.earned) }}</span>
                  <span>· 任务 {{ r.questDone }} / 秘境 {{ r.realmDone }} / 胜场 {{ r.battleWins }}</span>
                </template>
              </div>
            </div>
          </div>

          <div class="metric">
            <b>{{ active === 'realm' ? r.realmName : fmt(METRIC[active].value(r)) }}</b>
            <span class="u">{{ active === 'realm' ? '第 ' + (r.realmIndex + 1) + ' 境' : METRIC[active].label }}</span>
          </div>

          <div class="bar"><span :style="{ width: r.barPct + '%' }"></span></div>
        </article>
      </div>
    </section>

    <!-- 天骄榜第二栏：人物志 NPC 实力榜 -->
    <section v-if="active === 'talent'" class="char-zone">
      <div class="board-head">
        <div>
          <h3>人物志 · 大荒天骄</h3>
          <p class="board-desc">上古诸强的实力榜（人物志实力评分），与修士天骄同屏对照</p>
        </div>
        <button class="btn-more" @click="goCharacters">查看人物志 →</button>
      </div>
      <div v-if="!characters.length" class="empty-box">人物志暂未收录。</div>
      <div v-else class="char-grid">
        <article v-for="(c, i) in characters" :key="c.id" class="char-card" :class="'cr-' + (i + 1)">
          <div class="char-rank">{{ i + 1 }}</div>
          <img v-if="c.avatar" class="char-av img" :src="c.avatar" :alt="c.name" />
          <span v-else class="char-av">{{ c.glyph || '❖' }}</span>
          <div class="char-body">
            <div class="char-name">
              <b>{{ c.name }}</b>
              <span class="char-grade">{{ c.grade }}</span>
            </div>
            <div class="char-title">{{ c.title || '大荒修士' }}</div>
            <div class="char-meta">{{ c.realm }} · {{ c.faction }}</div>
          </div>
          <div class="char-score">
            <b>{{ c.rankScore }}</b>
            <span>实力</span>
          </div>
        </article>
      </div>
    </section>

    <!-- 口径说明 -->
    <section class="lb-note">
      <div class="note-item"><b>战力</b>境界基础（(境序+1)×100）+ 装备武器 + 生效丹药，与「我的主页 · 战力」同口径。</div>
      <div class="note-item"><b>积分</b>按历史累计获得排名（任务+秘境+签到+日常任务），兑换消耗不影响名次，行内另示可用。</div>
      <div class="note-item"><b>境界</b>境界高者居上；同境比历史累计修为，再比渡劫成功次数。</div>
      <div class="note-item"><b>天骄</b>战力 + 积分 + 境界×300 + 任务×80 + 秘境×120 + 斗法胜场×60，综合评定段位。</div>
    </section>
  </main>
</template>

<script setup>
import UserAvatar from '../components/UserAvatar.vue'
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { getSession, fetchMe, logout } from '../composables/useAuth.js'
import { useToast } from '../composables/useToast.js'
import { overviewApi } from '../api/leaderboard.js'

const router = useRouter()
const { show } = useToast()

/* ===== 用户会话 ===== */
const session = getSession()
const nickname = ref((session && (session.nickname || session.username)) || '无名修士')
const avatarChar = ref((nickname.value || '荒')[0])
const selfAvatar = ref((session && session.avatar) || '')
const clock = ref('')
let timer = null

/* ===== 页签 ===== */
const TABS = [
  {
    key: 'power', label: '战力榜', short: '斗战之力', icon: '⚔',
    rankKey: 'powerRank', desc: '总战力 = 境界基础 + 装备武器 + 生效丹药，见真章于拳脚之间'
  },
  {
    key: 'points', label: '积分榜', short: '悬赏所得', icon: '✦',
    rankKey: 'pointsRank', desc: '按历史累计获得积分排名，兑换消耗不减名次'
  },
  {
    key: 'realm', label: '境界榜', short: '修行高低', icon: '☯',
    rankKey: 'realmRank', desc: '境界高者居上；同境比累计修为，再比渡劫次数'
  },
  {
    key: 'talent', label: '天骄榜', short: '综合评定', icon: '❖',
    rankKey: 'talentRank', desc: '战力 · 积分 · 境界 · 任务 · 秘境 · 斗法 六维加权，评定大荒天骄'
  }
]

/** 各榜的核心指标（决定大字数值与实力条长度） */
const METRIC = {
  power: { label: '战力', value: (r) => r.combatPower, bar: (r) => r.combatPower },
  points: { label: '累计积分', value: (r) => r.earned, bar: (r) => r.earned },
  realm: { label: '境界', value: (r) => r.realmName, bar: (r) => r.totalExp },
  talent: { label: '天骄分', value: (r) => r.talentScore, bar: (r) => r.talentScore }
}

/* ===== 状态 ===== */
const loading = ref(true)
const active = ref('power')
const data = ref({
  power: [], points: [], realm: [], talent: [],
  characters: [], me: null, stats: {}
})
const myPoints = ref(0)

const activeTab = computed(() => TABS.find((t) => t.key === active.value) || TABS[0])
const me = computed(() => data.value.me)
const stats = computed(() => data.value.stats || {})
const characters = computed(() => data.value.characters || [])
const totalPlayers = computed(() => (me.value && me.value.totalPlayers) || (stats.value.players || 0))

/** 当前页签的榜单行（附带实力条百分比，按榜首归一） */
const rows = computed(() => {
  const list = data.value[active.value] || []
  const bar = METRIC[active.value].bar
  const max = Math.max(1, ...list.map((r) => Number(bar(r)) || 0))
  return list.map((r) => ({
    ...r,
    barPct: Math.max(3, Math.min(100, Math.round((Number(bar(r)) || 0) * 100 / max)))
  }))
})

/* ===== 工具 ===== */
function fmt(n) {
  return Number(n || 0).toLocaleString('zh-CN')
}
function isMe(r) {
  return !!(me.value && r.username === me.value.username)
}
function rankClass(n) {
  return n <= 3 ? 'rank-top' + n : ''
}

function tick() {
  const d = new Date()
  const p = (n) => String(n).padStart(2, '0')
  clock.value = `${d.getFullYear()}.${p(d.getMonth() + 1)}.${p(d.getDate())} ${p(d.getHours())}:${p(d.getMinutes())}:${p(d.getSeconds())}`
}

/* ===== 数据加载 ===== */
async function load() {
  loading.value = true
  try {
    const res = await overviewApi(50)
    const d = res.data || {}
    data.value = {
      power: d.power || [],
      points: d.points || [],
      realm: d.realm || [],
      talent: d.talent || [],
      characters: d.characters || [],
      me: d.me || null,
      stats: d.stats || {}
    }
    if (d.me) myPoints.value = d.me.available || 0
  } catch (e) {
    show(e.message || '榜单加载失败，请稍后再试', 'err')
  } finally {
    loading.value = false
  }
}

onMounted(async () => {
  tick()
  timer = setInterval(tick, 1000)
  const who = await fetchMe()
  if (!who) {
    logout()
    router.push('/login')
    return
  }
  nickname.value = who.nickname || who.username || nickname.value
  avatarChar.value = (nickname.value || '荒')[0]
  selfAvatar.value = who.avatar || ''
  await load()
})
onBeforeUnmount(() => clearInterval(timer))

/* ===== 导航 ===== */
const goHome = () => router.push('/home')
const goCharacters = () => router.push('/characters')
const goRealms = () => router.push('/realms')
const goQuests = () => router.push('/quests')
const goShop = () => router.push('/shop')
const goAuction = () => router.push('/auction')
const goCultivation = () => router.push('/cultivation')
const goFriends = () => router.push('/friends')
const goBattle = () => router.push('/battle')
const goDaily = () => router.push('/daily')
const goProfile = () => router.push('/profile')
const goLogout = () => { logout(); router.push('/login') }
</script>

<style scoped>
.lb-shell{
  position:fixed;inset:0;z-index:2;
  overflow-y:auto;overflow-x:hidden;
  padding:100px 18px 60px;
  scrollbar-width:thin;scrollbar-color:rgba(255,214,130,.25) transparent;
}
.lb-shell::-webkit-scrollbar{width:6px}
.lb-shell::-webkit-scrollbar-thumb{background:rgba(255,214,130,.25);border-radius:3px}
.topnav .spacer{flex:1}

/* ===== 题头 ===== */
.lb-hero{position:relative;text-align:center;max-width:920px;margin:2vh auto 26px;animation:rise .7s cubic-bezier(.2,.8,.2,1) both}
/* 背景图顶部偏亮（神树/天光），题头文字需要一层暗晕保证可读 */
.lb-hero::before{
  content:'';position:absolute;inset:-34px -40px;z-index:0;pointer-events:none;
  background:radial-gradient(58% 68% at 50% 46%,rgba(8,6,3,.72),rgba(8,6,3,.34) 58%,transparent 78%);
}
.lb-hero > *{position:relative;z-index:1}
.lb-hero .hero-deco{font-size:12px;letter-spacing:10px;color:var(--cyan);opacity:.85;margin-bottom:12px;text-shadow:0 1px 10px rgba(6,4,2,.9)}
.lb-hero h2{
  font-size:34px;letter-spacing:7px;font-weight:800;
  background:linear-gradient(90deg,var(--grad-start),var(--gold));
  -webkit-background-clip:text;background-clip:text;color:transparent;
  filter:drop-shadow(0 2px 14px rgba(8,6,3,.95)) drop-shadow(0 0 26px rgba(255,224,138,.28));
}
.lb-hero .sub{margin-top:12px;color:var(--muted);font-size:13px;letter-spacing:1px;line-height:1.9;text-shadow:0 1px 10px rgba(6,4,2,.95)}
.lb-hero .sub b{color:var(--cyan)}
.lb-hero .sub b.gold{color:var(--gold)}
.btn-refresh{
  margin-top:16px;cursor:pointer;font-family:inherit;font-size:12px;letter-spacing:1px;
  color:var(--gold);background:rgba(255,214,130,.08);
  border:1px solid rgba(255,214,130,.28);border-radius:999px;padding:7px 16px;
  transition:.22s;
}
.btn-refresh:hover:not(:disabled){background:rgba(255,214,130,.16);border-color:rgba(255,214,130,.5)}
.btn-refresh:disabled{opacity:.6;cursor:default}
.btn-refresh .spin{display:inline-block;animation:spin 1s linear infinite}
@keyframes spin{to{transform:rotate(360deg)}}
@keyframes rise{from{opacity:0;transform:translateY(26px) scale(.98)}to{opacity:1;transform:none}}

/* ===== 全站概览 ===== */
.stat-strip{
  display:grid;grid-template-columns:repeat(4,minmax(0,1fr));gap:14px;
  max-width:1180px;margin:0 auto 22px;
}
.stat-card{
  display:flex;flex-direction:column;gap:6px;
  padding:16px 18px;border-radius:14px;
  background:linear-gradient(160deg,rgba(48,36,16,.88),rgba(20,16,9,.76));
  border:1px solid var(--panel-line);
  box-shadow:0 12px 28px rgba(8,6,3,.32);
}
.stat-card .k{font-size:11px;letter-spacing:2px;color:var(--muted)}
.stat-card b{font-size:20px;color:var(--text);letter-spacing:1px;line-height:1.2}
.stat-card b.gold{color:var(--gold)}
.stat-card .u{font-size:11px;color:var(--cyan);letter-spacing:1px}

/* ===== 页签 ===== */
.tabs{
  display:flex;gap:10px;max-width:1180px;margin:0 auto 18px;flex-wrap:wrap;
}
.tab{
  flex:1 1 200px;display:flex;align-items:center;gap:10px;
  cursor:pointer;font-family:inherit;text-align:left;
  padding:12px 16px;border-radius:14px;
  background:var(--panel);border:1px solid rgba(255,214,130,.14);
  color:var(--muted);transition:.22s;
}
.tab:hover{border-color:rgba(255,214,130,.32);color:var(--text)}
.tab.on{
  color:var(--text);
  background:linear-gradient(150deg,rgba(255,214,130,.16),rgba(26,21,12,.62));
  border-color:rgba(255,214,130,.5);
  box-shadow:0 10px 26px rgba(10,6,0,.45),inset 0 0 0 1px rgba(255,224,138,.1);
}
.tab-ico{font-size:18px;color:var(--gold);opacity:.9}
.tab-txt{display:flex;flex-direction:column;gap:2px;min-width:0}
.tab-txt b{font-size:14px;letter-spacing:2px;color:inherit}
.tab-txt em{font-size:10px;font-style:normal;letter-spacing:1px;color:var(--muted)}
.tab-rank{
  margin-left:auto;font-size:11px;letter-spacing:1px;color:var(--cyan);
  background:rgba(140,232,184,.1);border:1px solid rgba(140,232,184,.24);
  border-radius:999px;padding:3px 9px;white-space:nowrap;
}

/* ===== 我的名次 ===== */
.me-card{
  max-width:1180px;margin:0 auto 20px;
  display:flex;align-items:center;gap:22px;flex-wrap:wrap;
  padding:18px 22px;border-radius:18px;
  background:linear-gradient(120deg,rgba(255,214,130,.1),rgba(26,21,12,.55) 45%,rgba(26,21,12,.4));
  border:1px solid rgba(255,214,130,.3);
  box-shadow:0 18px 40px rgba(10,6,0,.4);
}
.me-who{display:flex;align-items:center;gap:14px;min-width:0}
.me-av{
  width:46px;height:46px;border-radius:50%;display:grid;place-items:center;
  font-size:18px;font-weight:700;color:#1a1305;
  background:linear-gradient(145deg,var(--gold),var(--gold-2));
  box-shadow:0 0 0 1px rgba(255,224,138,.4),0 8px 20px rgba(224,168,60,.28);
}
.me-txt{min-width:0}
.me-name{font-size:15px;font-weight:700;color:var(--text);display:flex;align-items:center;gap:8px;flex-wrap:wrap}
.me-sub{margin-top:6px;font-size:12px;color:var(--muted);letter-spacing:.5px}
.me-sub b{color:var(--text)}
.me-sub b.gold{color:var(--gold)}
.me-metrics{margin-left:auto;display:flex;gap:10px;flex-wrap:wrap}
.mm{
  min-width:96px;padding:9px 13px;border-radius:12px;text-align:center;
  background:rgba(255,255,255,.03);border:1px solid rgba(255,214,130,.14);
}
.mm.on{border-color:rgba(255,214,130,.5);background:rgba(255,214,130,.1)}
.mm span{display:block;font-size:10px;letter-spacing:2px;color:var(--muted)}
.mm b{display:block;margin:3px 0 2px;font-size:15px;color:var(--gold)}
.mm i{font-style:normal;font-size:10px;color:var(--cyan)}

/* ===== 榜单 ===== */
.board{max-width:1180px;margin:0 auto}
.board-head{
  display:flex;align-items:flex-end;justify-content:space-between;gap:16px;
  margin:6px 4px 12px;flex-wrap:wrap;
}
.board-head h3{
  font-size:17px;letter-spacing:3px;color:var(--gold);font-weight:700;
  padding-left:12px;border-left:3px solid var(--gold-2);
}
.board-desc{margin-top:6px;font-size:12px;color:var(--muted);letter-spacing:.5px}
.board-count{font-size:11px;color:var(--muted);letter-spacing:1px}

.board-list{display:flex;flex-direction:column;gap:8px}
.lb-row{
  position:relative;display:grid;grid-template-columns:52px minmax(0,1fr) auto;
  align-items:center;gap:14px;
  padding:13px 18px 17px;border-radius:14px;overflow:hidden;
  background:linear-gradient(100deg,rgba(32,25,14,.72),rgba(20,16,9,.62));
  border:1px solid rgba(255,214,130,.1);
  transition:.2s;
}
.lb-row:hover{border-color:rgba(255,214,130,.28);transform:translateY(-1px)}
.lb-row.mine{
  border-color:rgba(140,232,184,.42);
  background:linear-gradient(100deg,rgba(140,232,184,.1),rgba(26,21,12,.55));
}
.lb-row.rank-top1{border-color:rgba(255,224,138,.55);background:linear-gradient(100deg,rgba(255,214,130,.18),rgba(40,30,13,.6))}
.lb-row.rank-top2{border-color:rgba(214,224,240,.35)}
.lb-row.rank-top3{border-color:rgba(217,154,108,.4)}

.rank-badge{
  width:40px;height:40px;border-radius:11px;display:grid;place-items:center;
  font-size:14px;font-weight:800;letter-spacing:0;
  color:var(--muted);background:rgba(255,255,255,.04);
  border:1px solid rgba(255,214,130,.16);
}
.rank-top1 .rank-badge{
  color:#1a1305;font-size:15px;
  background:linear-gradient(145deg,#ffe08a,#e0a83c);
  box-shadow:0 0 18px rgba(255,214,130,.45);
}
.rank-top2 .rank-badge{color:#12161f;background:linear-gradient(145deg,#eef2fb,#a8b6cc)}
.rank-top3 .rank-badge{color:#1d1108;background:linear-gradient(145deg,#e8b48a,#b8774a)}

.who{display:flex;align-items:center;gap:12px;min-width:0}
.who-av{
  width:36px;height:36px;border-radius:50%;flex:0 0 auto;
  display:grid;place-items:center;font-size:15px;font-weight:700;
  color:var(--gold);background:rgba(255,214,130,.1);
  border:1px solid rgba(255,214,130,.24);
}
.lb-row.mine .who-av{color:var(--cyan);background:rgba(140,232,184,.12);border-color:rgba(140,232,184,.3)}
.who-txt{min-width:0}
.who-line{display:flex;align-items:center;gap:8px;flex-wrap:wrap}
.who-line b{font-size:14px;color:var(--text);letter-spacing:.5px}
.who-sub{margin-top:4px;font-size:11px;color:var(--muted);letter-spacing:.3px;display:flex;gap:6px;flex-wrap:wrap}
.who-sub span{white-space:nowrap}

.tag-mine{
  font-size:10px;letter-spacing:1px;color:#1a1305;font-weight:700;
  background:linear-gradient(145deg,#8ce8b8,#4fbf8c);
  border-radius:999px;padding:1px 7px;
}
.realm-chip{
  font-size:10px;letter-spacing:1px;color:var(--gold);
  border:1px solid rgba(255,214,130,.28);border-radius:999px;padding:1px 8px;
}
.tier-chip{font-size:10px;letter-spacing:1px;border-radius:999px;padding:1px 8px;border:1px solid transparent}
.tier-peerless{color:#ffe9b0;background:rgba(255,214,130,.16);border-color:rgba(255,214,130,.45)}
.tier-legend{color:#d9c4ff;background:rgba(190,160,255,.14);border-color:rgba(190,160,255,.36)}
.tier-local{color:#8ce8b8;background:rgba(140,232,184,.12);border-color:rgba(140,232,184,.3)}
.tier-rising{color:#9fd8ff;background:rgba(159,216,255,.12);border-color:rgba(159,216,255,.28)}
.tier-novice{color:var(--muted);background:rgba(255,255,255,.04);border-color:rgba(255,255,255,.1)}

.metric{text-align:right;white-space:nowrap}
.metric b{display:block;font-size:17px;color:var(--gold);letter-spacing:.5px;font-variant-numeric:tabular-nums}
.lb-row.mine .metric b{color:var(--cyan)}
.metric .u{font-size:10px;color:var(--muted);letter-spacing:1px}

.bar{position:absolute;left:0;right:0;bottom:0;height:3px;background:rgba(255,255,255,.04)}
.bar span{
  display:block;height:100%;
  background:linear-gradient(90deg,rgba(224,168,60,.35),rgba(255,224,138,.85));
  box-shadow:0 0 12px rgba(255,214,130,.35);
  transition:width .6s cubic-bezier(.2,.8,.2,1);
}
.lb-row.mine .bar span{background:linear-gradient(90deg,rgba(79,191,140,.4),rgba(140,232,184,.9));box-shadow:0 0 12px rgba(140,232,184,.4)}

.empty-box{
  max-width:1180px;margin:0 auto;padding:46px 20px;text-align:center;
  color:var(--muted);font-size:13px;letter-spacing:1px;
  border:1px dashed rgba(255,214,130,.2);border-radius:16px;
  background:rgba(26,21,12,.35);
}

/* ===== 人物志天骄（天骄页签第二栏） ===== */
.char-zone{max-width:1180px;margin:30px auto 0}
.btn-more{
  cursor:pointer;font-family:inherit;font-size:12px;letter-spacing:1px;
  color:var(--muted);background:transparent;border:1px solid rgba(255,214,130,.2);
  border-radius:999px;padding:6px 14px;transition:.2s;
}
.btn-more:hover{color:var(--gold);border-color:rgba(255,214,130,.45)}
.char-grid{display:grid;grid-template-columns:repeat(auto-fill,minmax(300px,1fr));gap:10px}
.char-card{
  position:relative;display:flex;align-items:center;gap:12px;
  padding:12px 14px;border-radius:14px;
  background:linear-gradient(100deg,rgba(30,24,14,.82),rgba(18,14,9,.72));
  border:1px solid rgba(255,214,130,.12);
  box-shadow:0 10px 24px rgba(8,6,3,.35);
}
.char-card.cr-1{border-color:rgba(255,224,138,.45);background:linear-gradient(100deg,rgba(58,44,18,.9),rgba(26,20,11,.8))}
.char-card.cr-2{border-color:rgba(214,224,240,.28)}
.char-card.cr-3{border-color:rgba(217,154,108,.32)}
.char-rank{
  position:absolute;top:8px;left:10px;font-size:10px;color:var(--muted);
  letter-spacing:0;opacity:.7;
}
.char-av{
  width:44px;height:44px;border-radius:10px;flex:0 0 auto;object-fit:cover;
  display:grid;place-items:center;font-size:20px;
  background:rgba(255,214,130,.08);border:1px solid rgba(255,214,130,.2);
}
.char-av.img{display:block}
.char-body{min-width:0;flex:1}
.char-name{display:flex;align-items:center;gap:6px;flex-wrap:wrap}
.char-name b{font-size:13px;color:var(--text);letter-spacing:.5px}
.char-grade{font-size:10px;color:var(--gold);border:1px solid rgba(255,214,130,.26);border-radius:999px;padding:0 6px}
.char-title{margin-top:3px;font-size:11px;color:var(--cyan);opacity:.85;overflow:hidden;text-overflow:ellipsis;white-space:nowrap}
.char-meta{margin-top:2px;font-size:10px;color:var(--muted);overflow:hidden;text-overflow:ellipsis;white-space:nowrap}
.char-score{text-align:right;white-space:nowrap}
.char-score b{display:block;font-size:16px;color:var(--gold);font-variant-numeric:tabular-nums}
.char-score span{font-size:10px;color:var(--muted);letter-spacing:1px}

/* ===== 口径说明 ===== */
.lb-note{
  max-width:1180px;margin:30px auto 10px;padding:16px 20px;border-radius:14px;
  background:rgba(26,21,12,.4);border:1px dashed rgba(255,214,130,.16);
  display:grid;gap:8px;
}
.note-item{font-size:11.5px;color:var(--muted);letter-spacing:.4px;line-height:1.7}
.note-item b{color:var(--gold);margin-right:8px;letter-spacing:1px}

/* ===== 响应式 ===== */
@media(max-width:1080px){
  .stat-strip{grid-template-columns:repeat(2,minmax(0,1fr))}
  .me-metrics{margin-left:0;width:100%}
}
@media(max-width:760px){
  .lb-shell{padding:92px 12px 50px}
  .lb-hero h2{font-size:25px;letter-spacing:4px}
  .lb-row{grid-template-columns:44px minmax(0,1fr);row-gap:8px}
  .metric{grid-column:2;text-align:left;display:flex;align-items:baseline;gap:8px}
  .metric b{font-size:16px}
  .who-sub span{white-space:normal}
}
@media(max-width:1280px){
  .topnav .clock{display:none}
  .nav-item{padding:8px 9px;font-size:12px;letter-spacing:0}
}
@media(max-width:1180px){
  .nav-menu{gap:2px;margin-left:2px}
}
</style>
