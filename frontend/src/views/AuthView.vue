<script setup>
import { computed, ref } from 'vue'
import { route, navigate } from '../router'
import { api } from '../api'
import { auth, saveSession, notify, isLoggedIn } from '../store'

const mode = computed(() => route.path === '/register' ? 'register' : 'login')
const form = ref({ username: '', password: '', confirm: '', accountType: 'PERSONAL' })
const busy = ref(false)
const error = ref('')

async function submit() {
  error.value = ''
  const username = form.value.username.trim()
  if (!username || !form.value.password) {
    error.value = '请填写用户名和密码'; return
  }
  if (username.length > 50) {
    error.value = '用户名长度需在 1-50 字之间'; return
  }
  if (mode.value === 'register' && form.value.password.length < 8) {
    error.value = '密码至少 8 位'; return
  }
  if (mode.value === 'register' && form.value.password !== form.value.confirm) {
    error.value = '两次输入的密码不一致'; return
  }
  busy.value = true
  try {
    const payload = mode.value === 'register'
      ? { username: form.value.username.trim(), password: form.value.password, accountType: form.value.accountType }
      : { username: form.value.username.trim(), password: form.value.password }
    const response = await api.post('/api/auth/' + (mode.value === 'register' ? 'register' : 'login'), payload)
    saveSession(response)
    notify(mode.value === 'register' ? '注册成功，欢迎来到暖窝' : '登录成功，欢迎回来', 'success')
    navigate('/')
  } catch (e) {
    error.value = e.message
  } finally {
    busy.value = false
  }
}

function switchMode(path) { navigate(path); error.value = '' }
</script>

<template>
  <section class="auth-page section-wrap">
    <div class="auth-card">
      <div class="auth-illustration">
        <span class="auth-mark">✿</span>
        <h2>让爱有个暖窝</h2>
        <p>注册后即可创建宠物档案、预约寄养服务、申请领养，让每一次照护都有迹可循。</p>
        <div class="auth-points">
          <span>✓ 管理宠物健康档案</span>
          <span>✓ 在线预约寄养服务</span>
          <span>✓ 跟进领养申请进度</span>
        </div>
      </div>

      <div class="auth-form-wrap">
        <div class="auth-tabs">
          <button :class="{ active: mode === 'login' }" @click="switchMode('/login')">登录</button>
          <button :class="{ active: mode === 'register' }" @click="switchMode('/register')">注册</button>
        </div>
        <h1>{{ mode === 'login' ? '欢迎回来' : '加入暖窝' }}</h1>
        <p class="muted">{{ mode === 'login' ? '登录后继续照顾你的小伙伴' : '创建一个账号，开始温暖旅程' }}</p>

        <form @submit.prevent="submit">
          <label class="field"><span>用户名（1-50 字）</span><input v-model="form.username" class="input" maxlength="50" autocomplete="username" placeholder="请输入用户名" /></label>
          <label class="field"><span>密码</span><input v-model="form.password" class="input" type="password" autocomplete="current-password" placeholder="至少 8 位" /></label>
          <label v-if="mode === 'register'" class="field"><span>确认密码</span><input v-model="form.confirm" class="input" type="password" autocomplete="new-password" placeholder="再次输入密码" /></label>
          <label v-if="mode === 'register'" class="field"><span>账号类型</span>
            <select v-model="form.accountType" class="input"><option value="PERSONAL">个人</option><option value="TEAM">团队 / 公益组织</option></select>
          </label>
          <p class="hint">平台角色只有「管理员」和「普通用户」：个人账号与团队账号注册后均为普通用户。</p>
          <p v-if="error" class="form-error">{{ error }}</p>
          <button class="button full" type="submit" :disabled="busy">{{ busy ? '请稍候…' : mode === 'login' ? '登录' : '注册并登录' }}</button>
        </form>
        <p class="auth-switch">
          {{ mode === 'login' ? '还没有账号？' : '已经有账号？' }}
          <button class="inline-link" @click="switchMode(mode === 'login' ? '/register' : '/login')">{{ mode === 'login' ? '立即注册' : '去登录' }}</button>
        </p>
        <div v-if="auth.mode === 'demo'" class="demo-hint">
          示例模式：管理员固定账号 <b>LY</b> / <b>qweasdzxc</b>；普通用户可用 <b>pet_user_0001</b> 登录（密码任意 8 位及以上）。数据保存在本机浏览器。
        </div>
        <p v-if="isLoggedIn" class="hint">你已登录，可直接浏览网站。</p>
      </div>
    </div>
  </section>
</template>
