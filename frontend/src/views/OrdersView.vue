<script setup>
import { onMounted, ref } from 'vue'
import { api } from '../api'
import { navigate } from '../router'
import { notify } from '../store'
import { familyPhoto, petPhoto } from '../photos'
import PageHero from '../components/PageHero.vue'

const orders = ref([])
const families = ref([])
const pets = ref([])
const loading = ref(true)
const filter = ref('ALL')

const filtered = () => filter.value === 'ALL' ? orders.value : orders.value.filter(o => o.status === filter.value)

onMounted(async () => {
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
})

async function action(order, act) {
  try {
    const updated = await api.post(`/api/foster-orders/${order.id}/${act}`)
    orders.value = orders.value.map(o => o.id === updated.id ? updated : o)
    notify('订单状态已更新', 'success')
  } catch (e) { notify(e.message, 'error') }
}

function nameOf(list, id) {
  return list.find(x => x.id === id)?.name || '#' + id
}
function statusLabel(status) {
  return ({ PENDING: '待接单', ACCEPTED: '已接单', IN_PROGRESS: '寄养中', COMPLETED: '已完成', CANCELLED: '已取消' })[status] || status
}
function money(v) { return '¥' + Number(v || 0).toFixed(2) }
</script>

<template>
  <PageHero kicker="每一次照护都有迹可循" title="寄养订单" description="跟进订单状态，从提交到完成，每一步都清晰安心。">
    <button class="button" @click="navigate('/foster')">+ 新建寄养订单</button>
  </PageHero>

  <section class="section-wrap page-body">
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
  </section>
</template>
