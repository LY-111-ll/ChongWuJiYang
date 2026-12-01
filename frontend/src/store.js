import { reactive, computed } from 'vue'

const TOKEN_KEY = 'warmhome.token'
const USER_KEY = 'warmhome.user'

function readJson(key, fallback) {
  try {
    const raw = localStorage.getItem(key)
    return raw ? JSON.parse(raw) : fallback
  } catch {
    return fallback
  }
}

export const auth = reactive({
  token: localStorage.getItem(TOKEN_KEY) || '',
  user: readJson(USER_KEY, null),
  mode: 'unknown', // 'live' | 'demo'
})

export const isLoggedIn = computed(() => Boolean(auth.token && auth.user))
export const isAdmin = computed(() => isLoggedIn.value && auth.user.role === 'ADMIN')

export function saveSession(response) {
  auth.token = response.accessToken
  auth.user = response.user
  localStorage.setItem(TOKEN_KEY, response.accessToken)
  localStorage.setItem(USER_KEY, JSON.stringify(response.user))
}

export function clearSession() {
  auth.token = ''
  auth.user = null
  localStorage.removeItem(TOKEN_KEY)
  localStorage.removeItem(USER_KEY)
}

export const ui = reactive({
  notice: '',
  noticeType: 'info',
  loading: false,
})

let noticeTimer
export function notify(message, type = 'info') {
  ui.notice = message
  ui.noticeType = type
  clearTimeout(noticeTimer)
  noticeTimer = setTimeout(() => { ui.notice = '' }, 3800)
}
