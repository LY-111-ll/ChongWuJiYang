import { ref } from 'vue'
import { demoData } from './demo-data'

// 照片分为两类：pet（宠物照）、home（寄养家庭环境照，同时作为家庭头像）。
// 素材放在 public/photos，构建后会被原样复制，无需依赖外部网络。
const PHOTO_BASE = (import.meta.env.BASE_URL || '/').replace(/\/$/, '') + '/photos/'
const PRESETS = {
  pet: {
    CAT: ['pet-cat-1.jpg', 'pet-cat-2.jpg', 'pet-cat-3.jpg', 'pet-cat-4.jpg', 'pet-cat-5.jpg'],
    DOG: ['pet-dog-1.jpg', 'pet-dog-2.jpg', 'pet-dog-3.jpg', 'pet-dog-4.jpg', 'pet-dog-5.jpg'],
    RABBIT: ['pet-rabbit-1.jpg'],
    OTHER: ['pet-cat-1.jpg', 'pet-dog-1.jpg', 'pet-rabbit-1.jpg'],
  },
  home: ['home-1.jpg', 'home-2.jpg', 'home-3.jpg', 'home-4.jpg', 'home-5.jpg', 'home-6.jpg'],
}

const OVERRIDE_KEY = 'warmhome.photo-overrides'
// 供 Vue 依赖追踪：替换照片后各页面的图片会自动刷新。
export const photoVersion = ref(0)

function touch() { photoVersion.value += 1 }

function allOverrides() {
  try {
    const raw = localStorage.getItem(OVERRIDE_KEY)
    return raw ? JSON.parse(raw) : {}
  } catch {
    return {}
  }
}

function saveOverrides(data) {
  localStorage.setItem(OVERRIDE_KEY, JSON.stringify(data))
  touch()
}

export function getPhoto(kind, id) {
  photoVersion.value // 建立依赖，上传后自动刷新
  if (id === undefined || id === null || id === '') return ''
  return allOverrides()[kind]?.[String(id)] || ''
}

export function clearPhoto(kind, id) {
  const data = allOverrides()
  if (data[kind]) {
    delete data[kind][String(id)]
    saveOverrides(data)
  }
}

function preset(kind, id, group) {
  const list = PRESETS[kind][group] || PRESETS[kind].OTHER || PRESETS[kind]
  const index = Math.abs(Number(id) || 1) % list.length
  return PHOTO_BASE + list[index]
}

/** 宠物照片：优先使用用户上传 → 后端返回字段 → 按物种与 ID 分配的内置照片。 */
export function petPhoto(pet) {
  photoVersion.value
  if (!pet) return ''
  return getPhoto('pet', pet.id) || pet.photoUrl || pet.imageUrl || preset('pet', pet.id || 1, pet.species || 'OTHER')
}

/** 寄养环境照：优先使用上传 → 后端扩展字段 → 内置居家照片。 */
export function familyPhoto(family) {
  photoVersion.value
  if (!family) return ''
  return getPhoto('home', family.id) || family.environmentUrl || family.photoUrl || preset('home', family.id || 1)
}

/** 示例数据中能查到主人用户名时展示真实姓名，否则使用通用称呼。 */
export function familyOwnerName(family) {
  if (!family) return '寄养主人'
  const user = demoData.users.find(u => u.id === family.ownerUserId)
  return user?.username || '寄养主人'
}

function readAsDataUrl(file) {
  return new Promise((resolve, reject) => {
    const reader = new FileReader()
    reader.onload = () => resolve(reader.result)
    reader.onerror = () => reject(new Error('读取图片失败'))
    reader.readAsDataURL(file)
  })
}

function compress(dataUrl, maxSide = 1000, quality = 0.78) {
  return new Promise(resolve => {
    const image = new Image()
    image.onload = () => {
      const scale = Math.min(1, maxSide / Math.max(image.width, image.height))
      const canvas = document.createElement('canvas')
      canvas.width = Math.max(1, Math.round(image.width * scale))
      canvas.height = Math.max(1, Math.round(image.height * scale))
      canvas.getContext('2d').drawImage(image, 0, 0, canvas.width, canvas.height)
      resolve(canvas.toDataURL('image/jpeg', quality))
    }
    image.onerror = () => resolve(dataUrl)
    image.src = dataUrl
  })
}

/** 上传的照片压缩后存在浏览器本地；后端将来提供图片接口时可替换为服务端上传。 */
export async function uploadPhoto(kind, id, file) {
  if (!file) return ''
  if (!String(file.type || '').startsWith('image/')) throw new Error('请选择图片文件')
  if (file.size > 12 * 1024 * 1024) throw new Error('图片过大，请选择 12MB 以内的文件')
  const raw = await readAsDataUrl(file)
  const data = await compress(raw)
  const all = allOverrides()
  all[kind] = all[kind] || {}
  all[kind][String(id)] = data
  try {
    saveOverrides(all)
  } catch {
    throw new Error('浏览器本地空间不足，请换一张更小的图片')
  }
  return data
}

/** 供表单在选择文件后立即预览，不写入本地存储。 */
export function previewFile(file) {
  if (!file || !String(file.type || '').startsWith('image/')) return ''
  return URL.createObjectURL(file)
}
