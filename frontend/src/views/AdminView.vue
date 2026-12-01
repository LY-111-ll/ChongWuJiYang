<script setup>
import { onMounted, ref } from 'vue'
import { api } from '../api'
import { isAdmin, notify } from '../store'
import PageHero from '../components/PageHero.vue'

const pending = ref([])
const loading = ref(true)
const users = ref([])
const userId = ref('')
const roleForm = ref('USER')
const statusForm = ref('ACTIVE')

onMounted(async () => {
  if (!isAdmin.value) return
  try { pending.value = await api.get('/api/admin/foster-families/pending') }
  catch (e) { notify(e.message, 'error') }
  finally { loading.value = false }
})

async function review(family, decision) {
  try {
    const updated = await api.patch(`/api/admin/foster-families/${family.id}/review`, { decision })
    pending.value = pending.value.filter(f => f.id !== updated.id)
    notify(decision === 'APPROVED' ? '已通过审核' : '已驳回申请', 'success')
  } catch (e) { notify(e.message, 'error') }
}

async function updateUser(kind) {
  if (!userId.value) { notify('请填写用户 ID', 'warn'); return }
  try {
    const body = kind === 'role' ? { role: roleForm.value } : { status: statusForm.value }
    await api.patch(`/api/admin/users/${userId.value}/${kind}`, body)
    notify('用户信息已更新', 'success')
  } catch (e) { notify(e.message, 'error') }
}
</script>

<template>
  <PageHero kicker="平台管理" title="管理后台" description="审核新发布的寄养服务，维护用户角色与账号状态。">
    <span class="tag admin-tag">管理员</span>
  </PageHero>

  <section class="section-wrap page-body admin-layout">
    <article class="list-panel">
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
    </article>

    <aside class="admin-side">
      <h2>用户管理</h2>
      <p class="muted">按用户 ID 更新角色或账号状态。不能修改自己的管理员角色。</p>
      <label class="field"><span>用户 ID</span><input v-model="userId" class="input" type="number" min="1" placeholder="例如：1" /></label>
      <div class="admin-actions">
        <label class="field"><span>角色</span><select v-model="roleForm" class="input"><option value="USER">USER</option><option value="ADMIN">ADMIN</option></select></label>
        <button class="button small" @click="updateUser('role')">更新角色</button>
      </div>
      <div class="admin-actions">
        <label class="field"><span>状态</span><select v-model="statusForm" class="input"><option value="ACTIVE">ACTIVE</option><option value="SUSPENDED">SUSPENDED</option></select></label>
        <button class="button small" @click="updateUser('status')">更新状态</button>
      </div>
    </aside>
  </section>
</template>
