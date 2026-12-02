<script setup>
import { computed, onMounted, ref } from 'vue'
import { api } from '../api'
import { navigate } from '../router'
import { auth, isLoggedIn, notify } from '../store'
import { familyPhoto, getPhoto, previewFile, uploadPhoto } from '../photos'
import PageHero from '../components/PageHero.vue'

// 「加入组织」：展示全平台注册的团队，点进去可以申请加入。
const teams = ref([])
const applications = ref([])
const loading = ref(true)
const keyword = ref('')
const detail = ref(null)      // 团队详情弹窗
const applyOpen = ref(false)  // 申请弹窗
const applyMessage = ref('')
const busy = ref(false)

const visible = computed(() => teams.value.filter(t => {
  const kw = keyword.value.trim().toLowerCase()
  return !kw || (t.name + (t.description || '') + (t.contactName || '')).toLowerCase().includes(kw)
}))

async function load() {
  loading.value = true
  try {
    teams.value = await api.get('/api/teams')
    applications.value = isLoggedIn.value ? await api.get('/api/teams/applications/mine') : []
  } catch (e) {
    notify(e.message, 'error')
  } finally {
    loading.value = false
  }
}
onMounted(load)

function teamPhoto(team) {
  return getPhoto('team', team.id) || familyPhoto({ id: team.id, photoUrl: team.photoUrl })
}

function statusOf(team) {
  if (team.ownerUserId === auth.user?.id) return 'OWNER'
  const found = applications.value.find(a => a.teamId === team.id)
  if (found) return found.status
  if ((team.members || []).some(m => m.userId === auth.user?.id)) return 'MEMBER'
  return ''
}

const statusText = { OWNER: '我创建的', MEMBER: '已加入', PENDING: '审核中', APPROVED: '已通过', REJECTED: '已拒绝' }

function openDetail(team) { detail.value = team; applyMessage.value = '' }

function openApply() {
  if (!isLoggedIn.value) { notify('请先登录后再申请加入团队', 'warn'); navigate('/login'); return }
  applyOpen.value = true
}

async function submitApply() {
  if (!detail.value) return
  busy.value = true
  try {
    await api.post(`/api/teams/${detail.value.id}/apply`, { message: applyMessage.value })
    notify(`已向「${detail.value.name}」提交加入申请`, 'success')
    applyOpen.value = false
    await load()
  } catch (e) {
    notify(e.message, 'error')
  } finally {
    busy.value = false
  }
}
</script>

<template>
  <section class="page-section">
    <PageHero eyebrow="加入组织" title="找到同路的团队，一起照顾毛孩子"
      subtitle="这里是在暖窝注册的公益组织与寄养团队。浏览他们的介绍与照护记录，点进详情即可申请加入。" />

    <div class="section-wrap">
      <div class="toolbar">
        <div class="filter-group">
          <input v-model="keyword" class="input search-input" type="search" placeholder="搜索团队名称、介绍或联系人" />
        </div>
        <div class="toolbar-actions">
          <span class="result-count" v-if="!loading">{{ visible.length }} 个团队</span>
          <button class="button ghost" @click="navigate('/my-teams')">我的团队</button>
          <button class="button" @click="navigate('/teams/create')">＋ 创建团队</button>
        </div>
      </div>

      <div v-if="loading" class="empty-state">加载中…</div>
      <div v-else-if="visible.length === 0" class="empty-state">没有找到匹配的团队。</div>
      <div v-else class="card-grid team-grid">
        <article v-for="team in visible" :key="team.id" class="data-card team-card" @click="openDetail(team)">
          <div class="team-cover"><img :src="teamPhoto(team)" :alt="team.name" /></div>
          <div class="card-top">
            <span class="tag active">{{ team.isPublicWelfare ? '公益组织' : '寄养团队' }}</span>
            <span v-if="statusOf(team)" class="tag seeking">{{ statusText[statusOf(team)] }}</span>
          </div>
          <h3>{{ team.name }}</h3>
          <p class="card-desc">{{ team.description || '这个团队还没有填写介绍。' }}</p>
          <div class="team-stats">
            <div><strong>{{ (team.members || []).length }}</strong><small>团队成员</small></div>
            <div><strong>{{ team.caredPetCount || 0 }}</strong><small>照顾过的宠物</small></div>
          </div>
          <div class="card-meta"><span>联系人：{{ team.contactName || '—' }}</span></div>
          <div class="card-actions"><button class="button small" @click.stop="openDetail(team)">查看详情 / 申请加入</button></div>
        </article>
      </div>
    </div>

    <!-- 团队详情 -->
    <div v-if="detail" class="modal-backdrop" @click.self="detail = null">
      <div class="modal detail-modal">
        <div class="team-cover detail-cover"><img :src="teamPhoto(detail)" :alt="detail.name" /></div>
        <div class="modal-head"><h3>{{ detail.name }}</h3><button class="icon-button" @click="detail = null" aria-label="关闭">×</button></div>
        <p class="muted">{{ detail.isPublicWelfare ? '公益组织' : '寄养团队' }} · 联系人 {{ detail.contactName || '—' }}<span v-if="detail.contactPhone"> · {{ detail.contactPhone }}</span></p>
        <p class="card-desc">{{ detail.description || '这个团队还没有填写介绍。' }}</p>
        <div class="team-stats">
          <div><strong>{{ (detail.members || []).length }}</strong><small>团队成员</small></div>
          <div><strong>{{ detail.caredPetCount || 0 }}</strong><small>照顾过的宠物</small></div>
        </div>
        <h4 class="sub-title">团队成员</h4>
        <div v-if="(detail.members || []).length" class="member-list">
          <div v-for="(m, i) in detail.members" :key="i" class="member-item">
            <span class="member-avatar">{{ (m.name || '?').slice(0, 1) }}</span>
            <span class="member-name">{{ m.name }}</span>
            <span class="member-role">{{ m.memberRole || '成员' }}</span>
          </div>
        </div>
        <p v-else class="empty-state small">还没有成员。</p>
        <div class="modal-actions">
          <button class="button ghost" @click="detail = null">关闭</button>
          <button v-if="statusOf(detail) === 'PENDING'" class="button" disabled>申请审核中</button>
          <button v-else-if="statusOf(detail) === 'MEMBER' || statusOf(detail) === 'OWNER' || statusOf(detail) === 'APPROVED'" class="button" disabled>已加入</button>
          <button v-else class="button" @click="openApply">申请加入</button>
        </div>
      </div>
    </div>

    <!-- 申请弹窗 -->
    <div v-if="applyOpen" class="modal-backdrop" @click.self="applyOpen = false">
      <div class="modal">
        <div class="modal-head"><h3>申请加入「{{ detail?.name }}」</h3><button class="icon-button" @click="applyOpen = false" aria-label="关闭">×</button></div>
        <label class="field"><span>给团队的话（选填）</span><textarea v-model="applyMessage" class="input" rows="3" placeholder="介绍一下你自己，以及想加入的原因" /></label>
        <div class="modal-actions">
          <button class="button ghost" @click="applyOpen = false">取消</button>
          <button class="button" :disabled="busy" @click="submitApply">{{ busy ? '提交中…' : '提交申请' }}</button>
        </div>
      </div>
    </div>
  </section>
</template>
