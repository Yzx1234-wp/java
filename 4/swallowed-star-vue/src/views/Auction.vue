<template>
  <!-- ===== 顶部导航栏（复用全局 topnav 样式） ===== -->
  <nav class="topnav">
    <a class="logo" href="#" @click.prevent="goHome">
      <span class="mark">
        <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="#ffe08a" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round">
          <path d="M8 21h8M12 17v4M6 3h12l-1.5 6a4.5 4.5 0 0 1-9 0z"/><path d="M17.5 9 19 3M6.5 9 5 3"/>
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
      <button class="nav-item active">拍卖行</button>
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
      <span class="points-chip" title="可用积分 · 点此查看我的主页" @click="router.push('/profile')">✦ {{ wallet.available }}</span>
      <button class="btn-exit" @click="goLogout">
        <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
          <path d="M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4"/><path d="M16 17l5-5-5-5"/><path d="M21 12H9"/>
        </svg>
        退出
      </button>
    </div>
  </nav>

  <!-- ===== 拍卖行主体（可滚动） ===== -->
  <main class="au-shell">
    <!-- 首屏：题头 + 规则 -->
    <section class="au-hero">
      <div class="hero-deco">万 宝 拍 卖 行</div>
      <h2>万宝拍卖行</h2>
      <p class="sub">一槌定音 · 价高者得 · 出价即冻结积分，被反超自动退回 · 截拍自动结算，拍得宝物直入背包</p>
      <div class="rule-row">
        <span class="rule-chip">⏳ 倒计时截拍</span>
        <span class="rule-chip">✦ 加价幅度 {{ minStep }} 起</span>
        <span class="rule-chip">❄ 出价冻结积分</span>
        <span class="rule-chip">⚔ 一槌定音</span>
      </div>
    </section>

    <!-- 钱包 -->
    <section class="wallet-zone">
      <div class="wallet-card">
        <span class="w-label">可用积分</span>
        <b>{{ wallet.available }}</b>
        <span class="w-sub">累计获得 {{ wallet.earned }} · 已消耗 {{ wallet.spent }}</span>
      </div>
      <div class="stat-zone">
        <div class="stat-card frost">
          <b>{{ wallet.frozen }}</b>
          <span>竞拍冻结积分</span>
        </div>
        <div class="stat-card">
          <b>{{ wallet.bidding }}</b>
          <span>竞拍中场数</span>
        </div>
        <div class="stat-card jade">
          <b>{{ wallet.wonCount }}</b>
          <span>历史拍得件数</span>
        </div>
      </div>
    </section>

    <!-- 筛选区 -->
    <section class="filter-zone">
      <div class="filter-row">
        <span class="label">状态</span>
        <button
          v-for="s in statuses"
          :key="s.key"
          class="filter-chip"
          :class="{ active: activeStatus === s.key }"
          @click="activeStatus = s.key"
        >{{ s.label }}</button>

        <span class="filter-spacer"></span>
        <span class="label">排序</span>
        <button
          v-for="s in sorts"
          :key="s.key"
          class="filter-chip"
          :class="{ active: sortBy === s.key }"
          @click="sortBy = s.key"
        >{{ s.label }}</button>
      </div>
    </section>

    <!-- 列表头 -->
    <div class="result-head">
      <h3>拍卖专场 · 共 <b>{{ list.length }}</b> 件拍品</h3>
      <span>{{ loading ? '正在开槌清点…' : '数据来源 · 后端万宝阁' }}</span>
    </div>

    <!-- 拍品卡片 -->
    <div v-if="list.length" class="au-grid">
      <article
        v-for="(lot, i) in list"
        :key="lot.id"
        class="au-card"
        :class="{ done: lot.status !== 'ACTIVE' }"
        :style="{ animationDelay: (i * 0.04) + 's' }"
        @click="openLot(lot)"
      >
        <span class="grade-badge" :style="badgeStyle(lot)">{{ lot.grade }}</span>
        <span v-if="lot.status === 'ACTIVE'" class="countdown" :class="{ hot: remaining(lot) <= 1800 }">
          {{ fmtCountdown(lot) }}
        </span>
        <span v-else-if="lot.status === 'SETTLED'" class="state-tag settled">已成交</span>
        <span v-else class="state-tag failed">流拍</span>

        <div v-if="coverSrc(lot)" class="au-cover">
          <img :src="coverSrc(lot)" :alt="lot.itemName + '拍品图'" loading="lazy" @error="$event.target.parentElement.classList.add('cover-failed')">
        </div>

        <div class="au-top">
          <div class="au-title">
            <h4>{{ lot.itemName }}</h4>
            <span class="cat" :style="catStyle(lot)">{{ lot.category }}</span>
          </div>
        </div>

        <p class="desc">{{ lot.desc }}</p>

        <div class="au-meta">
          <span>出价 <b>{{ lot.bidCount }}</b> 人次</span>
          <span v-if="lot.topNickname">领先 · <b>{{ lot.topNickname }}</b></span>
          <span v-if="lot.myBid != null" class="mine-tag" :class="{ lead: lot.ilead }">
            {{ lot.ilead ? '⚔ 我在领先' : '❄ 我被反超' }}（{{ lot.myBid }}）
          </span>
        </div>

        <div class="card-foot">
          <div class="price" :style="priceStyle(lot)">
            ✦ {{ lot.status === 'SETTLED' ? lot.settlePrice : (lot.currentPrice ?? lot.startPrice) }}<i>{{ lot.status === 'ACTIVE' ? (lot.currentPrice != null ? '当前价' : '起拍') : '成交价' }}</i>
          </div>
          <button
            v-if="lot.status === 'ACTIVE'"
            class="btn-bid"
            :class="{ disabled: !bidable(lot) }"
            :disabled="!bidable(lot)"
            @click.stop="openBid(lot)"
          >{{ bidable(lot) ? '出 价' : '积分不足' }}</button>
          <button v-else class="btn-bid ghost" @click.stop="openLot(lot)">看详情</button>
        </div>
      </article>
    </div>

    <div v-else-if="loading" class="empty-box">
      <span class="big">✧</span>
      正在开槌清点…
    </div>

    <div v-else-if="loadError" class="empty-box">
      <span class="big">⚠</span>
      {{ loadError }}
      <div class="retry-row">
        <button class="filter-chip active" @click="reload">重新加载</button>
      </div>
    </div>

    <div v-else class="empty-box">
      <span class="big">❋</span>
      当前没有符合条件的拍品，去后台「拍卖管理」上一件吧
    </div>

    <!-- 我的竞拍 -->
    <section class="order-zone">
      <div class="order-head">
        <h3>✦ 我的竞拍</h3>
        <span v-if="mine.bids && mine.bids.length">
          共 {{ mine.bids.length }} 笔出价 · 冻结中 {{ mine.frozen }} 积分 · 领先 {{ leadingCount }} 场
        </span>
        <span v-else>尚无出价记录</span>
      </div>

      <div v-if="mine.bids && mine.bids.length" class="order-list">
        <div v-for="b in mine.bids" :key="b.id" class="order-item">
          <span class="o-icon">🔨</span>
          <div class="o-main">
            <b>{{ b.lotName }}</b>
            <span class="o-sub">{{ bidState(b) }} · {{ b.createdAt }}</span>
          </div>
          <span class="o-price" :class="priceCls(b)">
            {{ priceText(b) }}
          </span>
        </div>
      </div>
      <p v-else class="order-empty">在上面看中的宝物，出个价试试手气。</p>
    </section>

    <!-- 最近成交 -->
    <section class="order-zone">
      <div class="order-head">
        <h3>✦ 最近成交</h3>
        <span>一槌定音 · 万宝阁留档</span>
      </div>
      <div v-if="wins.length" class="win-list">
        <div v-for="w in wins" :key="w.id" class="win-item">
          <span class="w-glyph">{{ w.glyph }}</span>
          <div class="o-main">
            <b>{{ w.itemName }}</b>
            <span class="o-sub">{{ w.grade }} · {{ w.settledAt }}</span>
          </div>
          <span class="w-winner">{{ w.topNickname }} 得之</span>
          <span class="o-price gold">✦ {{ w.settlePrice }}</span>
        </div>
      </div>
      <p v-else class="order-empty">还没有成交记录，第一槌等你来敲。</p>
    </section>

    <!-- ===== 出价弹层 ===== -->
    <Teleport to="body">
    <transition name="fade">
      <div v-if="bidLot" class="detail-mask" @click.self="closeBid">
        <div class="detail-panel" :style="detailBorderStyle(bidLot)">
          <button class="detail-close" @click="closeBid">✕</button>

          <div v-if="coverSrc(bidLot)" class="detail-cover">
            <img :src="coverSrc(bidLot)" :alt="bidLot.itemName + '拍品图'" @error="$event.target.parentElement.classList.add('cover-failed')">
          </div>

          <div class="detail-head">
            <div>
              <h3>{{ bidLot.itemName }}<span class="grade-badge inline" :style="badgeStyle(bidLot)">{{ bidLot.grade }}</span></h3>
              <p class="detail-loc">{{ bidLot.category }} · 截拍 {{ fmtTime(bidLot.endAt) }}</p>
            </div>
            <div class="price big" :style="priceStyle(bidLot)">
              ✦ {{ bidLot.currentPrice ?? bidLot.startPrice }}<i>{{ bidLot.currentPrice != null ? '当前价' : '起拍价' }}</i>
            </div>
          </div>

          <div class="detail-rows">
            <div class="row"><span>我的最低出价</span><b>{{ minNext(bidLot) }} 积分</b></div>
            <div class="row"><span>我的可用积分</span><b>{{ wallet.available }} 积分</b></div>
            <div class="row">
              <span>加价幅度</span>
              <b>{{ bidLot.stepPrice }} 积分</b>
            </div>
            <div class="row"><span>已出价人次</span><b>{{ bidLot.bidCount }} 次</b></div>
            <div class="row">
              <span>冻结规则</span>
              <b>出价即冻结 · 被反超自动退回</b>
            </div>
          </div>

          <div class="bid-input-row">
            <span class="bi-label">我的出价</span>
            <input
              v-model.number="bidPrice"
              type="number"
              :min="minNext(bidLot)"
              :step="bidLot.stepPrice"
              placeholder="输入积分"
              @keyup.enter="doBid"
            >
            <span class="bi-unit">积分</span>
          </div>
          <p class="bid-tip">出价后 <b>{{ bidPrice || minNext(bidLot) }}</b> 积分将冻结，被反超立即退回；胜出则视为购入，宝物直入背包。</p>

          <button
            class="btn-bid full"
            :class="{ disabled: !bidable(bidLot) }"
            :disabled="bidding || !bidable(bidLot)"
            @click="doBid"
          >{{ bidding ? '落槌中…' : '⚔ 确认出价' }}</button>

          <div class="detail-foot">—— 《万宝拍卖行》 ——</div>
        </div>
      </div>
    </transition>
    </Teleport>

    <!-- ===== 拍品详情弹层（非竞拍中看历史） ===== -->
    <Teleport to="body">
    <transition name="fade">
      <div v-if="viewLot" class="detail-mask" @click.self="viewLot = null">
        <div class="detail-panel" :style="detailBorderStyle(viewLot)">
          <button class="detail-close" @click="viewLot = null">✕</button>

          <div v-if="coverSrc(viewLot)" class="detail-cover">
            <img :src="coverSrc(viewLot)" :alt="viewLot.itemName + '拍品图'" @error="$event.target.parentElement.classList.add('cover-failed')">
          </div>

          <div class="detail-head">
            <div>
              <h3>{{ viewLot.itemName }}<span class="grade-badge inline" :style="badgeStyle(viewLot)">{{ viewLot.grade }}</span></h3>
              <p class="detail-loc">{{ viewLot.category }} · {{ viewLot.status === 'SETTLED' ? '已成交' : '流拍' }}</p>
            </div>
            <div class="price big" :style="priceStyle(viewLot)">
              ✦ {{ viewLot.settlePrice ?? viewLot.currentPrice ?? viewLot.startPrice }}<i>{{ viewLot.status === 'SETTLED' ? '成交价' : '最高出价' }}</i>
            </div>
          </div>

          <p class="detail-desc">{{ viewLot.desc }}</p>
          <div class="detail-rows">
            <div class="row"><span>得主</span><b>{{ viewLot.winner ? (viewLot.topNickname || viewLot.winner) : '无（流拍）' }}</b></div>
            <div class="row"><span>出价人次</span><b>{{ viewLot.bidCount }} 次</b></div>
            <div class="row"><span>结算时间</span><b>{{ viewLot.settledAt || '—' }}</b></div>
          </div>

          <div class="detail-foot">—— 《万宝拍卖行》 ——</div>
        </div>
      </div>
    </transition>
    </Teleport>
  </main>
</template>

<script setup>
import UserAvatar from '../components/UserAvatar.vue'
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { getSession, fetchMe, logout } from '../composables/useAuth.js'
import { useToast } from '../composables/useToast.js'
import { listApi, mineApi, winsApi, bidApi, walletApi } from '../api/auction.js'

const router = useRouter()
const { show } = useToast()

/* ===== 用户会话 ===== */
const session = getSession()
const nickname = ref((session && (session.nickname || session.username)) || '无名修士')
const avatarChar = ref((nickname.value || '荒')[0])
const selfAvatar = ref((session && session.avatar) || '')
const clock = ref('')
let timer = null

/* ===== 配色字典 ===== */
const CAT_COLORS = {
  丹药: '#8ce8b8',
  法宝: '#c9a3ff',
  武器: '#ff9d7a',
  高级功法: '#ffe08a'
}
const GRADE_COLORS = {
  绝世: '#ffe08a',
  绝顶: '#ff9d7a',
  一流: '#9fd8ff',
  上乘: '#8ce8b8',
  中乘: '#b3a684'
}

/* ===== 筛选 ===== */
const statuses = [
  { key: '全部', label: '全部' },
  { key: '竞拍中', label: '竞拍中' },
  { key: '即将截拍', label: '即将截拍' },
  { key: '已成交', label: '已成交' },
  { key: '流拍', label: '流拍' }
]
const sorts = [
  { key: 'default', label: '默认（越快截拍越前）' },
  { key: 'priceDesc', label: '价格由高到低' },
  { key: 'priceAsc', label: '价格由低到高' },
  { key: 'bidDesc', label: '人气最高' }
]

/* ===== 状态 ===== */
const loading = ref(true)
const loadError = ref('')
const list = ref([])
const wins = ref([])
const mine = ref({ bids: [], frozen: 0, activeCount: 0 })
const wallet = ref({ available: 0, earned: 0, spent: 0, frozen: 0, bidding: 0, wonCount: 0 })
const activeStatus = ref('全部')
const sortBy = ref('default')
const bidLot = ref(null)
const viewLot = ref(null)
const bidPrice = ref(null)
const bidding = ref(false)
const nowTs = ref(Date.now())
const minStep = 10

let pollTimer = null

/* ===== 计算属性 ===== */
const leadingCount = computed(() =>
  (mine.value.bids || []).filter((b) => b.status === 'ACTIVE' && b.lotStatus === 'ACTIVE').length)

/* ===== 样式辅助 ===== */
const badgeStyle = (lot) => ({ color: GRADE_COLORS[lot.grade] || '#b3a684', borderColor: (GRADE_COLORS[lot.grade] || '#b3a684') + '66' })
const catStyle = (lot) => ({ color: CAT_COLORS[lot.category] || '#b3a684' })
const priceStyle = () => ({ color: '#ffe08a' })
const detailBorderStyle = (lot) => ({ borderColor: (GRADE_COLORS[lot.grade] || '#ffe08a') + '66' })

/* 拍品图片：优先用后端 cover，未返回时按拍品 id 回退到内置拍品图 */
function coverSrc(lot) {
  if (!lot) return ''
  if (lot.cover) return lot.cover
  return lot.id ? `/auction/${lot.id}.jpg` : ''
}

/* ===== 倒计时 ===== */
function remaining(lot) {
  return Math.max(0, Math.floor((new Date(lot.endAt.replace(/-/g, '/')).getTime() - nowTs.value) / 1000))
}
function fmtCountdown(lot) {
  const s = remaining(lot)
  if (s <= 0) return '截拍中…'
  const h = Math.floor(s / 3600)
  const m = Math.floor((s % 3600) / 60)
  const sec = s % 60
  const pad = (n) => String(n).padStart(2, '0')
  return h > 0 ? `${pad(h)}:${pad(m)}:${pad(sec)}` : `${pad(m)}:${pad(sec)}`
}
const fmtTime = (t) => (t || '').replace('T', ' ').slice(5, 16)

/* ===== 出价相关 ===== */
function minNext(lot) {
  return lot.currentPrice != null ? lot.currentPrice + lot.stepPrice : lot.startPrice
}
function bidable(lot) {
  return lot.status === 'ACTIVE' && remaining(lot) > 0 && wallet.value.available >= minNext(lot)
}
function openBid(lot) {
  if (!bidable(lot)) return
  bidLot.value = lot
  bidPrice.value = minNext(lot)
}
function closeBid() {
  bidLot.value = null
}
function openLot(lot) {
  if (lot.status === 'ACTIVE') {
    openBid(lot)
  } else {
    viewLot.value = lot
  }
}

/* ===== 数据加载 ===== */
async function loadList() {
  loading.value = true
  loadError.value = ''
  try {
    const res = await listApi({ status: activeStatus.value, sortBy: sortBy.value })
    list.value = res.data || []
  } catch (e) {
    loadError.value = e.message || '拍卖行检索失败，请确认后端服务已启动'
    list.value = []
  } finally {
    loading.value = false
  }
}

async function loadWallet() {
  try {
    const res = await walletApi()
    const w = res.data || {}
    const myOrders = (mine.value.bids || []).filter((b) => b.status === 'WON').length
    wallet.value = { ...wallet.value, ...w, wonCount: Math.max(w.wonCount || 0, myOrders) }
  } catch (e) {
    console.warn('钱包加载失败', e)
  }
}

async function loadMine() {
  try {
    const res = await mineApi()
    mine.value = res.data || mine.value
  } catch (e) {
    console.warn('竞拍记录加载失败', e)
  }
}

async function loadWins() {
  try {
    const res = await winsApi(8)
    wins.value = res.data || []
  } catch (e) {
    console.warn('成交榜加载失败', e)
  }
}

function reload() {
  loadList()
  loadWallet()
  loadMine()
  loadWins()
}

/* ===== 出价 ===== */
async function doBid() {
  const lot = bidLot.value
  if (!lot || bidding.value) return
  const price = Number(bidPrice.value)
  if (!price || price <= 0 || !Number.isInteger(price)) {
    show('出价必须为正整数积分', 'err')
    return
  }
  if (price < minNext(lot)) {
    show(`出价至少 ${minNext(lot)} 积分（当前价 + 加价幅度）`, 'err')
    return
  }
  if (price > wallet.value.available) {
    show(`可用积分不足：需冻结 ${price}，当前可用 ${wallet.value.available}`, 'err')
    return
  }
  bidding.value = true
  try {
    await bidApi(lot.id, price)
    show(`出价成功！${price} 积分已冻结，被反超自动退回`, 'ok')
    bidLot.value = null
    reload()
  } catch (e) {
    show(e.message, 'err')
  } finally {
    bidding.value = false
  }
}

/* ===== 我的竞拍行文案 ===== */
function bidState(b) {
  if (b.status === 'WON') return '⚔ 已胜出 · 宝物入包'
  if (b.status === 'ACTIVE') return b.lotStatus === 'ACTIVE' ? '⚔ 领先中（积分冻结）' : '❄ 冻结待结算'
  return '已被反超 · 积分已退回'
}
function priceText(b) {
  if (b.status === 'WON') return `${b.price} 成交`
  if (b.status === 'ACTIVE') return `${b.price} 冻结中`
  return `${b.price} 已退回`
}
function priceCls(b) {
  return b.status === 'WON' ? 'gold' : b.status === 'ACTIVE' ? 'frost' : ''
}

/* ===== 导航跳转 ===== */
const goHome = () => router.push('/home')
const goCharacters = () => router.push('/characters')
const goLeaderboard = () => router.push('/leaderboard')
const goRealms = () => router.push('/realms')
const goQuests = () => router.push('/quests')
const goShop = () => router.push('/shop')
const goCultivation = () => router.push('/cultivation')
const goFriends = () => router.push('/friends')
const goBattle = () => router.push('/battle')
const goDaily = () => router.push('/daily')
const goProfile = () => router.push('/profile')
const goLogout = async () => { await logout(); router.push('/login') }

/* ===== 生命周期 ===== */
function tick() {
  const d = new Date()
  clock.value = d.toLocaleTimeString('zh-CN', { hour12: false })
  nowTs.value = d.getTime()
}

onMounted(async () => {
  tick()
  timer = setInterval(tick, 1000)
  pollTimer = setInterval(reload, 5000)
  if (session) {
    fetchMe().then((u) => {
      if (u && u.nickname) {
        nickname.value = u.nickname
        avatarChar.value = u.nickname[0]
  selfAvatar.value = u.avatar || ''
      }
    }).catch(() => { /* 静默 */ })
  }
  reload()
})

onBeforeUnmount(() => {
  clearInterval(timer)
  clearInterval(pollTimer)
})
</script>

<style scoped>
/* ===== 外壳（body 全局 overflow:hidden，页面需自带滚动容器） ===== */
.au-shell{
  position:fixed;inset:0;z-index:2;
  overflow-y:auto;overflow-x:hidden;
  padding:96px 26px 40px;
  scrollbar-width:thin;scrollbar-color:rgba(255,214,130,.25) transparent;
}
.au-shell::-webkit-scrollbar{width:6px}
.au-shell::-webkit-scrollbar-thumb{background:rgba(255,214,130,.25);border-radius:3px}
.au-hero{position:relative;text-align:center;margin-bottom:22px}
.hero-deco{
  position:absolute;inset:0;display:flex;align-items:center;justify-content:center;
  font-size:74px;font-weight:800;letter-spacing:26px;color:rgba(255,224,138,.05);
  pointer-events:none;user-select:none;
}
.au-hero h2{
  position:relative;font-size:34px;letter-spacing:8px;
  background:linear-gradient(135deg,#ffe08a,#ffb64d);-webkit-background-clip:text;background-clip:text;
  -webkit-text-fill-color:transparent;margin-bottom:8px;
}
.au-hero .sub{position:relative;color:var(--muted);font-size:13.5px;letter-spacing:2px}
.rule-row{display:flex;justify-content:center;gap:10px;margin-top:14px;flex-wrap:wrap}
.rule-chip{
  padding:5px 14px;border-radius:999px;font-size:12px;letter-spacing:1px;
  color:rgba(255,224,138,.85);border:1px solid rgba(255,224,138,.3);background:rgba(255,224,138,.06);
}

/* ===== 钱包 ===== */
.wallet-zone{max-width:1240px;margin:0 auto 18px;display:grid;grid-template-columns:1fr 2fr;gap:16px}
.wallet-card{
  display:flex;flex-direction:column;gap:6px;padding:18px 22px;border-radius:18px;
  background:linear-gradient(135deg,rgba(255,224,138,.12),rgba(255,182,77,.05));
  border:1px solid rgba(255,224,138,.35);
}
.wallet-card b{font-size:32px;color:var(--gold);letter-spacing:1px}
.w-label{font-size:12px;color:var(--muted);letter-spacing:3px}
.w-sub{font-size:11.5px;color:var(--muted);letter-spacing:1px}
.stat-zone{display:grid;grid-template-columns:repeat(3,1fr);gap:12px}
.stat-card{
  display:flex;flex-direction:column;align-items:center;justify-content:center;gap:4px;
  padding:14px;border-radius:16px;background:rgba(255,255,255,.03);border:1px solid var(--panel-line);
}
.stat-card b{font-size:22px;color:var(--text)}
.stat-card span{font-size:11px;color:var(--muted);letter-spacing:1px}
.stat-card.jade b{color:var(--cyan)}
.stat-card.frost b{color:#9fd8ff}

/* ===== 筛选 ===== */
.filter-zone{max-width:1240px;margin:0 auto 14px}
.filter-row{display:flex;align-items:center;gap:8px;flex-wrap:wrap}
.filter-row .label{font-size:12px;color:var(--muted);letter-spacing:2px;margin-right:2px}
.filter-chip{
  height:30px;padding:0 14px;border-radius:999px;font-size:12px;letter-spacing:1px;
  color:var(--muted);background:rgba(255,255,255,.03);border:1px solid var(--panel-line);cursor:pointer;transition:.2s;
}
.filter-chip:hover{color:var(--text);border-color:rgba(255,224,138,.4)}
.filter-chip.active{color:#1a1305;background:linear-gradient(135deg,var(--gold),var(--gold-2));border-color:transparent;font-weight:600}
.filter-spacer{flex:1}

/* ===== 列表头 ===== */
.result-head{max-width:1240px;margin:0 auto 14px;display:flex;align-items:baseline;justify-content:space-between}
.result-head h3{font-size:16px;letter-spacing:2px;color:var(--text)}
.result-head h3 b{color:var(--gold)}
.result-head span{font-size:11px;color:var(--muted);letter-spacing:1px}

/* ===== 拍品卡片 ===== */
.au-grid{max-width:1240px;margin:0 auto;display:grid;grid-template-columns:repeat(auto-fill,minmax(330px,1fr));gap:16px}
.au-card{
  position:relative;display:flex;flex-direction:column;gap:10px;padding:18px 18px 16px;border-radius:18px;
  background:rgba(255,255,255,.03);border:1px solid var(--panel-line);
  animation:rise .4s ease both;cursor:pointer;transition:.2s;
}
.au-card:hover{border-color:rgba(255,224,138,.5);transform:translateY(-2px)}
.au-card.done{opacity:.72}
@keyframes rise{from{opacity:0;transform:translateY(10px)}to{opacity:1;transform:none}}
/* ===== 拍品封面图 ===== */
.au-cover{
  position:relative;width:calc(100% + 36px);margin:-18px -18px 0;
  aspect-ratio:16/9;overflow:hidden;background:rgba(255,255,255,.04);flex:none;
}
.au-cover img{display:block;width:100%;height:100%;object-fit:cover;transition:transform .4s}
.au-card:hover .au-cover img{transform:scale(1.05)}
.au-cover::after{
  content:"";position:absolute;inset:0;pointer-events:none;
  background:linear-gradient(180deg,rgba(16,13,7,.04) 45%,rgba(16,13,7,.6) 100%);
}
.au-cover.cover-failed,.detail-cover.cover-failed{display:none}
.grade-badge{
  position:absolute;top:14px;right:14px;padding:3px 10px;border-radius:999px;
  font-size:11px;letter-spacing:2px;border:1px solid;background:rgba(0,0,0,.25);
}
.countdown{
  position:absolute;top:14px;right:70px;padding:3px 10px;border-radius:999px;
  font-size:12px;font-weight:700;letter-spacing:1px;color:#ffdf8a;
  border:1px solid rgba(255,224,138,.4);background:rgba(255,224,138,.1);
  font-variant-numeric:tabular-nums;
}
.countdown.hot{color:#ff9d7a;border-color:rgba(255,157,122,.5);background:rgba(255,157,122,.12);animation:pulse 1s infinite}
@keyframes pulse{50%{opacity:.6}}
.state-tag{
  position:absolute;top:14px;right:70px;padding:3px 10px;border-radius:999px;
  font-size:11px;letter-spacing:2px;
}
.state-tag.settled{color:var(--gold);border:1px solid rgba(255,224,138,.4);background:rgba(255,224,138,.1)}
.state-tag.failed{color:var(--muted);border:1px solid var(--panel-line);background:rgba(255,255,255,.03)}
.au-top{display:flex;align-items:center;gap:12px}
.au-title h4{font-size:16.5px;letter-spacing:1px;color:var(--text)}
.cat{font-size:11.5px;letter-spacing:2px}
.desc{font-size:12.5px;line-height:1.7;color:var(--muted);letter-spacing:.5px;min-height:42px}
.au-meta{display:flex;gap:10px;flex-wrap:wrap;font-size:11.5px;color:var(--muted);letter-spacing:.5px}
.au-meta b{color:var(--text)}
.mine-tag{padding:1px 8px;border-radius:999px;border:1px solid rgba(159,216,255,.4);color:#9fd8ff}
.mine-tag.lead{border-color:rgba(255,224,138,.45);color:var(--gold)}
.card-foot{display:flex;align-items:center;justify-content:space-between;gap:10px;margin-top:auto}
.price{font-size:22px;font-weight:700;color:var(--gold);letter-spacing:1px}
.price i{font-style:normal;font-size:10.5px;color:var(--muted);margin-left:4px;letter-spacing:1px}
.price.big{font-size:26px}
.btn-bid{
  height:36px;padding:0 20px;border-radius:999px;border:0;cursor:pointer;
  font-size:13px;font-weight:700;letter-spacing:3px;color:#1a1305;
  background:linear-gradient(135deg,var(--gold),var(--gold-2));transition:.2s;
}
.btn-bid:hover{filter:brightness(1.1)}
.btn-bid.ghost{
  color:var(--gold);background:transparent;border:1px solid rgba(255,224,138,.45);font-weight:400;
}
.btn-bid.disabled{opacity:.4;cursor:not-allowed}
.btn-bid.full{width:100%;height:42px}

/* ===== 空态 ===== */
.empty-box{
  max-width:1240px;margin:0 auto;padding:60px 20px;text-align:center;
  display:flex;flex-direction:column;gap:10px;align-items:center;
  font-size:13.5px;color:var(--muted);letter-spacing:1px;
  border:1px dashed var(--panel-line);border-radius:18px;
}
.empty-box .big{font-size:36px;color:rgba(255,224,138,.4)}
.retry-row{margin-top:6px}

/* ===== 我的竞拍 / 最近成交 ===== */
.order-zone{max-width:1240px;margin:26px auto 0;padding:18px 20px 20px;border-radius:18px;background:rgba(255,255,255,.02);border:1px solid var(--panel-line)}
.order-head{display:flex;align-items:baseline;justify-content:space-between;margin-bottom:12px}
.order-head h3{font-size:15px;letter-spacing:2px;color:var(--gold)}
.order-head span{font-size:11.5px;color:var(--muted);letter-spacing:1px}
.order-list,.win-list{display:flex;flex-direction:column;gap:8px}
.order-item,.win-item{
  display:flex;align-items:center;gap:12px;padding:10px 14px;border-radius:12px;
  background:rgba(255,255,255,.03);border:1px solid rgba(255,214,130,.08);
}
.o-icon{font-size:18px}
.w-glyph{font-size:20px}
.o-main{display:flex;flex-direction:column;gap:2px;flex:1;min-width:0}
.o-main b{font-size:13.5px;color:var(--text);letter-spacing:.5px}
.o-sub{font-size:11px;color:var(--muted);letter-spacing:.5px}
.o-price{font-size:12.5px;color:var(--muted);letter-spacing:1px;flex:none}
.o-price.gold{color:var(--gold);font-weight:700}
.o-price.frost{color:#9fd8ff}
.w-winner{font-size:12px;color:var(--cyan);letter-spacing:1px;flex:none}
.order-empty{font-size:12px;color:var(--muted);letter-spacing:1px;padding:8px 2px}

/* ===== 弹层 ===== */
.detail-mask{
  position:fixed;inset:0;z-index:60;display:flex;align-items:center;justify-content:center;padding:20px;
  background:rgba(10,6,0,.72);backdrop-filter:blur(6px);-webkit-backdrop-filter:blur(6px);
}
.detail-panel{
  position:relative;width:min(560px,100%);max-height:90vh;overflow-y:auto;
  padding:22px 22px 20px;border-radius:20px;border:1px solid rgba(255,224,138,.35);
  background:rgba(26,21,12,.97);box-shadow:0 24px 70px rgba(10,6,0,.7),0 0 40px rgba(255,224,138,.12);
}
.detail-cover{
  width:100%;aspect-ratio:16/9;overflow:hidden;border-radius:14px;
  margin-bottom:16px;border:1px solid var(--panel-line);background:rgba(255,255,255,.04);
}
.detail-cover img{display:block;width:100%;height:100%;object-fit:cover}
.detail-close{
  position:absolute;top:14px;right:14px;width:28px;height:28px;border-radius:999px;cursor:pointer;
  border:1px solid var(--panel-line);background:rgba(255,255,255,.04);color:var(--muted);font-size:13px;
}
.detail-head{display:flex;align-items:center;gap:14px;margin-bottom:14px}
.detail-head h3{font-size:18px;letter-spacing:1px;color:var(--text);display:flex;align-items:center;gap:8px}
.grade-badge.inline{position:static;font-size:10px}
.detail-loc{font-size:11.5px;color:var(--muted);letter-spacing:1px;margin-top:4px}
.detail-rows{display:flex;flex-direction:column;gap:6px;margin:12px 0}
.detail-rows .row{
  display:flex;justify-content:space-between;padding:8px 12px;border-radius:10px;
  background:rgba(255,255,255,.03);font-size:12.5px;letter-spacing:.5px;
}
.detail-rows .row span{color:var(--muted)}
.detail-rows .row b{color:var(--text)}
.detail-desc{font-size:12.5px;line-height:1.8;color:var(--muted);letter-spacing:.5px;margin-bottom:10px}
.bid-input-row{display:flex;align-items:center;gap:10px;margin:6px 0}
.bi-label{font-size:12px;color:var(--muted);letter-spacing:2px;flex:none}
.bid-input-row input{
  flex:1;height:40px;padding:0 12px;border-radius:10px;min-width:0;outline:0;
  border:1px solid var(--panel-line);background:rgba(255,255,255,.04);
  color:var(--text);font-size:16px;font-weight:700;
}
.bid-input-row input:focus{border-color:rgba(255,224,138,.5)}
.bi-unit{font-size:12px;color:var(--muted);flex:none}
.bid-tip{font-size:11.5px;color:var(--muted);letter-spacing:.5px;line-height:1.7;margin-bottom:12px}
.bid-tip b{color:var(--gold)}
.detail-foot{margin-top:14px;text-align:center;font-size:10.5px;letter-spacing:4px;color:rgba(179,166,132,.5)}

.fade-enter-active,.fade-leave-active{transition:opacity .25s}
.fade-enter-from,.fade-leave-to{opacity:0}

@media (max-width:900px){
  .wallet-zone{grid-template-columns:1fr}
  .au-grid{grid-template-columns:1fr}
}
</style>
