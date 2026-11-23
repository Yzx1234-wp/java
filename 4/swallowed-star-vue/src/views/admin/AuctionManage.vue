<template>
  <div>
    <div class="adm-page-head">
      <h2>拍卖专场</h2>
      <p>共 {{ total }} 件拍品 · 数据同步展示于前台「拍卖行」 · 成交价计入积分账本并进入修士背包</p>
      <span class="grow"></span>
      <button class="adm-btn gold" type="button" @click="openCreate">+ 上新拍品</button>
    </div>

    <div class="adm-toolbar">
      <input
        v-model="query.keyword"
        class="adm-ipt search"
        type="text"
        placeholder="搜索拍品名称…"
        maxlength="40"
        @keyup.enter="load()"
      >
      <select v-model="query.status" class="adm-ipt sel" @change="load()">
        <option value="">全部状态</option>
        <option value="ACTIVE">竞拍中</option>
        <option value="SETTLED">已成交</option>
        <option value="FAILED">流拍</option>
      </select>
      <button class="adm-btn" type="button" @click="load()">查 询</button>
      <button class="adm-btn" type="button" @click="reset">重 置</button>
    </div>

    <AdminTable
      v-model:page="page"
      :columns="columns"
      :rows="pageRows"
      :loading="loading"
      empty-text="还没有拍品，点右上角「上新拍品」开一场拍卖"
      :page-size="PAGE_SIZE"
      :total="total"
      :page-count="pageCount"
    >
      <template #col-glyph="{ row }"><span class="adm-glyph">{{ row.glyph || '✦' }}</span></template>
      <template #col-name="{ row }">
        <span class="adm-name" :title="row.itemName">
          {{ row.itemName }}
          <small>{{ row.grade || '—' }}</small>
        </span>
      </template>
      <template #col-category="{ row }">
        <span class="adm-tag" :style="catStyle(row.category)">{{ row.category }}</span>
      </template>
      <template #col-priceInfo="{ row }">
        <span>
          <b style="color:var(--gold)">{{ row.currentPrice ?? row.startPrice ?? 0 }}</b>
          <small class="adm-muted" style="display:block">
            {{ row.currentPrice != null ? '当前价' : '起拍 ' + (row.startPrice || 0) }} · 幅度 {{ row.stepPrice || 0 }}
          </small>
        </span>
      </template>
      <template #col-bidInfo="{ row }">
        <span>
          {{ row.bidCount || 0 }} 次出价
          <small class="adm-muted" style="display:block">
            {{ row.topUser ? '领先 ' + row.topUser : '暂无出价' }}
          </small>
        </span>
      </template>
      <template #col-endAt="{ row }">
        <span>
          {{ fmtTime(row.endAt) }}
          <small class="adm-muted" style="display:block">{{ fmtTime(row.settledAt) || '—' }}</small>
        </span>
      </template>
      <template #col-status="{ row }">
        <button class="adm-pill" :class="statusCls(row.status)" type="button" disabled>
          {{ statusLabel(row.status) }}
        </button>
      </template>
      <template #actions="{ row }">
        <button v-if="row.status === 'ACTIVE'" class="adm-op" type="button" @click="askClose(row)">截拍</button>
        <button v-if="!(row.bidCount > 0)" class="adm-op del" type="button" @click="askDelete(row)">删除</button>
      </template>
    </AdminTable>

    <AdminFormModal
      :open="showForm"
      title="上新拍品"
      :fields="fields"
      :initial="form"
      :saving="saving"
      @submit="save"
      @cancel="showForm = false"
    />

    <AdminConfirm
      :open="!!closing"
      title="立即截拍"
      :message="closing ? `确定现在对拍品「<b>${closing.itemName}</b>」落槌截拍吗？<br><span class='warn'>有出价则当场成交（积分实扣并进入得主背包），无出价则流拍。</span>` : ''"
      confirm-text="落槌截拍"
      danger
      :loading="saving"
      @confirm="doClose"
      @cancel="closing = null"
    />

    <AdminConfirm
      :open="!!deleting"
      title="删除拍品"
      :message="deleting ? `确定删除拍品「<b>${deleting.itemName}</b>」（#${deleting.id}）吗？<br><span class='warn'>仅无出价记录的拍品可删，此操作不可恢复。</span>` : ''"
      confirm-text="确认删除"
      danger
      :loading="saving"
      @confirm="doDelete"
      @cancel="deleting = null"
    />
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import AdminTable from './components/AdminTable.vue'
import AdminFormModal from './components/AdminFormModal.vue'
import AdminConfirm from './components/AdminConfirm.vue'
import { useCrudPage } from './composables/useCrudPage.js'
import { auctionApi } from '../../api/admin.js'
import { useToast } from '../../composables/useToast.js'

const CATEGORIES = ['丹药', '法宝', '武器', '高级功法']
const GRADES = ['绝世', '绝顶', '一流', '上乘', '中乘']
const PAGE_SIZE = 10
const CAT_COLORS = { 丹药: '#8ce8b8', 法宝: '#c9a3ff', 武器: '#ff9d7a', 高级功法: '#ffe08a' }

const { show } = useToast()
const {
  loading, page, pageCount, pageRows, total, query,
  load, reset, fail
} = useCrudPage({ list: auctionApi.list, pageSize: PAGE_SIZE, filters: ['keyword', 'status'] })

const columns = [
  { key: 'glyph', label: '图标', width: '52px' },
  { key: 'name', label: '拍品' },
  { key: 'category', label: '分类', width: '86px' },
  { key: 'priceInfo', label: '起拍 / 当前价', width: '120px' },
  { key: 'bidInfo', label: '出价', width: '110px' },
  { key: 'endAt', label: '截拍 / 结算', width: '150px' },
  { key: 'status', label: '状态', width: '88px' }
]

const fields = [
  { key: 'itemName', label: '拍品名称', type: 'text', required: true, maxlength: 50, placeholder: '如 星辰剑（可从宝库商品名取）' },
  { key: 'category', label: '分类', type: 'select', required: true, options: CATEGORIES.map(c => ({ value: c, label: c })) },
  { key: 'grade', label: '品阶', type: 'select', required: true, options: GRADES.map(g => ({ value: g, label: g })) },
  { key: 'startPrice', label: '起拍价', type: 'number', min: 1, max: 100000, step: 10, hint: '首次出价不得低于起拍价' },
  { key: 'stepPrice', label: '加价幅度', type: 'number', min: 1, max: 10000, step: 5, hint: '每次出价至少加这么多积分' },
  { key: 'durationMinutes', label: '拍卖时长（分钟）', type: 'number', min: 1, max: 4320, step: 10, hint: '上新即开拍，到点自动结算' },
  { key: 'glyph', label: '卡面图标', type: 'text', maxlength: 4, placeholder: '如 💊 ⚔ 🗡' },
  { key: 'desc', label: '拍品简介', type: 'textarea', maxlength: 300, placeholder: '展示在拍品卡片上的简介' }
]

const showForm = ref(false)
const saving = ref(false)
const closing = ref(null)
const deleting = ref(null)
const form = reactive({})

onMounted(load)

function openCreate() {
  Object.keys(form).forEach(k => delete form[k])
  Object.assign(form, {
    itemName: '', category: '', grade: '',
    startPrice: 100, stepPrice: 10, durationMinutes: 120,
    glyph: '', desc: ''
  })
  showForm.value = true
}

async function save(data) {
  const payload = {
    itemName: (data.itemName || '').trim(),
    category: data.category,
    grade: data.grade,
    startPrice: data.startPrice === '' || data.startPrice === null ? 100 : Number(data.startPrice),
    stepPrice: data.stepPrice === '' || data.stepPrice === null ? 10 : Number(data.stepPrice),
    durationMinutes: data.durationMinutes === '' || data.durationMinutes === null ? 120 : Number(data.durationMinutes),
    glyph: (data.glyph || '').trim(),
    desc: (data.desc || '').trim()
  }
  saving.value = true
  try {
    await auctionApi.create(payload)
    show('拍品已上新，竞拍开始', 'ok')
    showForm.value = false
    load(true)
  } catch (e) {
    fail(e, '上新失败')
  } finally {
    saving.value = false
  }
}

function askClose(row) {
  closing.value = row
}

async function doClose() {
  if (!closing.value) return
  saving.value = true
  try {
    const res = await auctionApi.close(closing.value.id)
    const lot = res.data || {}
    show(lot.winner
      ? `已成交：${lot.winner} 以 ${lot.settlePrice} 积分拍得「${lot.itemName}」`
      : `「${lot.itemName}」无人出价，已流拍`, 'ok')
    closing.value = null
    load(true)
  } catch (e) {
    fail(e, '截拍失败')
  } finally {
    saving.value = false
  }
}

function askDelete(row) {
  deleting.value = row
}

async function doDelete() {
  if (!deleting.value) return
  saving.value = true
  try {
    await auctionApi.remove(deleting.value.id)
    show('拍品已删除', 'ok')
    deleting.value = null
    load(true)
  } catch (e) {
    fail(e, '删除失败')
  } finally {
    saving.value = false
  }
}

function statusLabel(s) {
  return { ACTIVE: '竞拍中', SETTLED: '已成交', FAILED: '流拍' }[s] || s
}
function statusCls(s) {
  return { ACTIVE: 'on', SETTLED: 'gold', FAILED: 'off' }[s] || 'off'
}
function catStyle(cat) {
  const c = CAT_COLORS[cat] || '#ffe08a'
  return { color: c, borderColor: c + '66', background: c + '18' }
}
function fmtTime(t) {
  return t ? String(t).replace('T', ' ').slice(0, 16) : ''
}
</script>
