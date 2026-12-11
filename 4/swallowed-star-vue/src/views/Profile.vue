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
      <button class="nav-item" @click="goDaily">每日签到</button>
      <button class="nav-item active">我的主页</button>
    </div>

    <span class="spacer"></span>
    <span class="clock">{{ clock }}</span>

    <div class="nav-user">
      <UserAvatar class="avatar" :avatar="avatar" :name="nickname" />
      <span class="name">{{ nickname }}</span>
      <span class="points-chip" title="我的总积分">✦ {{ summary.totalPoints || 0 }}</span>
      <button class="btn-exit" @click="goLogout">
        <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
          <path d="M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4"/><path d="M16 17l5-5-5-5"/><path d="M21 12H9"/>
        </svg>
        退出
      </button>
    </div>
  </nav>

  <!-- ===== 我的主页主体（可滚动） ===== -->
  <main class="profile-shell">
    <!-- 首屏：修士名帖 -->
    <section class="profile-hero">
      <div class="hero-deco">我 的 主 页</div>
      <div class="id-card">
        <div class="avatar-ring" :class="{ uploading: avatarSaving }" title="点击更换头像">
          <UserAvatar class="avatar-big" :avatar="avatar" :name="nickname" />
          <button class="avatar-edit" type="button" :disabled="avatarSaving" @click="chooseAvatar">
            {{ avatarSaving ? '保存中…' : '更换头像' }}
          </button>
        </div>
        <input ref="avatarInput" class="avatar-file" type="file" accept="image/jpeg,image/png,image/webp" @change="uploadAvatar">
        <div class="id-info">
          <h2>{{ nickname }}</h2>
          <p class="id-meta">
            <span>@{{ summary.username || '—' }}</span>
            <i>·</i>
            <span>入大荒于 {{ joinedAt }}</span>
          </p>
          <div class="id-chips">
            <span class="tier-chip" :style="tierChipStyle">{{ tierName }}境</span>
            <span class="stat-chip">✦ {{ summary.totalPoints || 0 }} 可用积分</span>
            <span v-if="summary.spentPoints" class="stat-chip spent">宝库已兑 {{ summary.spentPoints }}</span>
            <span class="stat-chip power" :title="powerTitle">⚔ {{ combatPower }} 战力</span>
            <button v-if="avatar" class="avatar-reset" type="button" :disabled="avatarSaving" @click="resetAvatar">恢复默认</button>
          </div>
        </div>
      </div>
    </section>

    <!-- 统计条 -->
    <section class="stat-zone">
      <div class="stat-card" title="累计获得 减去 宝库兑换消耗">
        <b>{{ summary.totalPoints || 0 }}</b>
        <span>可用积分 · 累计 {{ summary.earnedPoints || 0 }} / 已兑 {{ summary.spentPoints || 0 }}</span>
      </div>
      <div class="stat-card jade">
        <b>{{ summary.questCount || 0 }}</b>
        <span>已接任务 · 完成 {{ summary.questDoneCount || 0 }}</span>
      </div>
      <div class="stat-card violet">
        <b>{{ summary.realmCount || 0 }}</b>
        <span>已报秘境 · 完成 {{ summary.realmDoneCount || 0 }}</span>
      </div>
      <div class="stat-card">
        <b>{{ summary.badgeCount || 0 }}<i class="badge-total">/ {{ badges.length }}</i></b>
        <span>点亮成就</span>
      </div>
      <div class="stat-card power" :title="powerTitle">
        <b>⚔ {{ combatPower }}</b>
        <span>总战力 · 境界 {{ summary.power?.base || 0 }} + 武器 {{ summary.power?.weaponPower || 0 }} + 丹药 {{ summary.power?.buffPower || 0 }}</span>
      </div>
    </section>

    <div class="columns">
      <!-- 左列：修炼境界 + 成就徽章 -->
      <div class="col-left">
        <!-- 修炼境界（由问道台的修为体系决定，与积分无关） -->
        <section class="panel">
          <h3 class="panel-title">✦ 修炼境界</h3>
          <div class="tier-zone">
            <div class="tier-now">
              <span class="tier-name" :style="tierNameStyle">{{ tierName }}</span>
              <span v-if="!tierIsTop" class="tier-sub">{{ tierRemain > 0 ? `距「${tierNextName}境」还差 ${tierRemain} 修为` : `修为圆满 · 可赴问道台冲击「${tierNextName}境」` }}</span>
              <span v-else class="tier-sub">已至大荒之巅 · 独断万古</span>
            </div>
            <div class="tier-bar">
              <div class="tier-fill" :style="{ width: (tierProgress || 0) + '%' }"></div>
            </div>
            <div class="tier-scale">
              <span>{{ tierName }}境 · 修为 {{ tierExp }}{{ tierIsTop ? '' : ' / ' + tierNeed }}</span>
              <span v-if="!tierIsTop">{{ tierNextName }}境 · 需 {{ tierNeed }} 修为</span>
              <span v-else>十八境之巅</span>
            </div>
            <div class="tier-note">
              境界不随积分上涨 · 修为靠参悟典籍与打坐吐纳积累，圆满后须亲赴问道台渡劫
              <button class="tier-go" @click="goCultivation">去问道台修行 →</button>
              <button class="tier-go" @click="goShop">去宝库兑换 →</button>
            </div>
          </div>
        </section>

        <!-- 成就徽章 -->
        <section class="panel">
          <h3 class="panel-title">✦ 成就徽章</h3>
          <div class="badge-grid">
            <div
              v-for="b in badges"
              :key="b.key"
              class="badge-item"
              :class="{ locked: !b.unlocked }"
              :title="b.desc"
            >
              <span class="badge-icon">{{ b.icon }}</span>
              <b>{{ b.name }}</b>
              <p>{{ b.unlocked ? b.desc : '尚未点亮' }}</p>
            </div>
          </div>
        </section>
      </div>

      <!-- 右列：页签（任务 / 秘境 / 动态） -->
      <div class="col-right">
        <section class="panel">
          <div class="tab-row">
            <button
              v-for="t in tabs"
              :key="t.key"
              class="tab-btn"
              :class="{ active: activeTab === t.key }"
              @click="activeTab = t.key"
            >{{ t.label }}<span class="cnt">{{ t.count }}</span></button>
          </div>

          <!-- 我的任务 -->
          <div v-if="activeTab === 'quests'" class="list-zone">
            <div v-for="q in quests" :key="'q' + q.questId" class="line-item" @click="goQuests">
              <span class="glyph line-cover" :style="glyphStyle(q.grade)">
                <span class="fallback">{{ q.glyph }}</span>
                <img v-if="questCover(q.questId)" :src="questCover(q.questId)" :alt="q.name" loading="lazy" @error="$event.target.style.display='none'">
              </span>
              <div class="line-main">
                <b>{{ q.name }}</b>
                <span class="line-sub">{{ q.grade }}级 · {{ q.status === 'COMPLETED' ? '完成于 ' + fmtTime(q.completedAt) : '接取于 ' + fmtTime(q.acceptedAt) }}</span>
              </div>
              <span v-if="q.status === 'COMPLETED'" class="line-points" :style="pointsStyle(q.grade)">+{{ q.points }}</span>
              <span v-else class="status-tag pending">待完成 +{{ q.points }}</span>
            </div>
            <div v-if="!quests.length && !loading" class="mini-empty">
              还未接取任何悬赏，<a @click.prevent="goQuests">去悬赏榜揭榜 →</a>
            </div>
          </div>

          <!-- 我的秘境 -->
          <div v-if="activeTab === 'realms'" class="list-zone">
            <div v-for="r in realms" :key="'r' + r.realmId" class="line-item" @click="goRealms">
              <span class="glyph line-cover" :style="glyphStyle(r.grade)">
                <span class="fallback">{{ r.glyph }}</span>
                <img v-if="realmCover(r.realmId)" :src="realmCover(r.realmId)" :alt="r.name" loading="lazy" @error="$event.target.style.display='none'">
              </span>
              <div class="line-main">
                <b>{{ r.name }}</b>
                <span class="line-sub">{{ r.grade }}级 · {{ r.status === 'COMPLETED' ? '完成于 ' + fmtTime(r.completedAt) : '报名于 ' + fmtTime(r.signedAt) }}</span>
              </div>
              <span v-if="r.status === 'COMPLETED'" class="line-points" :style="pointsStyle(r.grade)">+{{ r.points }}</span>
              <span v-else class="status-tag pending">待完成 +{{ r.points }}</span>
            </div>
            <div v-if="!realms.length && !loading" class="mini-empty">
              还未报名任何秘境，<a @click.prevent="goRealms">去秘境首页报名 →</a>
            </div>
          </div>

          <!-- 修炼动态 -->
          <div v-if="activeTab === 'acts'" class="list-zone">
            <div v-for="(a, i) in activities" :key="'a' + i" class="line-item act">
              <span class="glyph" :style="glyphStyle(a.grade)">{{ a.glyph }}</span>
              <div class="line-main">
                <b>
                  {{ a.type === 'quest' ? '接取悬赏' : '报名秘境' }} · {{ a.name }}
                </b>
                <span class="line-sub">{{ a.grade }}级 · {{ fmtTime(a.time) }} · {{ a.status === 'COMPLETED' ? '已完成' : '待后台确认' }}</span>
              </div>
              <span v-if="a.status === 'COMPLETED'" class="line-points" :style="pointsStyle(a.grade)">+{{ a.points }}</span>
              <span v-else class="status-tag pending">待完成</span>
            </div>
            <div v-if="!activities.length && !loading" class="mini-empty">
              暂无修炼动态，接取任务或报名秘境后这里会留下足迹
            </div>
          </div>

          <!-- 我的背包 -->
          <div v-if="activeTab === 'bag'" class="list-zone">
            <div
              v-for="i in backpack"
              :key="'b' + i.itemId"
              class="line-item bag-item"
              :class="{ equipped: i.equipped }"
              @click="goShop"
            >
              <span class="glyph line-cover" :style="glyphStyle(i.grade)">
                <span class="fallback">{{ i.glyph || '🎁' }}</span>
                <img v-if="itemCover(i.itemId)" :src="itemCover(i.itemId)" :alt="i.name" loading="lazy" @error="$event.target.style.display='none'">
              </span>
              <div class="line-main">
                <b>
                  {{ i.name }}<span v-if="i.count > 1" class="bag-cnt">×{{ i.count }}</span>
                  <span v-if="i.equipped" class="bag-equip-tag">⚔ 装备中</span>
                </b>
                <span class="line-sub">
                  {{ i.category }}<template v-if="i.grade"> · {{ i.grade }}</template>
                  <template v-if="i.effectLabel"> · <em class="effect-text">{{ i.effectLabel }}</em></template>
                  <template v-if="i.category === '丹药'"> · 余 {{ i.remaining }} 枚</template>
                  <template v-else> · 最近兑换于 {{ fmtTime(i.latestAt) }}</template>
                </span>
              </div>
              <span class="bag-spent">共花 {{ i.spent }} 积分</span>
              <button
                v-if="i.usable"
                class="bag-use"
                :disabled="usingId === i.itemId || (i.category === '丹药' && i.remaining <= 0)"
                :title="i.effectLabel || ''"
                @click.stop="doUse(i)"
              >{{ useBtnText(i) }}</button>
            </div>
            <div v-if="!backpack.length && !loading" class="mini-empty">
              背包空空如也，<a @click.prevent="goShop">去宝库兑换 →</a>
            </div>
            <div v-else-if="activeTab === 'bag'" class="bag-tip">
              武器使用即装备（再点一次卸下，不消耗） · 丹药服用后生效并消耗一枚 · 品阶越高战力越高
            </div>
          </div>
        </section>
      </div>
    </div>

    <div v-if="loadError" class="empty-box">
      <span class="big">⚠</span>
      {{ loadError }}
      <div class="retry-row">
        <button class="tab-btn active" @click="reload">重新加载</button>
      </div>
    </div>
  </main>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { getSession, fetchMe, logout, updateSessionAvatar } from '../composables/useAuth.js'
import UserAvatar from '../components/UserAvatar.vue'
import { useToast } from '../composables/useToast.js'
import { summaryApi, updateAvatarApi, removeAvatarApi, myQuestsApi, myRealmsApi, myBackpackApi, useItemApi } from '../api/profile.js'

const router = useRouter()
const { show } = useToast()

/* ===== 用户会话（token 失效自动退回登录页） ===== */
const session = getSession()
const nickname = ref((session && (session.nickname || session.username)) || '无名修士')
const avatarChar = ref((nickname.value || '荒')[0])
const avatar = ref('')
const avatarInput = ref(null)
const avatarSaving = ref(false)
const clock = ref('')
let timer = null

/* ===== 后端数据 ===== */
const loading = ref(true)
const loadError = ref('')
const summary = ref({})
const badges = ref([])
const quests = ref([])
const realms = ref([])
const backpack = ref([])
const activeTab = ref('quests')

/* 修炼动态（任务接取 + 秘境报名合并时间线，由后端 summary 一并返回） */
const activities = computed(() => summary.value.activities || [])

/* ===== 战力（总战力 = 境界基础 + 装备武器 + 丹药增益，口径由后端计算） ===== */
const combatPower = computed(() => summary.value.combatPower || 0)
const powerTitle = computed(() => {
  const p = summary.value.power
  if (!p) return '总战力'
  const w = p.weapon ? `装备「${p.weapon.name}」+${p.weaponPower}` : '未装备武器'
  const buffs = (p.buffs || []).map((b) => `${b.name}+${b.value}`).join('、')
  return `境界「${p.realmName}」基础 ${p.base} · ${w}${buffs ? ' · 丹药增益 ' + buffs : ''}`
})
const usingId = ref(null)

/** 背包按钮文案：武器=装备/卸下，丹药=服用 */
function useBtnText(i) {
  if (i.category === '丹药') {
    return i.remaining <= 0 ? '已用完' : (usingId.value === i.itemId ? '服用中…' : '服 用')
  }
  if (usingId.value === i.itemId) return '处理中…'
  return i.equipped ? '卸 下' : '装 备'
}

/** 使用背包物品（武器装备/卸下 · 丹药服用生效），成功后同步战力与背包 */
async function doUse(item) {
  if (usingId.value) return
  usingId.value = item.itemId
  try {
    const res = await useItemApi(item.itemId)
    const d = res.data || {}
    // 同步最新战力到名帖 / 统计条
    summary.value.combatPower = d.total
    summary.value.power = d
    show(d.message || '使用成功', 'ok')
    if (item.category === '丹药') {
      // 丹药消耗一枚，剩余件数以后端账本为准
      const bp = await myBackpackApi()
      backpack.value = bp.data || []
    } else {
      // 武器装备/卸下只在本地切换，避免整表刷新闪烁
      backpack.value = backpack.value.map((x) =>
        x.itemId === item.itemId ? { ...x, equipped: !x.equipped } : x
      )
    }
  } catch (e) {
    show(e.message || '使用失败，请稍后再试', 'err')
  } finally {
    usingId.value = null
  }
}

const tabs = computed(() => [
  { key: 'quests', label: '我的任务', count: quests.value.length },
  { key: 'realms', label: '我的秘境', count: realms.value.length },
  { key: 'acts', label: '修炼动态', count: activities.value.length },
  { key: 'bag', label: '我的背包', count: backpack.value.length }
])

/* ===== 境界相关（口径来自「修炼境界」修为体系，与积分无关） ===== */
const tierName = computed(() => (summary.value.tier && summary.value.tier.name) || '搬血')
const tierNextName = computed(() => (summary.value.tier && summary.value.tier.next) || '洞天')
const tierProgress = computed(() => (summary.value.tier && summary.value.tier.progress) || 0)
const tierExp = computed(() => (summary.value.tier && summary.value.tier.exp) || 0)
const tierNeed = computed(() => (summary.value.tier && summary.value.tier.need) || 0)
const tierRemain = computed(() => (summary.value.tier && summary.value.tier.remain) || 0)
const tierIsTop = computed(() => !!(summary.value.tier && summary.value.tier.top))
const joinedAt = computed(() => {
  const t = summary.value.createdAt
  return t ? String(t).slice(0, 10) : '太古之前'
})

/* 等级配色（与悬赏榜一致） */
const GRADE_COLORS = {
  仙帝: '#ffe08a',
  仙王: '#9fd8ff',
  真仙: '#ff9d7a',
  上古: '#8ce8b8'
}

/* ===== 头像：选择后居中裁剪为 256×256，再上传到后端用户表 ===== */
function chooseAvatar() {
  if (!avatarSaving.value) avatarInput.value?.click()
}

/** 使用 canvas 压缩图片，避免把手机原图直接写入数据库；输出 JPEG data URI。 */
function compressAvatar(file) {
  return new Promise((resolve, reject) => {
    const url = URL.createObjectURL(file)
    const img = new Image()
    img.onload = () => {
      try {
        const side = Math.min(img.naturalWidth, img.naturalHeight)
        if (!side) throw new Error('无法读取图片尺寸')
        const canvas = document.createElement('canvas')
        canvas.width = 256
        canvas.height = 256
        const ctx = canvas.getContext('2d')
        ctx.fillStyle = '#1a150c'
        ctx.fillRect(0, 0, 256, 256)
        ctx.drawImage(img, (img.naturalWidth - side) / 2, (img.naturalHeight - side) / 2,
          side, side, 0, 0, 256, 256)
        resolve(canvas.toDataURL('image/jpeg', 0.88))
      } catch (e) {
        reject(e)
      } finally {
        URL.revokeObjectURL(url)
      }
    }
    img.onerror = () => { URL.revokeObjectURL(url); reject(new Error('图片读取失败，请更换图片')) }
    img.src = url
  })
}

async function uploadAvatar(event) {
  const file = event.target.files?.[0]
  event.target.value = ''
  if (!file || avatarSaving.value) return
  if (!['image/jpeg', 'image/png', 'image/webp'].includes(file.type)) {
    show('仅支持 JPG、PNG 或 WebP 图片', 'err')
    return
  }
  if (file.size > 10 * 1024 * 1024) {
    show('原图不能超过 10MB，请更换图片', 'err')
    return
  }
  avatarSaving.value = true
  try {
    const data = await compressAvatar(file)
    const res = await updateAvatarApi(data)
    avatar.value = (res.data && res.data.avatar) || data
    updateSessionAvatar(avatar.value)
    show('头像已更换并保存', 'ok')
  } catch (e) {
    show(e.message || '头像保存失败，请稍后重试', 'err')
  } finally {
    avatarSaving.value = false
  }
}

async function resetAvatar() {
  if (avatarSaving.value) return
  avatarSaving.value = true
  try {
    await removeAvatarApi()
    avatar.value = ''
    updateSessionAvatar('')
    show('已恢复默认头像', 'ok')
  } catch (e) {
    show(e.message || '恢复失败，请稍后重试', 'err')
  } finally {
    avatarSaving.value = false
  }
}

/* ===== 数据加载 ===== */
async function loadSummary() {
  const res = await summaryApi()
  summary.value = res.data || {}
  badges.value = (res.data && res.data.badges) || []
  const me = res.data || {}
  nickname.value = me.nickname || me.username || nickname.value
  avatarChar.value = (nickname.value || '荒')[0]
  avatar.value = me.avatar || ''
}

async function loadLists() {
  const [qs, rs, bp] = await Promise.all([myQuestsApi(), myRealmsApi(), myBackpackApi()])
  quests.value = qs.data || []
  realms.value = rs.data || []
  backpack.value = bp.data || []
}

function reload() {
  loading.value = true
  loadError.value = ''
  Promise.all([loadSummary(), loadLists()])
    .catch((e) => { loadError.value = e.message || '加载失败，请确认后端服务已启动' })
    .finally(() => { loading.value = false })
}

/* ===== 展示辅助 ===== */
function glyphStyle(grade) {
  const c = GRADE_COLORS[grade] || '#b3a684'
  return { color: c, background: `${c}18`, border: `1px solid ${c}33`, boxShadow: `0 0 14px ${c}22` }
}
function itemCover(id) {
  return id ? `/shop/${id}.jpg` : ''
}
function questCover(id) {
  return id ? `/quest/${id}.jpg` : ''
}
function realmCover(id) {
  return id ? `/realm/${id}.jpg` : ''
}

function pointsStyle(grade) {
  const c = GRADE_COLORS[grade] || '#b3a684'
  return { color: c, textShadow: `0 0 12px ${c}66` }
}

const tierChipStyle = computed(() => ({
  color: 'var(--gold)',
  border: '1px solid rgba(255,224,138,.45)',
  background: 'rgba(255,224,138,.1)',
  boxShadow: '0 0 16px rgba(255,224,138,.2)'
}))

const tierNameStyle = computed(() => ({
  textShadow: '0 0 20px rgba(255,224,138,.45)'
}))

function fmtTime(t) {
  if (!t) return '—'
  return String(t).replace('T', ' ').slice(0, 16)
}

/* ===== 时钟 + 登录态校验 ===== */
function tick() {
  const d = new Date()
  const p = (n) => String(n).padStart(2, '0')
  clock.value = `${d.getFullYear()}.${p(d.getMonth() + 1)}.${p(d.getDate())} ${p(d.getHours())}:${p(d.getMinutes())}:${p(d.getSeconds())}`
}

onMounted(async () => {
  tick()
  timer = setInterval(tick, 1000)

  // 用 token 向后端校验登录态，失效则退回登录页
  const me = await fetchMe()
  if (!me) {
    logout()
    router.push('/login')
    return
  }
  nickname.value = me.nickname || me.username || nickname.value
  avatarChar.value = (nickname.value || '荒')[0]

  reload()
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
const goBattle = () => router.push('/battle')
const goDaily = () => router.push('/daily')
const goLogout = () => { logout(); router.push('/login') }
</script>

<style scoped>
/* ===== 主体壳层（与悬赏榜同款滚动布局） ===== */
.profile-shell{
  position:fixed;inset:0;z-index:2;
  overflow-y:auto;overflow-x:hidden;
  padding:100px 18px 46px;
  scrollbar-width:thin;scrollbar-color:rgba(255,214,130,.25) transparent;
}
.profile-shell::-webkit-scrollbar{width:6px}
.profile-shell::-webkit-scrollbar-thumb{background:rgba(255,214,130,.25);border-radius:3px}
.topnav .spacer{flex:1}

/* 导航栏积分徽章 */
.points-chip{
  display:inline-flex;align-items:center;gap:4px;
  padding:4px 12px;border-radius:999px;font-size:12px;font-weight:700;
  color:var(--gold);background:rgba(255,224,138,.1);border:1px solid rgba(255,224,138,.35);
  letter-spacing:1px;white-space:nowrap;
}

/* ===== 首屏名帖 ===== */
.profile-hero{
  max-width:1120px;margin:0 auto 22px;text-align:center;
  padding:40px 22px 26px;position:relative;
}
.hero-deco{
  position:absolute;top:2px;left:50%;transform:translateX(-50%);
  font-size:64px;font-weight:800;letter-spacing:18px;white-space:nowrap;
  color:rgba(255,224,138,.06);pointer-events:none;user-select:none;
}
.id-card{
  display:inline-flex;align-items:center;gap:22px;text-align:left;
  padding:26px 40px 26px 26px;border-radius:20px;
  background:var(--panel);border:1px solid var(--panel-line);
  backdrop-filter:blur(14px) saturate(140%);
  -webkit-backdrop-filter:blur(14px) saturate(140%);
  box-shadow:var(--shadow);
}
.avatar-ring{
  width:86px;height:86px;flex:none;border-radius:50%;position:relative;
  padding:3px;cursor:pointer;
  background:conic-gradient(from 120deg,var(--gold),rgba(140,232,184,.5),var(--gold));
}
.avatar-ring.uploading{opacity:.65;cursor:wait}
.avatar-big{
  width:100%;height:100%;border-radius:50%;object-fit:cover;
  display:flex;align-items:center;justify-content:center;
  font-size:36px;font-weight:800;color:var(--gold);
  background:rgba(26,21,12,.92);
}
.avatar-edit{
  position:absolute;left:50%;bottom:-9px;transform:translateX(-50%);
  white-space:nowrap;border:1px solid rgba(255,224,138,.5);border-radius:999px;
  padding:3px 10px;font-size:11px;color:var(--gold);cursor:pointer;
  background:#241c0e;box-shadow:0 3px 12px rgba(0,0,0,.4);
}
.avatar-edit:hover{border-color:var(--gold);background:#342814}
.avatar-file{display:none}
.avatar-reset{
  border:0;background:transparent;color:var(--muted);font-size:11px;
  cursor:pointer;padding:4px 2px;white-space:nowrap;
}
.avatar-reset:hover{color:var(--gold)}
.id-info h2{
  font-size:24px;letter-spacing:4px;font-weight:800;
  background:linear-gradient(90deg,#fff,var(--gold));
  -webkit-background-clip:text;background-clip:text;color:transparent;
}
.id-meta{margin-top:6px;font-size:12px;color:var(--muted);letter-spacing:1px;display:flex;gap:8px;align-items:center}
.id-meta i{opacity:.5;font-style:normal}
.id-chips{display:flex;gap:10px;margin-top:12px}
.tier-chip,.stat-chip{
  display:inline-flex;align-items:center;gap:4px;
  padding:4px 14px;border-radius:999px;font-size:12px;font-weight:700;letter-spacing:2px;
}
.stat-chip{color:var(--cyan);border:1px solid rgba(140,232,184,.4);background:rgba(140,232,184,.08)}
.stat-chip.spent{color:#ffb49a;border-color:rgba(255,157,122,.4);background:rgba(255,157,122,.08)}
.stat-chip.power{color:#ffb49a;border-color:rgba(255,157,122,.45);background:rgba(255,157,122,.1);text-shadow:0 0 10px rgba(255,157,122,.35)}

/* ===== 统计条 ===== */
.stat-zone{
  max-width:1120px;margin:0 auto 20px;
  display:grid;grid-template-columns:repeat(auto-fit,minmax(160px,1fr));gap:14px;
}
.stat-card{
  padding:16px 18px;border-radius:14px;text-align:center;
  background:var(--panel);border:1px solid var(--panel-line);
  backdrop-filter:blur(12px);-webkit-backdrop-filter:blur(12px);
}
.stat-card b{
  display:block;font-size:24px;font-weight:800;
  background:linear-gradient(90deg,#fff,var(--gold));
  -webkit-background-clip:text;background-clip:text;color:transparent;
}
.stat-card.jade b{background:linear-gradient(90deg,#fff,var(--cyan));-webkit-background-clip:text;background-clip:text}
.stat-card.violet b{background:linear-gradient(90deg,#fff,#c9a7ff);-webkit-background-clip:text;background-clip:text}
.stat-card.power{border-color:rgba(255,157,122,.4)}
.stat-card.power b{background:linear-gradient(90deg,#fff,#ff9d7a);-webkit-background-clip:text;background-clip:text}
.badge-total{font-style:normal;font-size:13px;opacity:.55;margin-left:2px}
.stat-card span{display:block;margin-top:4px;font-size:12px;color:var(--muted);letter-spacing:2px}

/* ===== 双列布局 ===== */
.columns{
  max-width:1120px;margin:0 auto;
  display:grid;grid-template-columns:360px 1fr;gap:18px;align-items:start;
}
.col-left,.col-right{display:flex;flex-direction:column;gap:18px;min-width:0}

/* 面板容器（width:100% 覆盖全局 .panel 的 420px 定宽，避免压到右列） */
.panel{
  width:100%;
  padding:20px 20px 18px;border-radius:var(--radius);
  background:var(--panel);border:1px solid var(--panel-line);
  box-shadow:var(--shadow);
  backdrop-filter:blur(14px) saturate(140%);
  -webkit-backdrop-filter:blur(14px) saturate(140%);
}
.panel-title{
  font-size:14px;letter-spacing:3px;font-weight:700;color:var(--gold);
  margin-bottom:14px;
}

/* ===== 修炼境界 ===== */
.tier-now{display:flex;align-items:baseline;gap:12px;flex-wrap:wrap;margin-bottom:12px}
.tier-name{
  font-size:34px;font-weight:800;letter-spacing:6px;
  background:linear-gradient(90deg,#fff,var(--gold));
  -webkit-background-clip:text;background-clip:text;color:transparent;
}
.tier-sub{font-size:12px;color:var(--muted);letter-spacing:1px}
.tier-bar{
  height:12px;border-radius:999px;overflow:hidden;
  background:rgba(255,255,255,.06);border:1px solid rgba(255,214,130,.18);
}
.tier-fill{
  height:100%;border-radius:999px;
  background:linear-gradient(90deg,var(--gold),var(--gold-2));
  box-shadow:0 0 14px rgba(224,168,60,.5);
  transition:width .8s cubic-bezier(.22,1,.36,1);
}
.tier-scale{
  display:flex;justify-content:space-between;margin-top:8px;
  font-size:11px;color:var(--muted);letter-spacing:1px;
}
.tier-note{
  margin-top:14px;padding-top:12px;border-top:1px dashed rgba(255,214,130,.16);
  font-size:11.5px;line-height:1.85;color:rgba(179,166,132,.85);letter-spacing:.5px;
}
.tier-go{
  display:inline-block;margin-top:10px;padding:6px 14px;border-radius:9px;cursor:pointer;
  font-family:inherit;font-size:11.5px;letter-spacing:1px;font-weight:700;color:var(--gold);
  background:rgba(255,224,138,.08);border:1px solid rgba(255,224,138,.38);transition:.2s;
}
.tier-go:hover{background:rgba(255,224,138,.18);box-shadow:0 0 14px rgba(255,224,138,.25)}

/* ===== 成就徽章 ===== */
.badge-grid{display:grid;grid-template-columns:repeat(2,1fr);gap:12px}
.badge-item{
  padding:14px 12px;border-radius:14px;text-align:center;
  background:rgba(255,224,138,.06);border:1px solid rgba(255,224,138,.3);
  transition:.25s;
}
.badge-item:hover{transform:translateY(-2px);box-shadow:0 10px 24px rgba(255,224,138,.12)}
.badge-item .badge-icon{display:block;font-size:26px;margin-bottom:6px;filter:drop-shadow(0 0 8px rgba(255,224,138,.5))}
.badge-item b{display:block;font-size:13px;letter-spacing:2px;color:var(--gold)}
.badge-item p{margin-top:5px;font-size:11px;color:var(--muted);letter-spacing:.5px}
.badge-item.locked{background:rgba(255,255,255,.03);border-color:rgba(255,255,255,.08)}
.badge-item.locked .badge-icon{filter:grayscale(1) opacity(.4)}
.badge-item.locked b{color:var(--muted)}

/* ===== 页签行 ===== */
.tab-row{display:flex;gap:8px;flex-wrap:wrap;margin-bottom:14px}
.tab-btn{
  padding:7px 16px;border-radius:999px;cursor:pointer;font-size:12.5px;
  color:var(--muted);background:rgba(255,255,255,.04);
  border:1px solid rgba(255,214,130,.16);
  transition:border-color .25s, box-shadow .25s, color .25s, background .25s;
}
.tab-btn .cnt{
  margin-left:6px;font-size:11px;opacity:.75;
  padding:1px 6px;border-radius:999px;background:rgba(255,255,255,.06);
}
.tab-btn:hover{color:var(--text);background:rgba(255,255,255,.07)}
.tab-btn.active{
  color:var(--gold);background:rgba(255,224,138,.1);
  border-color:rgba(255,224,138,.45);
  box-shadow:0 0 14px rgba(255,224,138,.15);
}

/* ===== 列表项 ===== */
.list-zone{display:flex;flex-direction:column;gap:10px;max-height:520px;overflow-y:auto;padding-right:4px;scrollbar-width:thin;scrollbar-color:rgba(255,214,130,.25) transparent}
.list-zone::-webkit-scrollbar{width:5px}
.list-zone::-webkit-scrollbar-thumb{background:rgba(255,214,130,.25);border-radius:3px}
.line-item{
  display:flex;align-items:center;gap:14px;
  padding:12px 14px;border-radius:14px;cursor:pointer;
  background:rgba(255,255,255,.03);border:1px solid rgba(255,214,130,.1);
  transition:border-color .25s, transform .25s;
  animation:lineIn .4s both;
}
@keyframes lineIn{from{opacity:0;transform:translateY(8px)}to{opacity:1;transform:none}}
.line-item:hover{border-color:rgba(255,224,138,.4);transform:translateX(3px)}
.line-item .glyph{
  width:44px;height:44px;flex:none;border-radius:12px;
  display:flex;align-items:center;justify-content:center;font-size:22px;user-select:none;
}
.line-cover{position:relative;overflow:hidden}
.line-cover .fallback{position:absolute;inset:0;display:flex;align-items:center;justify-content:center}
.line-cover img{position:absolute;inset:0;width:100%;height:100%;object-fit:cover;z-index:1}
.line-main{flex:1;min-width:0}
.line-main b{
  display:block;font-size:14px;letter-spacing:1.5px;font-weight:700;
  white-space:nowrap;overflow:hidden;text-overflow:ellipsis;
}
.line-sub{display:block;margin-top:4px;font-size:11.5px;color:var(--muted);letter-spacing:.5px}
.line-points{font-size:17px;font-weight:800;white-space:nowrap;flex:none}
.line-time{font-size:11px;color:var(--muted);white-space:nowrap;flex:none;letter-spacing:.5px}
.act-tag{
  padding:3px 10px;border-radius:999px;font-size:11px;flex:none;
  color:#c9a7ff;border:1px solid rgba(201,167,255,.4);background:rgba(201,167,255,.08);
  letter-spacing:1px;
}
.status-tag{
  padding:3px 10px;border-radius:999px;font-size:11px;flex:none;letter-spacing:1px;
  border:1px solid transparent;
}
.status-tag.pending{
  color:var(--gold);border-color:rgba(255,224,138,.4);background:rgba(255,224,138,.08);
}
.mini-empty{padding:34px 10px;text-align:center;font-size:13px;color:var(--muted);letter-spacing:1px}
.mini-empty a{color:var(--gold);cursor:pointer;text-decoration:underline dotted}

/* ===== 我的背包 ===== */
.bag-cnt{
  margin-left:6px;padding:1px 8px;border-radius:999px;font-size:11px;font-weight:700;
  color:#1a1305;background:linear-gradient(135deg,var(--gold),var(--gold-2));
}
.bag-spent{
  font-size:11.5px;color:var(--gold);white-space:nowrap;flex:none;letter-spacing:.5px;
}
.bag-item{cursor:default}
.bag-item.equipped{border-color:rgba(255,157,122,.45);background:rgba(255,157,122,.05)}
.bag-equip-tag{
  margin-left:8px;padding:1px 8px;border-radius:999px;font-size:10.5px;font-weight:700;
  color:#ff9d7a;border:1px solid rgba(255,157,122,.5);background:rgba(255,157,122,.12);
  vertical-align:1px;letter-spacing:1px;
}
.effect-text{font-style:normal;color:#8ce8b8}
.bag-use{
  flex:none;padding:7px 16px;border-radius:10px;cursor:pointer;
  font-family:inherit;font-size:12px;font-weight:700;letter-spacing:2px;
  color:#1a1305;background:linear-gradient(135deg,var(--gold),var(--gold-2));
  border:none;transition:.2s;
}
.bag-use:hover:not(:disabled){box-shadow:0 0 16px rgba(255,214,130,.5);transform:translateY(-1px)}
.bag-use:disabled{opacity:.45;cursor:not-allowed}
.bag-tip{
  padding-top:10px;border-top:1px dashed rgba(255,214,130,.16);
  font-size:11px;color:rgba(179,166,132,.8);letter-spacing:.5px;
}

/* ===== 错误 / 空状态 ===== */
.empty-box{
  max-width:1120px;margin:30px auto;padding:60px 20px;text-align:center;
  color:var(--muted);letter-spacing:2px;font-size:13px;
  background:var(--panel);border:1px solid var(--panel-line);border-radius:var(--radius);
}
.empty-box .big{display:block;font-size:34px;margin-bottom:12px;color:var(--gold)}
.retry-row{margin-top:14px}

/* ===== 响应式 ===== */
@media (max-width:900px){
  .columns{grid-template-columns:1fr}
}
@media (max-width:640px){
  .profile-shell{padding-top:88px}
  .id-card{flex-direction:column;text-align:center;padding:22px}
  .id-meta{justify-content:center}
  .id-chips{justify-content:center}
  .stat-zone{grid-template-columns:repeat(2,1fr)}
  .badge-grid{grid-template-columns:repeat(2,1fr)}
}
</style>
