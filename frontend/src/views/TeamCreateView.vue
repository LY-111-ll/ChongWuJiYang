<script setup>
import { ref } from 'vue'
import { api } from '../api'
import { navigate } from '../router'
import { auth, isLoggedIn, notify } from '../store'
import { familyPhoto, getPhoto, previewFile, uploadPhoto } from '../photos'
import PageHero from '../components/PageHero.vue'

// 「创建团队」：填写资料创建属于自己的团队，创建成功后可管理成员申请。
const form = ref({ name: '', description: '', contactName: '', contactPhone: '', isPublicWelfare: false })
const busy = ref(false)
const coverFile = ref(null)
const coverPreview = ref('')

if (!isLoggedIn.value) notify('请先登录后再创建团队', 'warn')

function onCoverChange(event) {
  coverFile.value = event.target.files?.[0] || null
  coverPreview.value = coverFile.value ? previewFile(coverFile.value) : ''
}

async function submit() {
  if (!isLoggedIn.value) { navigate('/login'); return }
  const name = form.value.name.trim()
  if (!name || name.length > 50) { notify('团队名称需在 1-50 字之间', 'warn'); return }
  if (form.value.description.length > 300) { notify('团队介绍不能超过 300 字', 'warn'); return }
  busy.value = true
  try {
    const created = await api.post('/api/teams', form.value)
    if (coverFile.value) {
      await uploadPhoto('team', created.id, coverFile.value)
    }
    notify(`团队「${created.name}」已创建`, 'success')
    navigate('/my-teams')
  } catch (e) {
    notify(e.message, 'error')
  } finally {
    busy.value = false
  }
}
</script>

<template>
  <section class="page-section">
    <PageHero eyebrow="创建团队" title="创建一个属于你的团队"
      subtitle="组建公益组织或寄养互助小组，管理团队成员，一起照顾更多毛孩子。" />

    <div class="section-wrap create-team-wrap">
      <div v-if="!isLoggedIn" class="empty-state">请先登录后再创建团队。<button class="inline-link" @click="navigate('/login')">去登录</button></div>
      <form v-else class="create-team-form" @submit.prevent="submit">
        <div class="create-team-grid">
          <div class="form-main">
            <label class="field"><span>团队名称（1-50 字）</span><input v-model="form.name" class="input" maxlength="50" placeholder="例如：暖爪社区互助小组" /></label>
            <label class="field"><span>团队介绍</span><textarea v-model="form.description" class="input" rows="5" maxlength="300" placeholder="介绍团队的照护理念、服务范围等" /></label>
            <div class="field-row">
              <label class="field"><span>联系人</span><input v-model="form.contactName" class="input" placeholder="联系人姓名" /></label>
              <label class="field"><span>联系电话</span><input v-model="form.contactPhone" class="input" placeholder="选填" /></label>
            </div>
            <label class="check-field"><input v-model="form.isPublicWelfare" type="checkbox" /> 这是一个公益组织</label>
          </div>
          <aside class="form-side">
            <span class="field-label">团队封面（选填）</span>
            <label class="photo-picker team-cover-picker">
              <img v-if="coverPreview" :src="coverPreview" alt="封面预览" class="photo-picker-preview" />
              <span v-else class="photo-picker-empty">🏠 选择团队封面</span>
              <input type="file" accept="image/*" class="photo-file-input" @change="onCoverChange" />
            </label>
            <small class="hint">未上传时会自动使用家庭环境照；图片压缩后保存在本机浏览器。</small>
          </aside>
        </div>
        <div class="modal-actions">
          <button type="button" class="button ghost" @click="navigate('/teams')">取消</button>
          <button type="submit" class="button" :disabled="busy">{{ busy ? '创建中…' : '创建团队' }}</button>
        </div>
      </form>
    </div>
  </section>
</template>
