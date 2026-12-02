<script setup>
import { computed, onMounted, ref } from 'vue'
import { api } from '../api'
import { isAdmin, notify } from '../store'
import PageHero from '../components/PageHero.vue'

const tab = ref('users')
const pending = ref([])
const loading = ref(true)
const users = ref([])
const orgs = ref([])
const listLoading = ref(false)
const userKeyword = ref('')
const orgKeyword = ref('')
const userStatusFilter = ref('ALL')
const orgStatusFilter = ref('ALL')
const markTarget = ref(null)
const markText = ref('')

onMounted(async () => {
  if (!isAdmin.value) return
  await Promise.all([loadPending(), loadUsers(), loadOrgs()])
})

async function loadPending() {
  try { pending.value = await api.get('/api/admin/foster-families/pending') }
  catch (e) { notify(e.message, 'error') }
  finally { loading.value = false }
}

async function loadUsers() {
  listLoading.value = true
  try { users.value = await api.get('/api/admin/users') }
  catch (e) { notify(e.message, 'error') }
  finally { listLoading.value = false }
}

async function loadOrgs() {
  listLoading.value = true
  try { orgs.value = await api.get('/api/admin/organizations') }
  catch (e) { notify(e.message, 'error') }
  finally { listLoading.value = false }
}

const filteredUsers = computed(() => {
  const kw = userKeyword.value.trim().toLowerCase()
  return users.value.filter(u => {
    const matchKw = !kw || [u.username, u.name, u.phone, u.email, u.mark]
      .some(v => String(v || '').toLowerCase().includes(kw))
    const matchStatus = userStatusFilter.value === 'ALL' || u.status === userStatusFilter.value
    return matchKw && matchStatus
  })
})

const filteredOrgs = computed(() => {
  const kw = orgKeyword.value.trim().toLowerCase()
  return orgs.value.filter(o => {
    const matchKw = !kw || [o.name, o.ownerName, o.contactName, o.contactPhone, o.mark]
      .some(v => String(v || '').toLowerCase().includes(kw))
    const matchStatus = orgStatusFilter.value === 'ALL' || o.status === orgStatusFilter.value
    return matchKw && matchStatus
  })
})

async function review(family, decision) {
  try {
    const updated = await api.patch(`/api/admin/foster-families/${family.id}/review`, { decision })
    pending.value = pending.value.filter(f => f.id !== updated.id)
    notify(decision === 'APPROVED' ? '已通过审核' : '已驳回申请', 'success')
  } catch (e) { notify(e.message, 'error') }
}

function statusLabel(status) {
  return ({ ACTIVE: '正常', DISABLED: '已禁言', PENDING: '待审核', REJECTED: '已驳回' })[status] || status || '未知'
}

function roleLabel(role) { return role === 'ADMIN' ? '管理员' : '普通用户' }

function isSelf(u) { return Number(u.id) === 900 || u.username === 'LY' }

async function toggleUserStatus(u) {
  const next = u.status === 'DISABLED' ? 'ACTIVE' : 'DISABLED'
  try {
    const updated = await api.patch(`/api/admin/users/${u.id}/status`, { status: next })
    users.value = users.value.map(x => x.id === updated.id ? { ...x, ...updated } : x)
    notify(next === 'DISABLED' ? `已禁言 ${u.username}` : `已解除 ${u.username} 的禁言`, 'success')
  } catch (e) { notify(e.message, 'error') }
}

async function toggleOrgStatus(o) {
  const next = o.status === 'DISABLED' ? 'ACTIVE' : 'DISABLED'
  try {
    const updated = await api.patch(`/api/admin/organizations/${o.id}/status`, { status: next })
    orgs.value = orgs.value.map(x => x.id === updated.id ? { ...x, ...updated } : x)
    notify(next === 'DISABLED' ? `已禁言组织「${o.name}」` : `已解除「${o.name}」的禁言`, 'success')
  } catch (e) { notify(e.message, 'error') }
}

function openMark(kind, item) {
  markTarget.value = { kind, id: item.id, name: item.name || item.username }
  markText.value = item.mark || ''
}

async function saveMark() {
  if (!markTarget.value) return
  const { kind, id, name } = markTarget.value
  const path = kind === 'user' ? `/api/admin/users/${id}/mark` : `/api/admin/organizations/${id}/mark`
  try {
    const updated = await api.patch(path, { mark: markText.value.trim() })
    if (kind === 'user') users.value = users.value.map(x => x.id === updated.id ? { ...x, ...updated } : x)
    else orgs.value = orgs.value.map(x => x.id === updated.id ? { ...x, ...updated } : x)
    notify(markText.value.trim() ? `已标记「${name}」` : `已清除「${name}」的标记`, 'success')
    markTarget.value = null
  } catch (e) { notify(e.message, 'error') }
}

const stats = computed(() => ({
  users: users.value.length,
  suspendedUsers: users.value.filter(u => u.status === 'DISABLED').length,
  orgs: orgs.value.length,
  suspendedOrgs: orgs.value.filter(o => o.status === 'DISABLED').length,
  marked: users.value.filter(u => u.mark).length + orgs.value.filter(o => o.mark).length,
}))
</script>

<template>
  <PageHero kicker="平台管理" title="管理后台" description="审核寄养服务，查看并管理所有用户与组织，支持搜索、禁言和标记。">
    <span class="tag admin-tag">管理员</span>
  </PageHero>

  <section class="section-wrap page-body admin-layout">
    <article class="list-panel admin-main">
      <div class="admin-tabs">
        <button :class="{ active: tab === 'users' }" @click="tab = 'users'">用户管理 <span class="tab-count">{{ stats.users }}</span></button>
        <button :class="{ active: tab === 'orgs' }" @click="tab = 'orgs'">组织管理 <span class="tab-count">{{ stats.orgs }}</span></button>
        <button :class="{ active: tab === 'pending' }" @click="tab = 'pending'">待审核 <span class="tab-count">{{ pending.length }}</span></button>
      </div>

      <div class="admin-stat-row">
        <div class="admin-stat"><small>注册用户</small><strong>{{ stats.users }}</strong></div>
        <div class="admin-stat"><small>被禁言用户</small><strong>{{ stats.suspendedUsers }}</strong></div>
        <div class="admin-stat"><small>注册组织</small><strong>{{ stats.orgs }}</strong></div>
        <div class="admin-stat"><small>被禁言组织</small><strong>{{ stats.suspendedOrgs }}</strong></div>
        <div class="admin-stat"><small>已标记对象</small><strong>{{ stats.marked }}</strong></div>
      </div>

      <!-- 用户管理 -->
      <div v-show="tab === 'users'" class="admin-tab-panel">
        <h2>所有用户</h2>
        <div class="toolbar">
          <div class="filter-group">
            <input v-model="userKeyword" class="input search-input" type="search" placeholder="搜索用户名、姓名、手机、邮箱或标记" />
            <select v-model="userStatusFilter" class="input status-filter">
              <option value="ALL">全部状态</option>
              <option value="ACTIVE">正常</option>
              <option value="DISABLED">已禁言</option>
            </select>
          </div>
          <span class="result-count">{{ filteredUsers.length }} / {{ users.length }} 位用户</span>
        </div>
        <div v-if="listLoading" class="empty-state">正在加载…</div>
        <div v-else-if="!filteredUsers.length" class="empty-state">没有匹配的用户。</div>
        <div v-else class="admin-table-wrap">
          <table class="admin-table">
            <thead><tr><th>用户</th><th>姓名 / 联系方式</th><th>角色</th><th>状态</th><th>标记</th><th>操作</th></tr></thead>
            <tbody>
              <tr v-for="u in filteredUsers" :key="u.id">
                <td><strong>{{ u.username }}</strong><small class="muted">#{{ u.id }} · {{ u.accountType === 'TEAM' ? '团队账号' : '个人账号' }}</small></td>
                <td><span>{{ u.name }}</span><small class="muted">{{ u.phone }} {{ u.email }}</small></td>
                <td><span class="tag" :class="u.role === 'ADMIN' ? 'active' : ''">{{ roleLabel(u.role) }}</span></td>
                <td><span class="tag" :class="u.status === 'ACTIVE' ? 'active' : 'rejected'">{{ statusLabel(u.status) }}</span></td>
                <td><span v-if="u.mark" class="mark-chip">{{ u.mark }}</span><span v-else class="muted">—</span></td>
                <td>
                  <div class="row-actions">
                    <button class="button ghost small" :disabled="isSelf(u)" :title="isSelf(u) ? '不能操作自己' : ''" @click="toggleUserStatus(u)">{{ u.status === 'DISABLED' ? '解除禁言' : '禁言' }}</button>
                    <button class="button ghost small" @click="openMark('user', u)">{{ u.mark ? '改标记' : '标记' }}</button>
                  </div>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>

      <!-- 组织管理 -->
      <div v-show="tab === 'orgs'" class="admin-tab-panel">
        <h2>所有组织</h2>
        <div class="toolbar">
          <div class="filter-group">
            <input v-model="orgKeyword" class="input search-input" type="search" placeholder="搜索组织名称、负责人、联系人或标记" />
            <select v-model="orgStatusFilter" class="input status-filter">
              <option value="ALL">全部状态</option>
              <option value="ACTIVE">正常</option>
              <option value="PENDING">待审核</option>
              <option value="DISABLED">已禁言</option>
              <option value="REJECTED">已驳回</option>
            </select>
          </div>
          <span class="result-count">{{ filteredOrgs.length }} / {{ orgs.length }} 个组织</span>
        </div>
        <div v-if="listLoading" class="empty-state">正在加载…</div>
        <div v-else-if="!filteredOrgs.length" class="empty-state">没有匹配的组织。</div>
        <div v-else class="admin-table-wrap">
          <table class="admin-table">
            <thead><tr><th>组织</th><th>负责人 / 联系</th><th>成员 / 照护</th><th>状态</th><th>标记</th><th>操作</th></tr></thead>
            <tbody>
              <tr v-for="o in filteredOrgs" :key="o.id">
                <td><strong>{{ o.name }}</strong><small class="muted">#{{ o.id }}<span v-if="o.isPublicWelfare"> · 公益组织</span></small></td>
                <td><span>{{ o.ownerName }}</span><small class="muted">{{ o.contactName }} {{ o.contactPhone }}</small></td>
                <td><span>{{ o.memberCount }} 成员</span><small class="muted">照顾过 {{ o.caredPetCount }} 只宠物</small></td>
                <td><span class="tag" :class="o.status === 'ACTIVE' ? 'active' : o.status === 'DISABLED' ? 'rejected' : 'seeking'">{{ statusLabel(o.status) }}</span></td>
                <td><span v-if="o.mark" class="mark-chip">{{ o.mark }}</span><span v-else class="muted">—</span></td>
                <td>
                  <div class="row-actions">
                    <button class="button ghost small" @click="toggleOrgStatus(o)">{{ o.status === 'DISABLED' ? '解除禁言' : '禁言' }}</button>
                    <button class="button ghost small" @click="openMark('org', o)">{{ o.mark ? '改标记' : '标记' }}</button>
                  </div>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>

      <!-- 待审核寄养服务 -->
      <div v-show="tab === 'pending'" class="admin-tab-panel">
        <h2>待审核寄养服务</h2>
        <div v-if="loading" class="empty-state">正在加载…</div>
        <div v-else-if="!pending.length" class="empty-state">暂无待审核的服务。</div>
        <div v-for="f in pending" :key="f.id" class="list-row">
          <div>
            <strong>{{ f.name }}</strong>
            <p class="muted">{{ f.address }}</p>
            <small class="muted">{{ f.description || '暂无介绍' }}</small>
            <div class="row-meta"><span>容量 {{ f.capacity }}</span><span>¥{{ Number(f.pricePerDay).toFixed(2) }}/天</span></div>
          </div>
          <div class="row-right">
            <button class="button ghost small" @click="review(f, 'REJECTED')">驳回</button>
            <button class="button small" @click="review(f, 'APPROVED')">通过</button>
          </div>
        </div>
      </div>
    </article>

    <aside class="admin-side">
      <h2>管理说明</h2>
      <p class="muted">在这里可以查看平台全部用户与组织的信息。禁言后对应用户或组织将无法正常使用平台功能；标记仅管理员可见，用于备注风险或重点关注对象。</p>
      <ul class="admin-tips">
        <li>搜索框支持按用户名、姓名、手机、邮箱或标记筛选</li>
        <li>标记可随时修改或清空</li>
        <li>不能对自己执行禁言操作</li>
        <li>待审核寄养服务可在此通过或驳回</li>
      </ul>
    </aside>
  </section>

  <div v-if="markTarget" class="modal-mask" @click.self="markTarget = null">
    <div class="modal">
      <h3>{{ markTarget.kind === 'user' ? '标记用户' : '标记组织' }}：{{ markTarget.name }}</h3>
      <label class="field"><span>标记内容（留空表示清除标记）</span>
        <input v-model="markText" class="input" maxlength="255" placeholder="例如：重点回访 / 信用异常 / 优质家庭" @keyup.enter="saveMark" />
      </label>
      <div class="modal-actions">
        <button class="button ghost" @click="markTarget = null">取消</button>
        <button class="button" @click="saveMark">保存标记</button>
      </div>
    </div>
  </div>
</template>
