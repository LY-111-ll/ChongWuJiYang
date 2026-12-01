<script setup>
import { computed, onMounted, ref } from 'vue'
import { api } from '../api'
import { navigate } from '../router'
import { isLoggedIn, notify } from '../store'
import { petPhoto } from '../photos'
import PageHero from '../components/PageHero.vue'

const listings = ref([])
const applications = ref([])
const loading = ref(true)
const keyword = ref('')
const tab = ref('all') // all | mine

const visible = computed(() => listings.value.filter(l => {
  const kw = keyword.value.trim().toLowerCase()
  return !kw || ((l.pet?.name || '') + (l.pet?.breed || '') + (l.reason || '')).toLowerCase().includes(kw)
}))

onMounted(async () => {
  try {
    listings.value = await api.get('/api/adoptions/profiles')
    if (isLoggedIn.value) applications.value = await api.get('/api/adoptions/applications/mine')
  } catch (e) { notify(e.message, 'error') } finally { loading.value = false }
})

async function cancel(id) {
  try {
    await api.delete('/api/adoptions/applications/' + id)
    applications.value = applications.value.filter(a => a.id !== id)
    notify('已撤回领养申请', 'success')
  } catch (e) { notify(e.message, 'error') }
}

function statusLabel(status) {
  return ({ PENDING: '审核中', APPROVED: '已通过', REJECTED: '未通过', WITHDRAWN: '已撤回', SEEKING: '寻找中', APPLICATION_PENDING: '申请中' })[status] || status
}

function petIcon(species) {
  return ({ CAT: '🐱', DOG: '🐶', RABBIT: '🐰' })[species] || '🐾'
}
</script>

<template>
  <PageHero kicker="给等待中的它，一个家" title="领养大厅" description="这里的小伙伴正在等待一个长久、可靠的陪伴。了解它们的故事，分享你能给予的爱。">
    <button class="button ghost" @click="navigate(isLoggedIn ? '/applications' : '/login')">我的领养申请</button>
  </PageHero>

  <section class="section-wrap page-body">
    <div class="toolbar">
      <div class="tabs">
        <button :class="{ active: tab === 'all' }" @click="tab = 'all'">待领养小伙伴</button>
        <button :class="{ active: tab === 'mine' }" @click="tab = 'mine'">我的申请</button>
      </div>
      <input v-if="tab === 'all'" v-model="keyword" class="input search-input" type="search" placeholder="搜索名字、品种或故事" />
    </div>

    <div v-if="loading" class="empty-state">正在加载领养档案…</div>
    <div v-else-if="tab === 'mine'" class="list-panel">
      <div v-if="!applications.length" class="empty-state">你还没有提交过领养申请。<button class="inline-link" @click="tab = 'all'">去看看小伙伴</button></div>
      <article v-for="app in applications" :key="app.id" class="list-row">
        <div>
          <strong>申请 #{{ app.id }}</strong> · 领养档案 #{{ app.profileId }}
          <p class="muted">{{ app.message || '（未填写申请留言）' }}</p>
        </div>
        <div class="row-right">
          <span class="tag" :class="app.status.toLowerCase()">{{ statusLabel(app.status) }}</span>
          <button v-if="app.status === 'PENDING'" class="button ghost small" @click="cancel(app.id)">撤回</button>
        </div>
      </article>
    </div>
    <div v-else class="card-grid adoption-grid">
      <div v-if="!visible.length" class="empty-state">暂时没有符合条件的领养档案。</div>
      <article v-for="l in visible" :key="l.profileId" class="data-card adoption-card">
        <div class="card-photo"><span class="photo-fallback">{{ petIcon(l.pet?.species) }}</span><img :src="petPhoto(l.pet)" :alt="(l.pet?.name || '小伙伴') + '的照片'" loading="lazy" @error="e => e.target.style.display = 'none'" /></div>
        <div class="card-top"><span class="tag seeking">等待领养</span><span class="card-id">#{{ l.profileId }}</span></div>
        <h3>{{ l.pet?.name || '小伙伴' }}</h3>
        <p class="muted">{{ l.pet?.breed || l.pet?.species || '未知品种' }} · {{ l.pet?.gender === 'FEMALE' ? '女孩' : l.pet?.gender === 'MALE' ? '男孩' : '性别未知' }} · {{ l.pet?.birthDate || '生日未知' }}</p>
        <p class="card-desc">「{{ l.reason || '希望遇到一个温暖的家。' }}」</p>
        <p class="muted small-text">领养要求：{{ l.adoptionRequirements || '欢迎沟通' }}</p>
        <div class="card-actions"><button class="button small" @click="navigate('/adoption/' + l.profileId)">了解它 / 申请领养</button></div>
      </article>
    </div>
  </section>
</template>
