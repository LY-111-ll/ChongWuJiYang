<script setup>
import { computed, ref, watch } from 'vue'
import { route, navigate, isActive } from './router'
import { auth, ui, isLoggedIn, isAdmin, clearSession } from './store'
import { unreadCount } from './chat'
import HomeView from './views/HomeView.vue'
import FosterView from './views/FosterView.vue'
import FosterDetailView from './views/FosterDetailView.vue'
import AdoptionView from './views/AdoptionView.vue'
import AdoptionDetailView from './views/AdoptionDetailView.vue'
import PetsView from './views/PetsView.vue'
import OrdersView from './views/OrdersView.vue'
import ApplicationsView from './views/ApplicationsView.vue'
import MessagesView from './views/MessagesView.vue'
import TeamsView from './views/TeamsView.vue'
import TeamCreateView from './views/TeamCreateView.vue'
import MyTeamsView from './views/MyTeamsView.vue'
import AuthView from './views/AuthView.vue'
import AdminView from './views/AdminView.vue'

const menuOpen = ref(false)
const userMenuOpen = ref(false)

const protectedPages = ['/pets', '/orders', '/applications', '/messages', '/admin', '/my-teams', '/teams/create']

const currentView = computed(() => {
  const path = route.path
  if (protectedPages.some(p => path === p || path.startsWith(p + '/')) && !isLoggedIn.value) {
    return AuthView
  }
  if (path === '/' || path === '') return HomeView
  if (path.startsWith('/foster/')) return FosterDetailView
  if (path === '/foster') return FosterView
  if (path.startsWith('/adoption/')) return AdoptionDetailView
  if (path === '/adoption') return AdoptionView
  if (path === '/pets') return PetsView
  if (path === '/orders') return OrdersView
  if (path === '/applications') return ApplicationsView
  if (path === '/messages') return MessagesView
  if (path === '/teams') return TeamsView
  if (path === '/teams/create') return TeamCreateView
  if (path === '/my-teams') return MyTeamsView
  if (path === '/login' || path === '/register') return AuthView
  if (path === '/admin') return AdminView
  return HomeView
})

watch(() => route.path, () => {
  menuOpen.value = false
  userMenuOpen.value = false
})

function go(to) {
  navigate(to)
}

function logout() {
  clearSession()
  userMenuOpen.value = false
  go('/')
}

const unread = computed(() => unreadCount())

// 角色只有两种：管理员与普通用户（个人 / 团队账号都属于普通用户）。
const roleLabel = computed(() => auth.user?.role === 'ADMIN' ? '管理员' : '普通用户')
</script>

<template>
  <div class="site-shell">
    <header class="topbar">
      <a class="brand" href="#/" @click.prevent="go('/')" aria-label="暖窝首页">
        <span class="brand-mark" aria-hidden="true">
          <svg viewBox="0 0 48 48" fill="none">
            <path d="M24 42c-2.1 0-3.8-.8-6-2.4C11.8 35 8 29.8 8 24.2c0-4.9 3.3-8.5 7.8-8.5 3.2 0 5.3 1.8 8.2 5 2.9-3.2 5-5 8.2-5 4.5 0 7.8 3.6 7.8 8.5 0 5.6-3.8 10.8-10 15.4-2.2 1.6-3.9 2.4-6 2.4Z" fill="currentColor"/>
            <circle cx="15" cy="10" r="4" fill="currentColor"/>
            <circle cx="24" cy="6.5" r="4" fill="currentColor"/>
            <circle cx="33" cy="10" r="4" fill="currentColor"/>
          </svg>
        </span>
        <span class="brand-copy"><strong>暖窝</strong><small>宠物寄养与领养平台</small></span>
      </a>

      <button class="menu-toggle" type="button" :aria-expanded="menuOpen" aria-label="切换导航菜单" @click="menuOpen = !menuOpen">
        <span></span><span></span><span></span>
      </button>

      <nav class="main-nav" :class="{ 'is-open': menuOpen }" aria-label="主导航">
        <a href="#/foster" :class="{ active: isActive('/foster') }" @click.prevent="go('/foster')">找寄养</a>
        <a href="#/adoption" :class="{ active: isActive('/adoption') }" @click.prevent="go('/adoption')">领养小伙伴</a>
        <a href="#/pets" :class="{ active: isActive('/pets') }" @click.prevent="go('/pets')">我的宠物</a>
        <a href="#/orders" :class="{ active: isActive('/orders') }" @click.prevent="go('/orders')">寄养订单</a>
        <a href="#/messages" :class="{ active: isActive('/messages') }" @click.prevent="go('/messages')">消息<span v-if="unread" class="nav-badge">{{ unread }}</span></a>
        <a href="#/teams" :class="{ active: isActive('/teams') }" @click.prevent="go('/teams')">加入组织</a>
        <a v-if="isAdmin" href="#/admin" :class="{ active: isActive('/admin') }" @click.prevent="go('/admin')">管理后台</a>
      </nav>

      <div class="nav-actions">
        <span v-if="auth.mode === 'demo'" class="mode-chip" title="后端未连接，使用浏览器本地示例数据">示例模式</span>
        <template v-if="isLoggedIn">
          <div class="user-menu-wrap">
            <button class="user-button" type="button" @click="userMenuOpen = !userMenuOpen">
              <span class="user-avatar">{{ auth.user.username.slice(0, 1).toUpperCase() }}</span>
              <span class="user-name">{{ auth.user.username }}</span>
              <span class="caret">▾</span>
            </button>
            <div v-if="userMenuOpen" class="user-dropdown">
              <div class="dropdown-head">
                <strong>{{ auth.user.username }}</strong>
                <small>{{ roleLabel }} · ID {{ auth.user.id }}</small>
              </div>
              <button type="button" @click="go('/messages')">我的消息</button>
              <button type="button" @click="go('/applications')">我的领养申请</button>
              <button type="button" @click="go('/my-teams')">我的团队</button>
              <button type="button" @click="go('/teams/create')">创建团队</button>
              <button v-if="isAdmin" type="button" @click="go('/admin')">管理后台</button>
              <button class="danger" type="button" @click="logout">退出登录</button>
            </div>
          </div>
        </template>
        <template v-else>
          <a class="login-link" href="#/login" @click.prevent="go('/login')">登录</a>
          <a class="button button-small" href="#/register" @click.prevent="go('/register')">加入暖窝 <span aria-hidden="true">↗</span></a>
        </template>
      </div>
    </header>

    <main id="top">
      <component :is="currentView" />
    </main>

    <footer class="footer">
      <a class="brand footer-brand" href="#/" @click.prevent="go('/')">
        <span class="brand-mark" aria-hidden="true">✿</span>
        <span class="brand-copy"><strong>暖窝</strong><small>让爱有个暖窝</small></span>
      </a>
      <span>用心照顾每一份信任</span>
      <span class="copyright">© 2026 暖窝宠物平台</span>
    </footer>

    <transition name="toast">
      <div v-if="ui.notice" class="toast" :class="ui.noticeType">{{ ui.notice }}</div>
    </transition>
    <div v-if="ui.loading" class="loading-mask">加载中…</div>
  </div>
</template>
