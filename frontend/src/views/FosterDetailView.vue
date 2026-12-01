<script setup>
import { computed, onMounted, ref } from 'vue'
import { route, navigate } from '../router'
import { api } from '../api'
import { isLoggedIn, notify } from '../store'
import { familyOwnerName, familyPhoto, petPhoto } from '../photos'
import ChatPanel from '../components/ChatPanel.vue'
import PageHero from '../components/PageHero.vue'

const family = ref(null)
const pets = ref([])
const loading = ref(true)
const form = ref({ petId: '', startDate: '', endDate: '', specialRequirements: '' })
const submitting = ref(false)
const chatOpen = ref(false)

function openChat() {
  if (!isLoggedIn.value) { notify('请先登录后再联系寄养主人', 'warn'); navigate('/login'); return }
  chatOpen.value = true
}

const days = computed(() => {
  if (!form.value.startDate || !form.value.endDate) return 0
  const diff = (new Date(form.value.endDate) - new Date(form.value.startDate)) / 86400000
  return Math.max(0, Math.ceil(diff))
})
const total = computed(() => family.value ? Number(family.value.pricePerDay) * days.value : 0)
const today = new Date().toISOString().slice(0, 10)

onMounted(async () => {
  try {
    const all = await api.get('/api/foster-families')
    family.value = all.find(f => f.id === route.params.id) || null
    if (!family.value) { notify('未找到该寄养家庭', 'warn'); navigate('/foster'); return }
    if (isLoggedIn.value) {
      pets.value = await api.get('/api/pets')
    }
  } catch (e) {
    notify(e.message, 'error')
  } finally {
    loading.value = false
  }
})

async function submit() {
  if (!isLoggedIn.value) { notify('请先登录后再提交订单', 'warn'); navigate('/login'); return }
  if (!form.value.petId || !form.value.startDate || !form.value.endDate || days.value < 1) {
    notify('请选择宠物并填写有效的寄养日期', 'warn'); return
  }
  submitting.value = true
  try {
    await api.post('/api/foster-orders', {
      petId: Number(form.value.petId), familyId: family.value.id,
      startDate: form.value.startDate, endDate: form.value.endDate,
      specialRequirements: form.value.specialRequirements,
    })
    notify('订单已提交，等待寄养家庭接单', 'success')
    navigate('/orders')
  } catch (e) { notify(e.message, 'error') } finally { submitting.value = false }
}
</script>

<template>
  <PageHero kicker="家庭式照护 · 安心托付" :title="family ? family.name : '寄养服务详情'" :description="family ? family.address : ''">
    <button class="button ghost" @click="navigate('/foster')">← 返回列表</button>
  </PageHero>

  <section class="section-wrap page-body">
    <div v-if="loading" class="empty-state">正在加载服务详情…</div>
    <div v-else-if="family" class="detail-layout">
      <article class="detail-main">
        <div class="detail-cover"><span class="photo-fallback">⌂</span><img :src="familyPhoto(family)" :alt="family.name + '的家庭环境照片'" @error="e => e.target.style.display = 'none'" /><span class="detail-status">{{ family.status === 'ACTIVE' ? '可预约' : family.status }}</span></div>
        <h2>{{ family.name }}</h2>
        <div class="detail-owner">
          <img :src="familyPhoto(family)" alt="家庭环境照片" @error="e => e.target.style.display = 'none'" />
          <span><strong>{{ familyOwnerName(family) }}</strong><small>寄养主人 · 家庭式照护</small></span>
          <button class="button ghost small" type="button" @click="openChat">💬 联系主人</button>
        </div>
        <p class="muted">📍 {{ family.address }}</p>
        <h3>服务介绍</h3>
        <p class="detail-text">{{ family.description || '这位寄养家庭还没有填写服务介绍，建议在提交订单前与对方沟通照护安排。' }}</p>
        <h3>服务信息</h3>
        <div class="info-grid">
          <div><small>可接待数量</small><strong>{{ family.capacity }} 只</strong></div>
          <div><small>每日价格</small><strong>¥{{ Number(family.pricePerDay).toFixed(2) }}</strong></div>
          <div><small>服务编号</small><strong>#{{ family.id }}</strong></div>
          <div><small>服务状态</small><strong>{{ family.status === 'ACTIVE' ? '正常开放' : family.status }}</strong></div>
        </div>
      </article>

      <aside class="detail-side">
        <h3>预约寄养</h3>
        <p class="muted">请先在「我的宠物」中创建宠物档案。</p>
        <label class="field"><span>选择宠物</span>
          <select v-model="form.petId" class="input">
            <option value="">请选择宠物</option>
            <option v-for="pet in pets" :key="pet.id" :value="pet.id">{{ pet.name }}（{{ pet.breed || pet.species }}）</option>
          </select>
        </label>
        <div v-if="pets.length" class="pet-choices">
          <button v-for="pet in pets" :key="pet.id" type="button" :class="{ active: String(form.petId) === String(pet.id) }" @click="form.petId = pet.id">
            <img :src="petPhoto(pet)" :alt="pet.name" @error="e => e.target.style.display = 'none'" />
            <span>{{ pet.name }}</span>
          </button>
        </div>
        <div class="field-row">
          <label class="field"><span>开始日期</span><input v-model="form.startDate" class="input" type="date" :min="today" /></label>
          <label class="field"><span>结束日期</span><input v-model="form.endDate" class="input" type="date" :min="form.startDate || today" /></label>
        </div>
        <label class="field"><span>特别照护要求</span><textarea v-model="form.specialRequirements" class="input" rows="3" placeholder="例如：定时喂药、避免剧烈运动等" /></label>
        <div class="price-summary">
          <span>¥{{ Number(family.pricePerDay).toFixed(2) }} × {{ days || 0 }} 天</span>
          <strong>合计 ¥{{ total.toFixed(2) }}</strong>
        </div>
        <button class="button full" :disabled="submitting" @click="submit">{{ submitting ? '提交中…' : '提交寄养订单' }}</button>
        <p v-if="!isLoggedIn" class="hint">未登录用户需先登录才能提交订单。</p>
      </aside>
    </div>
  </section>

  <ChatPanel :family="family" :open="chatOpen" @close="chatOpen = false" />
</template>
