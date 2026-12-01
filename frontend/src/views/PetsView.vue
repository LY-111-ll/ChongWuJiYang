<script setup>
import { onMounted, ref } from 'vue'
import { api } from '../api'
import { navigate } from '../router'
import { notify } from '../store'
import { clearPhoto, getPhoto, petPhoto, previewFile, uploadPhoto } from '../photos'
import PageHero from '../components/PageHero.vue'

const pets = ref([])
const loading = ref(true)
const formOpen = ref(false)
const editing = ref(null)
const blank = () => ({ name: '', species: 'CAT', breed: '', gender: 'UNKNOWN', birthDate: '', weightKg: '', healthNotes: '' })
const form = ref(blank())
const photoFile = ref(null)
const photoPreview = ref('')

onMounted(async () => {
  try { pets.value = await api.get('/api/pets') }
  catch (e) { notify(e.message, 'error') }
  finally { loading.value = false }
})

function openCreate() {
  editing.value = null
  form.value = blank()
  photoFile.value = null
  photoPreview.value = ''
  formOpen.value = true
}
function openEdit(pet) {
  editing.value = pet
  form.value = {
    name: pet.name, species: pet.species, breed: pet.breed || '', gender: pet.gender || 'UNKNOWN',
    birthDate: pet.birthDate || '', weightKg: pet.weightKg ?? '', healthNotes: pet.healthNotes || '',
  }
  photoFile.value = null
  photoPreview.value = getPhoto('pet', pet.id) || pet.photoUrl || petPhoto(pet)
  formOpen.value = true
}

function onPhotoChange(event) {
  const file = event.target.files?.[0] || null
  photoFile.value = file
  photoPreview.value = file ? previewFile(file) : (editing.value ? petPhoto(editing.value) : '')
}

async function submit() {
  if (!form.value.name.trim() || !form.value.species) { notify('请填写宠物名字和种类', 'warn'); return }
  const payload = { ...form.value }
  if (!payload.birthDate) delete payload.birthDate
  if (payload.weightKg === '') delete payload.weightKg
  else payload.weightKg = Number(payload.weightKg)
  try {
    let saved
    if (editing.value) {
      saved = await api.put('/api/pets/' + editing.value.id, payload)
      pets.value = pets.value.map(p => p.id === saved.id ? saved : p)
    } else {
      saved = await api.post('/api/pets', payload)
      pets.value.unshift(saved)
    }
    if (photoFile.value) await uploadPhoto('pet', saved.id, photoFile.value)
    notify(editing.value ? '宠物档案与照片已更新' : '宠物档案已创建', 'success')
    formOpen.value = false
  } catch (e) { notify(e.message, 'error') }
}

async function remove(pet) {
  if (!confirm('确定要删除「' + pet.name + '」的档案吗？')) return
  try {
    await api.delete('/api/pets/' + pet.id)
    clearPhoto('pet', pet.id)
    pets.value = pets.value.filter(p => p.id !== pet.id)
    notify('档案已删除', 'success')
  } catch (e) { notify(e.message, 'error') }
}

function petIcon(species) {
  return ({ CAT: '🐱', DOG: '🐶', RABBIT: '🐰' })[species] || '🐾'
}
function genderLabel(g) {
  return ({ MALE: '男孩', FEMALE: '女孩' })[g] || '未知'
}
</script>

<template>
  <PageHero kicker="照顾好每一天" title="我的宠物" description="为毛孩子建立档案，记录品种、生日和日常照护需求。">
    <button class="button" @click="openCreate">+ 新建宠物档案</button>
  </PageHero>

  <section class="section-wrap page-body">
    <div v-if="loading" class="empty-state">正在加载宠物档案…</div>
    <div v-else-if="!pets.length" class="empty-state">
      你还没有宠物档案。<button class="inline-link" @click="openCreate">现在创建一份</button>
    </div>
    <div v-else class="card-grid">
      <article v-for="pet in pets" :key="pet.id" class="data-card pet-card">
        <div class="card-photo"><span class="photo-fallback">{{ petIcon(pet.species) }}</span><img :src="petPhoto(pet)" :alt="pet.name + '的照片'" loading="lazy" @error="e => e.target.style.display = 'none'" /></div>
        <div class="card-top"><span class="tag" :class="pet.status === 'ACTIVE' ? 'active' : 'seeking'">{{ pet.status === 'ACTIVE' ? '正常' : pet.status }}</span><span class="card-id">#{{ pet.id }}</span></div>
        <h3>{{ pet.name }}</h3>
        <p class="muted">{{ pet.breed || pet.species }} · {{ genderLabel(pet.gender) }}</p>
        <div class="info-grid compact">
          <div><small>生日</small><strong>{{ pet.birthDate || '未知' }}</strong></div>
          <div><small>体重</small><strong>{{ pet.weightKg ? pet.weightKg + ' kg' : '未知' }}</strong></div>
        </div>
        <p class="card-desc">{{ pet.healthNotes || '暂无健康备注' }}</p>
        <div class="card-actions">
          <button class="button ghost small" @click="openEdit(pet)">编辑</button>
          <button class="button ghost small danger-text" @click="remove(pet)">删除</button>
          <button class="button small" @click="navigate('/foster')">找寄养</button>
        </div>
      </article>
    </div>
  </section>

  <div v-if="formOpen" class="modal-backdrop" @click.self="formOpen = false">
    <div class="modal">
      <div class="modal-head"><h2>{{ editing ? '编辑宠物档案' : '新建宠物档案' }}</h2><button class="icon-btn" @click="formOpen = false">✕</button></div>
      <div class="field-row">
        <label class="field"><span>名字</span><input v-model="form.name" class="input" maxlength="100" placeholder="宠物的名字" /></label>
        <label class="field"><span>种类</span><select v-model="form.species" class="input"><option value="CAT">猫</option><option value="DOG">狗</option><option value="RABBIT">兔</option><option value="OTHER">其他</option></select></label>
      </div>
      <div class="field-row">
        <label class="field"><span>品种</span><input v-model="form.breed" class="input" maxlength="100" placeholder="例如：中华田园猫" /></label>
        <label class="field"><span>性别</span><select v-model="form.gender" class="input"><option value="UNKNOWN">未知</option><option value="MALE">男孩</option><option value="FEMALE">女孩</option></select></label>
      </div>
      <div class="field-row">
        <label class="field"><span>出生日期</span><input v-model="form.birthDate" class="input" type="date" /></label>
        <label class="field"><span>体重（kg）</span><input v-model="form.weightKg" class="input" type="number" min="0" step="0.01" /></label>
      </div>
      <label class="field"><span>健康备注</span><textarea v-model="form.healthNotes" class="input" rows="3" placeholder="疫苗、过敏、饮食偏好等" /></label>
      <label class="field photo-field"><span>宠物照片</span>
        <span class="photo-picker">
          <img v-if="photoPreview" :src="photoPreview" alt="照片预览" class="photo-picker-preview" />
          <span v-else class="photo-picker-empty">📷 点击选择照片</span>
          <input type="file" accept="image/*" class="photo-file-input" @change="onPhotoChange" />
        </span>
        <small class="hint">支持 JPG / PNG / WebP，不超过 12MB；未上传时自动使用内置示例照片。</small>
      </label>
      <div class="modal-actions"><button class="button ghost" @click="formOpen = false">取消</button><button class="button" @click="submit">{{ editing ? '保存修改' : '创建档案' }}</button></div>
    </div>
  </div>
</template>
