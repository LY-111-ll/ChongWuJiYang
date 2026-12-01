<script setup>
import { onMounted, ref } from 'vue'
import { route, navigate } from '../router'
import { api } from '../api'
import { isLoggedIn, notify } from '../store'
import { petPhoto } from '../photos'
import PageHero from '../components/PageHero.vue'

const listing = ref(null)
const message = ref('')
const loading = ref(true)
const submitting = ref(false)

onMounted(async () => {
  try {
    const all = await api.get('/api/adoptions/profiles')
    listing.value = all.find(l => l.profileId === route.params.id) || null
    if (!listing.value) { notify('未找到该领养档案', 'warn'); navigate('/adoption'); return }
  } catch (e) { notify(e.message, 'error') } finally { loading.value = false }
})

async function submit() {
  if (!isLoggedIn.value) { notify('请先登录后再提交领养申请', 'warn'); navigate('/login'); return }
  submitting.value = true
  try {
    await api.post('/api/adoptions/applications', {
      profileId: listing.value.profileId,
      message: message.value || '我愿意了解它的情况并提供稳定的照护环境。',
    })
    notify('领养申请已提交，请留意审核结果', 'success')
    navigate('/applications')
  } catch (e) { notify(e.message, 'error') } finally { submitting.value = false }
}
</script>

<template>
  <PageHero kicker="相遇之后，就是新的开始" :title="listing?.pet?.name ? '认识 ' + listing.pet.name : '领养档案详情'" :description="listing?.pet?.breed || ''">
    <button class="button ghost" @click="navigate('/adoption')">← 返回领养大厅</button>
  </PageHero>

  <section class="section-wrap page-body">
    <div v-if="loading" class="empty-state">正在加载档案…</div>
    <div v-else-if="listing" class="detail-layout">
      <article class="detail-main">
        <div class="detail-cover adoption-cover"><span class="photo-fallback">🐾</span><img :src="petPhoto(listing.pet)" :alt="(listing.pet?.name || '小伙伴') + '的照片'" @error="e => e.target.style.display = 'none'" /><span class="detail-status">等待领养</span></div>
        <h2>{{ listing.pet?.name || '小伙伴' }}</h2>
        <p class="muted">{{ listing.pet?.breed || listing.pet?.species }} · {{ listing.pet?.gender === 'FEMALE' ? '女孩' : listing.pet?.gender === 'MALE' ? '男孩' : '性别未知' }}</p>
        <h3>它的故事</h3>
        <p class="detail-text">{{ listing.reason || '希望遇到一个温暖的家。' }}</p>
        <h3>领养要求</h3>
        <p class="detail-text">{{ listing.adoptionRequirements || '欢迎沟通具体照护安排。' }}</p>
        <div class="info-grid">
          <div><small>出生日期</small><strong>{{ listing.pet?.birthDate || '未知' }}</strong></div>
          <div><small>体重</small><strong>{{ listing.pet?.weightKg ? listing.pet.weightKg + ' kg' : '未知' }}</strong></div>
          <div><small>档案编号</small><strong>#{{ listing.profileId }}</strong></div>
          <div><small>当前状态</small><strong>{{ listing.status === 'SEEKING' ? '寻找中' : '申请中' }}</strong></div>
        </div>
      </article>

      <aside class="detail-side">
        <h3>申请领养</h3>
        <p class="muted">告诉我们你的生活环境和照护条件。</p>
        <label class="field"><span>申请留言</span><textarea v-model="message" class="input" rows="5" placeholder="例如：家里有独立空间，具备稳定照护条件，愿意接受回访…" /></label>
        <button class="button full" :disabled="submitting" @click="submit">{{ submitting ? '提交中…' : '提交领养申请' }}</button>
        <p v-if="!isLoggedIn" class="hint">未登录用户需先登录才能提交申请。</p>
      </aside>
    </div>
  </section>
</template>
