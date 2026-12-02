<script setup>
import { computed, onMounted, ref } from 'vue'
import { api } from '../api'
import { navigate } from '../router'
import { auth, isLoggedIn, notify } from '../store'
import { familyPhoto, getPhoto } from '../photos'
import PageHero from '../components/PageHero.vue'

// 「我的团队」：我创建的团队（可审核申请）+ 我申请加入的团队。
const created = ref([])
const applications = ref([])
const loading = ref(true)
const tab = ref('created') // created | applied
const pendingByTeam = ref({})
const busy = ref(false)

async function load() {
  if (!isLoggedIn.value) { loading.value = false; return }
  loading.value = true
  try {
    created.value = await api.get('/api/teams/mine')
    applications.value = await api.get('/api/teams/applications/mine')
    const entries = await Promise.all(created.value.map(async t => {
      try { return [t.id, await api.get(`/api/teams/${t.id}/applications`)] }
      catch { return [t.id, []] }
    }))
    pendingByTeam.value = Object.fromEntries(entries)
  } catch (e) {
    notify(e.message, 'error')
  } finally {
    loading.value = false
  }
}
onMounted(load)

const applied = computed(() => applications.value)

function teamPhoto(team) { return getPhoto('team', team.id) || familyPhoto({ id: team.id }) }
const statusText = { PENDING: '审核中', APPROVED: '已通过', REJECTED: '已拒绝' }

async function review(application, decision) {
  busy.value = true
  try {
    await api.post(`/api/teams/applications/${application.id}/review`, { decision })
    notify(decision === 'APPROVED' ? '已通过该申请' : '已拒绝该申请', 'success')
    await load()
  } catch (e) {
    notify(e.message, 'error')
  } finally {
    busy.value = false
  }
}

function pendingCount(team) {
  return (pendingByTeam.value[team.id] || []).filter(a => a.status === 'PENDING').length
}
</script>

<template>
  <section class="page-section">
    <PageHero eyebrow="我的团队" title="我的团队与入团申请"
      subtitle="管理你创建的团队、审核入团申请，也可以查看自己提交的申请进度。" />

    <div class="section-wrap">
      <div class="toolbar">
        <div class="tabs">
          <button :class="{ active: tab === 'created' }" @click="tab = 'created'">我创建的</button>
          <button :class="{ active: tab === 'applied' }" @click="tab = 'applied'">我申请的</button>
        </div>
        <button class="button" @click="navigate('/teams/create')">＋ 创建团队</button>
      </div>

      <div v-if="!isLoggedIn" class="empty-state">请先登录查看。<button class="inline-link" @click="navigate('/login')">去登录</button></div>
      <div v-else-if="loading" class="empty-state">加载中…</div>

      <template v-else-if="tab === 'created'">
        <div v-if="created.length === 0" class="empty-state">你还没有创建团队。<button class="inline-link" @click="navigate('/teams/create')">去创建</button></div>
        <div v-else class="team-manage-list">
          <article v-for="team in created" :key="team.id" class="data-card team-manage-card">
            <div class="team-manage-head">
              <img class="team-manage-cover" :src="teamPhoto(team)" :alt="team.name" />
              <div>
                <h3>{{ team.name }}</h3>
                <p class="muted">{{ team.isPublicWelfare ? '公益组织' : '寄养团队' }} · {{ (team.members || []).length }} 名成员 · 照顾过 {{ team.caredPetCount || 0 }} 只宠物</p>
              </div>
              <span class="tag seeking" v-if="pendingCount(team)">{{ pendingCount(team) }} 条待审核</span>
            </div>
            <div class="review-block">
              <h4 class="sub-title">入团申请</h4>
              <div v-if="(pendingByTeam[team.id] || []).length === 0" class="empty-state small">暂无申请。</div>
              <div v-for="a in pendingByTeam[team.id]" :key="a.id" class="apply-row">
                <div class="apply-info">
                  <strong>{{ a.applicantName }}</strong>
                  <span class="tag" :class="a.status === 'PENDING' ? 'pending' : a.status === 'APPROVED' ? 'active' : 'rejected'">{{ statusText[a.status] || a.status }}</span>
                  <p v-if="a.message" class="muted">{{ a.message }}</p>
                </div>
                <div v-if="a.status === 'PENDING'" class="apply-actions">
                  <button class="button small" :disabled="busy" @click="review(a, 'APPROVED')">通过</button>
                  <button class="button ghost small" :disabled="busy" @click="review(a, 'REJECTED')">拒绝</button>
                </div>
              </div>
            </div>
          </article>
        </div>
      </template>

      <template v-else>
        <div v-if="applied.length === 0" class="empty-state">你还没有申请加入团队。<button class="inline-link" @click="navigate('/teams')">去加入组织</button></div>
        <div v-else class="apply-list">
          <div v-for="a in applied" :key="a.id" class="list-row">
            <div><strong>{{ a.teamName }}</strong><p class="muted">申请于 {{ (a.createdAt || '').slice(0, 10) }}</p></div>
            <span class="tag" :class="a.status === 'PENDING' ? 'pending' : a.status === 'APPROVED' ? 'active' : 'rejected'">{{ statusText[a.status] || a.status }}</span>
            <button class="button ghost small" @click="navigate('/teams')">查看团队</button>
          </div>
        </div>
      </template>
    </div>
  </section>
</template>
