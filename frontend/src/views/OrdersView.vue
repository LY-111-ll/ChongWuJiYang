<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { api } from '../api'
import { hostConversations } from '../chat'
import { navigate } from '../router'
import { notify } from '../store'
import { familyPhoto, petPhoto, getPhoto, previewFile, uploadPhoto } from '../photos'
import PageHero from '../components/PageHero.vue'

const viewTab = ref('orders') // orders | services
const orders = ref([])
const families = ref([])
const pets = ref([])
const mine = ref([])
const loading = ref(true)
const mineLoading = ref(false)
const filter = ref('ALL')
const serviceFilter = ref('ALL')

const editOpen = ref(false)
const editing = ref(null)
const form = ref({ name: '', address: '', description: '', capacity: 2, pricePerDay: 80 })
const homeFile = ref(null)
const homePreview = ref('')

const filtered = () => filter.value === 'ALL' ? orders.value : orders.value.filter(o => o.status === filter.value)

const visibleServices = computed(() => mine.value.filter(f =>
  serviceFilter.value === 'ALL' || f.status === serviceFilter.value))

const serviceStats = computed(() => ({
  total: mine.value.length,
  active: mine.value.filter(f => f.status === 'ACTIVE').length,
  pending: mine.value.filter(f => f.status === 'PENDING').length,
  rejected: mine.value.filter(f => ['REJECTED', 'PAUSED'].includes(f.status)).length,
}))

const conversations = computed(() => hostConversations())
function consultOf(familyId) {
  const list = conversations.value.filter(c => String(c.familyId) === String(familyId))
  return { count: list.length, unread: list.reduce((sum, c) => sum + (c.hostUnread || 0), 0) }
}

async function loadOrders() {
  loading.value = true
  try {
    const [orderList, familyList, petList] = await Promise.all([
      api.get('/api/foster-orders'),
      api.get('/api/foster-families'),
      api.get('/api/pets').catch(() => []),
    ])
    orders.value = orderList
    families.value = familyList
    pets.value = petList
  } catch (e) { notify(e.message, 'error') } finally { loading.value = false }
}

async function loadMine() {
  mineLoading.value = true
  try {
    mine.value = await api.get('/api/foster-families/mine')
  } catch (e) { notify(e.message, 'error') } finally { mineLoading.value = false }
}

onMounted(loadOrders)
watch(viewTab, (tab) => { if (tab === 'services' && !mine.value.length) loadMine() })

async function action(order, act) {
  try {
    const updated = await api.post(`/api/foster-orders/${order.id}/${act}`)
    orders.value = orders.value.map(o => o.id === updated.id ? updated : o)
    notify('订单状态已更新', 'success')
  } catch (e) { notify(e.message, 'error') }
}

function openEdit(family) {
  editing.value = family
  form.value = {
    name: family.name, address: family.address, description: family.description || '',
    capacity: family.capacity, pricePerDay: family.pricePerDay,
  }
  homeFile.value = null
  homePreview.value = getPhoto('home', family.id) || familyPhoto(family)
  editOpen.value = true
}

function onPhotoChange(event) {
  const file = event.target.files?.[0] || null
  homeFile.value = file
  homePreview.value = file ? previewFile(file) : (editing.value ? familyPhoto(editing.value) : '')
}

async function saveEdit() {
  if (!form.value.name.trim() || !form.value.address.trim()) {
    notify('请填写服务名称和地址', 'warn'); return
  }
  try {
    const saved = await api.put('/api/foster-families/' + editing.value.id, form.value)
    if (homeFile.value) await uploadPhoto('home', saved.id, homeFile.value)
    mine.value = mine.value.map(f => f.id === saved.id ? { ...f, ...saved } : f)
    notify('寄养服务已更新', 'success')
    editOpen.value = false
  } catch (e) { notify(e.message, 'error') }
}

function openChats(family) { navigate('/messages?mode=host&family=' + family.id) }

function nameOf(list, id) {
  return list.find(x => x.id === id)?.name || '#' + id
}
function statusLabel(status) {
  return ({ PENDING: '待接单', ACCEPTED: '已接单', IN_PROGRESS: '寄养中', COMPLETED: '已完成', CANCELLED: '已取消' })[status] || status
}
function serviceStatus(status) {
  return ({ ACTIVE: '已上线', PENDING: '待审核', REJECTED: '未通过', PAUSED: '暂停中' })[status] || status
}
function money(v) { return '¥' + Number(v || 0).toFixed(2) }
</script>

<template>
  <PageHero kicker="每一次照护都有迹可循" title="寄养订单" description="跟进订单状态，也可以管理自己发布的寄养服务和收到的咨询。">
    <button class="button ghost" type="button" @click="navigate('/foster')">+ 发布寄养服务</button>
    <button class="button" type="button" @click="navigate('/foster')">+ 新建寄养订单</button>
  </PageHero>

  <section class="section-wrap page-body">
    <div class="view-tabs">
      <button :class="{ active: viewTab === 'orders' }" @click="viewTab = 'orders'">我的订单</button>
      <button :class="{ active: viewTab === 'services' }" @click="viewTab = 'services'">
        已发布寄养服务 <span v-if="serviceStats.pending" class="tab-count">{{ serviceStats.pending }}</span>
      </button>
    </div>

    <!-- 我的订单 -->
    <template v-if="viewTab === 'orders'">
      <div class="toolbar">
        <div class="tabs">
          <button v-for="s in ['ALL','PENDING','ACCEPTED','IN_PROGRESS','COMPLETED','CANCELLED']" :key="s" :class="{ active: filter === s }" @click="filter = s">
            {{ s === 'ALL' ? '全部' : statusLabel(s) }}
          </button>
        </div>
        <span class="result-count">{{ filtered().length }} 个订单</span>
      </div>

      <div v-if="loading" class="empty-state">正在加载订单…</div>
      <div v-else-if="!filtered().length" class="empty-state">暂无该状态的订单。<button class="inline-link" @click="navigate('/foster')">去找寄养家庭</button></div>
      <div v-else class="order-list">
        <article v-for="order in filtered()" :key="order.id" class="order-card">
          <div class="order-head">
            <div><strong>订单号 {{ order.orderNo }}</strong><span class="muted"> · 创建于 {{ (order.createdAt || '').slice(0, 10) }}</span></div>
            <span class="tag" :class="order.status.toLowerCase()">{{ statusLabel(order.status) }}</span>
          </div>
          <div class="order-body">
            <div class="order-entity"><small>宠物</small><strong><img :src="petPhoto(pets.find(p => p.id === order.petId))" alt="" @error="e => e.target.style.display = 'none'" />{{ nameOf(pets, order.petId) }}</strong></div>
            <div class="order-entity"><small>寄养家庭</small><strong><img :src="familyPhoto(families.find(f => f.id === order.familyId))" alt="" @error="e => e.target.style.display = 'none'" />{{ nameOf(families, order.familyId) }}</strong></div>
            <div><small>寄养日期</small><strong>{{ order.startDate }} → {{ order.endDate }}</strong></div>
            <div><small>订单金额</small><strong>{{ money(order.totalAmount) }}</strong></div>
          </div>
          <p v-if="order.specialRequirements" class="order-note">特别要求：{{ order.specialRequirements }}</p>
          <div class="order-actions">
            <button v-if="order.status === 'PENDING'" class="button ghost small" @click="action(order, 'cancel')">取消订单</button>
            <button v-if="order.status === 'PENDING'" class="button small" @click="action(order, 'accept')">接单</button>
            <button v-if="order.status === 'ACCEPTED'" class="button small" @click="action(order, 'start')">开始寄养</button>
            <button v-if="order.status === 'IN_PROGRESS'" class="button small" @click="action(order, 'complete')">完成订单</button>
          </div>
        </article>
      </div>
    </template>

    <!-- 已发布寄养服务 -->
    <template v-else>
      <div class="published-stats">
        <div><strong>{{ serviceStats.total }}</strong><span>发布总数</span></div>
        <div><strong>{{ serviceStats.active }}</strong><span>已上线</span></div>
        <div><strong>{{ serviceStats.pending }}</strong><span>待审核</span></div>
        <div><strong>{{ serviceStats.rejected }}</strong><span>未通过 / 暂停</span></div>
      </div>
      <div class="toolbar">
        <div class="tabs">
          <button v-for="s in ['ALL','ACTIVE','PENDING','REJECTED','PAUSED']" :key="s" :class="{ active: serviceFilter === s }" @click="serviceFilter = s">
            {{ { ALL: '全部', ACTIVE: '已上线', PENDING: '待审核', REJECTED: '未通过', PAUSED: '暂停中' }[s] }}
          </button>
        </div>
        <span class="result-count">{{ visibleServices.length }} 个服务</span>
      </div>

      <div v-if="mineLoading" class="empty-state">正在加载已发布的服务…</div>
      <div v-else-if="!visibleServices.length" class="empty-state">
        {{ mine.length ? '没有该状态的服务。' : '你还没有发布寄养服务。' }}
        <button class="inline-link" @click="navigate('/foster')">去发布一个</button>
      </div>
      <div v-else class="card-grid">
        <article v-for="f in visibleServices" :key="f.id" class="data-card published-card">
          <div class="card-photo"><img :src="familyPhoto(f)" :alt="f.name + '的家庭环境'" loading="lazy" @error="e => e.target.style.display = 'none'" /></div>
          <div class="card-top"><span class="tag" :class="f.status.toLowerCase()">{{ serviceStatus(f.status) }}</span><span class="card-id">#{{ f.id }}</span></div>
          <h3>{{ f.name }}</h3>
          <p class="muted">📍 {{ f.address }}</p>
          <p class="card-desc">{{ f.description || '还没有填写服务介绍。' }}</p>
          <div class="card-meta"><span>可接待 {{ f.capacity }} 只</span><strong>¥{{ Number(f.pricePerDay).toFixed(0) }}/天</strong></div>
          <div class="published-consult">
            <span>收到的咨询 <b>{{ consultOf(f.id).count }}</b> 条</span>
            <span v-if="consultOf(f.id).unread" class="consult-badge">{{ consultOf(f.id).unread }} 条未读</span>
          </div>
          <div class="card-actions">
            <button class="button ghost small" @click="navigate('/foster/' + f.id)">查看详情</button>
            <button class="button ghost small" @click="openEdit(f)">编辑</button>
            <button class="button small" @click="openChats(f)">查看咨询</button>
          </div>
        </article>
      </div>
    </template>
  </section>

  <div v-if="editOpen" class="modal-backdrop" @click.self="editOpen = false">
    <div class="modal">
      <div class="modal-head"><h2>编辑寄养服务</h2><button class="icon-btn" @click="editOpen = false">✕</button></div>
      <label class="field"><span>服务名称</span><input v-model="form.name" class="input" maxlength="150" /></label>
      <label class="field"><span>服务地址</span><input v-model="form.address" class="input" maxlength="500" /></label>
      <label class="field"><span>服务介绍</span><textarea v-model="form.description" class="input" rows="3" /></label>
      <div class="field-row">
        <label class="field"><span>可接待数量</span><input v-model.number="form.capacity" class="input" type="number" min="1" /></label>
        <label class="field"><span>每日价格（元）</span><input v-model.number="form.pricePerDay" class="input" type="number" min="0" step="0.01" /></label>
      </div>
      <label class="field photo-field"><span>家庭环境照片</span>
        <span class="photo-picker"><img v-if="homePreview" :src="homePreview" alt="家庭环境预览" class="photo-picker-preview" /><span v-else class="photo-picker-empty">🏠 选择家庭环境照片</span><input type="file" accept="image/*" class="photo-file-input" @change="onPhotoChange" /></span>
      </label>
      <div class="modal-actions"><button class="button ghost" @click="editOpen = false">取消</button><button class="button" @click="saveEdit">保存修改</button></div>
    </div>
  </div>
</template>
