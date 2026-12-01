<script setup>
import { computed, onMounted, ref } from 'vue'
import { api } from '../api'
import { navigate } from '../router'
import { isLoggedIn, notify } from '../store'
import { familyOwnerName, familyPhoto, getPhoto, previewFile, uploadPhoto } from '../photos'
import ChatPanel from '../components/ChatPanel.vue'
import PageHero from '../components/PageHero.vue'

const families = ref([])
const mine = ref([])
const loading = ref(true)
const keyword = ref('')
const maxPrice = ref('')
const tab = ref('all') // all | mine

const visible = computed(() => families.value.filter(f => {
  const kw = keyword.value.trim().toLowerCase()
  return (!kw || (f.name + f.address + (f.description || '')).toLowerCase().includes(kw))
    && (!maxPrice.value || f.pricePerDay <= Number(maxPrice.value))
}))

const formOpen = ref(false)
const editing = ref(null)
const form = ref({ name: '', address: '', description: '', capacity: 2, pricePerDay: 80 })
const chatFamily = ref(null)
const homeFile = ref(null)
const homePreview = ref('')

async function load() {
  loading.value = true
  try {
    families.value = await api.get('/api/foster-families')
    if (isLoggedIn.value) {
      mine.value = await api.get('/api/foster-families/mine')
    }
  } catch (e) {
    notify(e.message, 'error')
  } finally {
    loading.value = false
  }
}
onMounted(load)

function openCreate() {
  if (!isLoggedIn.value) { notify('请先登录后再发布寄养服务', 'warn'); navigate('/login'); return }
  editing.value = null
  form.value = { name: '', address: '', description: '', capacity: 2, pricePerDay: 80 }
  homeFile.value = null
  homePreview.value = ''
  formOpen.value = true
}

function openEdit(family) {
  editing.value = family
  form.value = {
    name: family.name, address: family.address, description: family.description || '',
    capacity: family.capacity, pricePerDay: family.pricePerDay,
  }
  homeFile.value = null
  homePreview.value = getPhoto('home', family.id) || family.environmentUrl || familyPhoto(family)
  formOpen.value = true
}

function onPhotoChange(event) {
  const file = event.target.files?.[0] || null
  homeFile.value = file
  homePreview.value = file ? previewFile(file) : (editing.value ? familyPhoto(editing.value) : '')
}

function chatWith(family) {
  if (!isLoggedIn.value) { notify('请先登录后再联系寄养主人', 'warn'); navigate('/login'); return }
  chatFamily.value = family
}

async function submit() {
  if (!form.value.name.trim() || !form.value.address.trim()) {
    notify('请填写服务名称和地址', 'warn'); return
  }
  try {
    let saved
    if (editing.value) {
      saved = await api.put('/api/foster-families/' + editing.value.id, form.value)
    } else {
      saved = await api.post('/api/foster-families', form.value)
    }
    const id = saved?.id ?? editing.value?.id
    if (id && homeFile.value) await uploadPhoto('home', id, homeFile.value)
    notify(editing.value ? '寄养服务与照片已更新' : '已提交，等待管理员审核', 'success')
    formOpen.value = false
    await load()
  } catch (e) { notify(e.message, 'error') }
}

function statusLabel(status) {
  return ({ ACTIVE: '可预约', PENDING: '待审核', REJECTED: '未通过', PAUSED: '暂停中' })[status] || status
}

function detail(family) { navigate('/foster/' + family.id) }
</script>

<template>
  <PageHero kicker="安心托付 · 家庭式照护" title="寻找寄养家庭" description="浏览已上线的寄养服务，按城市、价格筛选，为毛孩子找一个临时的家。">
    <button class="button" type="button" @click="openCreate">+ 发布寄养服务</button>
  </PageHero>

  <section class="section-wrap page-body">
    <div class="toolbar">
      <div class="tabs">
        <button :class="{ active: tab === 'all' }" @click="tab = 'all'">全部寄养家庭</button>
        <button :class="{ active: tab === 'mine' }" @click="tab = 'mine'">我发布的服务</button>
      </div>
      <div class="filter-group">
        <input v-model="keyword" class="input search-input" type="search" placeholder="搜索名称、地址或服务介绍" />
        <input v-model="maxPrice" class="input price-input" type="number" min="0" placeholder="最高日价" />
      </div>
      <span class="result-count" v-if="!loading">{{ tab === 'mine' ? mine.length : visible.length }} 个结果</span>
    </div>

    <div v-if="loading" class="empty-state">正在加载寄养家庭…</div>
    <div v-else-if="tab === 'mine'" class="card-grid">
      <div v-if="!mine.length" class="empty-state">你还没有发布寄养服务。<button class="inline-link" @click="openCreate">立即发布</button></div>
      <article v-for="f in mine" :key="f.id" class="data-card">
        <div class="card-photo"><img :src="familyPhoto(f)" :alt="f.name + '的家庭环境'" loading="lazy" @error="e => e.target.style.display = 'none'" /></div>
        <div class="card-top"><span class="tag" :class="f.status.toLowerCase()">{{ statusLabel(f.status) }}</span><span class="card-id">#{{ f.id }}</span></div>
        <div class="family-owner"><img :src="familyPhoto(f)" alt="" @error="e => e.target.style.display = 'none'" /><span>{{ familyOwnerName(f) }} 的家</span></div>
        <h3>{{ f.name }}</h3>
        <p class="muted">{{ f.address }}</p>
        <p class="card-desc">{{ f.description || '这位寄养家庭还没有填写服务介绍。' }}</p>
        <div class="card-meta"><span>可接待 {{ f.capacity }} 只</span><strong>¥{{ Number(f.pricePerDay).toFixed(0) }}/天</strong></div>
        <div class="card-actions"><button class="button ghost small" @click="detail(f)">查看详情</button><button class="button ghost small" @click="openEdit(f)">编辑</button></div>
      </article>
    </div>
    <div v-else class="card-grid">
      <div v-if="!visible.length" class="empty-state">没有符合条件的寄养家庭，试试调整筛选条件。</div>
      <article v-for="f in visible" :key="f.id" class="data-card">
        <div class="card-photo"><img :src="familyPhoto(f)" :alt="f.name + '的家庭环境'" loading="lazy" @error="e => e.target.style.display = 'none'" /></div>
        <div class="card-top">
          <span class="tag" :class="f.status.toLowerCase()">{{ statusLabel(f.status) }}</span>
          <span class="card-id">#{{ f.id }}</span>
        </div>
        <div class="family-owner"><img :src="familyPhoto(f)" alt="" @error="e => e.target.style.display = 'none'" /><span>{{ familyOwnerName(f) }} · 寄养主人</span></div>
        <h3>{{ f.name }}</h3>
        <p class="muted">📍 {{ f.address }}</p>
        <p class="card-desc">{{ f.description || '家庭式照护，欢迎沟通宠物照护安排。' }}</p>
        <div class="card-meta"><span>可接待 {{ f.capacity }} 只</span><strong>¥{{ Number(f.pricePerDay).toFixed(0) }}/天</strong></div>
        <div class="card-actions"><button class="button small" @click="detail(f)">查看详情</button><button class="button ghost small" @click="chatWith(f)">💬 联系主人</button></div>
      </article>
    </div>
  </section>

  <div v-if="formOpen" class="modal-backdrop" @click.self="formOpen = false">
    <div class="modal">
      <div class="modal-head"><h2>{{ editing ? '编辑寄养服务' : '发布寄养服务' }}</h2><button class="icon-btn" @click="formOpen = false">✕</button></div>
      <label class="field"><span>服务名称</span><input v-model="form.name" class="input" maxlength="150" placeholder="例如：小满的宠物寄养家庭" /></label>
      <label class="field"><span>服务地址</span><input v-model="form.address" class="input" maxlength="500" placeholder="例如：上海市杨浦区梧桐街 11 号" /></label>
      <label class="field"><span>服务介绍</span><textarea v-model="form.description" class="input" rows="3" placeholder="照护方式、可提供的服务、接收条件等" /></label>
      <div class="field-row">
        <label class="field"><span>可接待数量</span><input v-model.number="form.capacity" class="input" type="number" min="1" /></label>
        <label class="field"><span>每日价格（元）</span><input v-model.number="form.pricePerDay" class="input" type="number" min="0" step="0.01" /></label>
      </div>
      <label class="field photo-field"><span>家庭环境照片（同时作为寄养家庭头像）</span>
        <span class="photo-picker"><img v-if="homePreview" :src="homePreview" alt="家庭环境预览" class="photo-picker-preview" /><span v-else class="photo-picker-empty">🏠 选择家庭环境照片</span><input type="file" accept="image/*" class="photo-file-input" @change="onPhotoChange" /></span>
      </label>
      <small class="hint">只展示家庭环境，不使用人物照片；未上传时自动分配室内环境照，图片压缩后保存在本机浏览器。</small>
      <div class="modal-actions"><button class="button ghost" @click="formOpen = false">取消</button><button class="button" @click="submit">{{ editing ? '保存修改' : '提交审核' }}</button></div>
    </div>
  </div>

  <ChatPanel :family="chatFamily" :open="!!chatFamily" @close="chatFamily = null" />
</template>
