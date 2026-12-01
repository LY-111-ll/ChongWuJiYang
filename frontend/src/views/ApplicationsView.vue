<script setup>
import { onMounted, ref } from 'vue'
import { api } from '../api'
import { navigate } from '../router'
import { isLoggedIn, notify } from '../store'
import PageHero from '../components/PageHero.vue'

const applications = ref([])
const listings = ref([])
const pets = ref([])
const loading = ref(true)
const publishOpen = ref(false)
const form = ref({ petId: '', reason: '', adoptionRequirements: '' })

onMounted(async () => {
  if (!isLoggedIn.value) return
  try {
    const [apps, profiles, myPets] = await Promise.all([
      api.get('/api/adoptions/applications/mine'),
      api.get('/api/adoptions/profiles'),
      api.get('/api/pets').catch(() => []),
    ])
    applications.value = apps
    listings.value = profiles
    pets.value = myPets
  } catch (e) { notify(e.message, 'error') } finally { loading.value = false }
})

async function cancel(id) {
  try {
    await api.delete('/api/adoptions/applications/' + id)
    applications.value = applications.value.filter(a => a.id !== id)
    notify('已撤回申请', 'success')
  } catch (e) { notify(e.message, 'error') }
}

async function publish() {
  if (!form.value.petId) { notify('请选择要发布领养的宠物', 'warn'); return }
  try {
    await api.post('/api/adoptions/profiles', form.value)
    publishOpen.value = false
    notify('领养档案已发布', 'success')
    listings.value = await api.get('/api/adoptions/profiles')
  } catch (e) { notify(e.message, 'error') }
}

function profileLabel(id) {
  const l = listings.value.find(x => x.profileId === id)
  return l?.pet?.name ? l.pet.name : '#' + id
}
function statusLabel(s) {
  return ({ PENDING: '审核中', APPROVED: '已通过', REJECTED: '未通过', WITHDRAWN: '已撤回' })[s] || s
}
</script>

<template>
  <PageHero kicker="给等待中的它，一个家" title="我的领养申请" description="查看领养申请进度，也可以为需要新家的宠物发布领养档案。">
    <button class="button" @click="publishOpen = true">+ 发布领养档案</button>
  </PageHero>

  <section class="section-wrap page-body">
    <div v-if="loading" class="empty-state">正在加载申请记录…</div>
    <div v-else-if="!applications.length" class="empty-state">
      你还没有领养申请。<button class="inline-link" @click="navigate('/adoption')">去领养大厅看看</button>
    </div>
    <div v-else class="list-panel">
      <article v-for="app in applications" :key="app.id" class="list-row">
        <div>
          <strong>申请领养 {{ profileLabel(app.profileId) }}</strong>
          <p class="muted">{{ app.message || '（未填写申请留言）' }}</p>
          <small class="muted">申请时间：{{ (app.createdAt || '').slice(0, 10) }}</small>
        </div>
        <div class="row-right">
          <span class="tag" :class="app.status.toLowerCase()">{{ statusLabel(app.status) }}</span>
          <button v-if="app.status === 'PENDING'" class="button ghost small" @click="cancel(app.id)">撤回</button>
        </div>
      </article>
    </div>
  </section>

  <div v-if="publishOpen" class="modal-backdrop" @click.self="publishOpen = false">
    <div class="modal">
      <div class="modal-head"><h2>发布领养档案</h2><button class="icon-btn" @click="publishOpen = false">✕</button></div>
      <label class="field"><span>选择宠物</span>
        <select v-model="form.petId" class="input">
          <option value="">请选择你的宠物</option>
          <option v-for="pet in pets" :key="pet.id" :value="pet.id">{{ pet.name }}（{{ pet.breed || pet.species }}）</option>
        </select>
      </label>
      <label class="field"><span>送养原因</span><textarea v-model="form.reason" class="input" rows="3" placeholder="说明为什么希望为它寻找新家" /></label>
      <label class="field"><span>领养要求</span><textarea v-model="form.adoptionRequirements" class="input" rows="3" placeholder="例如：稳定照护条件、接受回访" /></label>
      <div class="modal-actions"><button class="button ghost" @click="publishOpen = false">取消</button><button class="button" @click="publish">发布</button></div>
    </div>
  </div>
</template>
