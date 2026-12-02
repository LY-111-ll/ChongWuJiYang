<script setup>
import { computed, nextTick, ref, watch } from 'vue'
import {
  conversations, messages, sendMessage, markRead, removeConversation,
  hostConversations, hostMessages, sendHostMessage, markHostRead, removeHostConversation,
} from '../chat'
import { familyPhoto } from '../photos'
import { navigate, route } from '../router'
import { isLoggedIn, notify } from '../store'
import PageHero from '../components/PageHero.vue'

const mode = ref(route.query.mode === 'host' ? 'host' : 'guest')
const list = computed(() => mode.value === 'host' ? hostConversations() : conversations())

const conversationKey = (conv) => mode.value === 'host'
  ? `${conv.familyId}|${conv.userKey}`
  : String(conv.familyId)

const selected = ref(null)
const text = ref('')
const threadEnd = ref(null)

const current = computed(() => list.value.find(c => conversationKey(c) === selected.value) || null)
const thread = computed(() => {
  if (!current.value) return []
  return mode.value === 'host'
    ? hostMessages(current.value.familyId, current.value.userKey)
    : messages(current.value.familyId)
})

watch(() => route.query, (query) => {
  const nextMode = query.mode === 'host' ? 'host' : 'guest'
  if (nextMode !== mode.value) {
    mode.value = nextMode
    selected.value = null
  }
  if (query.family) {
    const target = list.value.find(c => String(c.familyId) === String(query.family))
    if (target) selected.value = conversationKey(target)
  }
}, { immediate: true, deep: true })

watch(list, (items) => {
  if (!items.length) { selected.value = null; return }
  if (!selected.value || !items.some(c => conversationKey(c) === selected.value)) {
    selected.value = conversationKey(items[0])
  }
}, { immediate: true })

watch(selected, () => {
  if (!current.value) return
  if (mode.value === 'host') markHostRead(current.value.familyId, current.value.userKey)
  else markRead(current.value.familyId)
  scrollToEnd()
})
watch(() => thread.value.length, () => scrollToEnd())

function scrollToEnd() { nextTick(() => threadEnd.value?.scrollIntoView({ behavior: 'smooth', block: 'end' })) }

function select(conv) { selected.value = conversationKey(conv) }
function switchMode(next) { mode.value = next; selected.value = null }

function submit() {
  if (!isLoggedIn.value) { notify('请先登录后再发送消息', 'warn'); navigate('/login'); return }
  if (!text.value.trim() || !current.value) return
  try {
    if (mode.value === 'host') {
      sendHostMessage(current.value.familyId, current.value.userKey, text.value)
    } else {
      sendMessage({ id: current.value.familyId, name: current.value.familyName }, text.value)
    }
    text.value = ''
  } catch (e) { notify(e.message, 'error') }
}

function outgoing(msg) {
  return mode.value === 'host' ? msg.from === 'host' : msg.from === 'me'
}

function preview(conv) {
  const last = conv.messages?.[conv.messages.length - 1]
  if (!last) return '打个招呼吧'
  const mine = mode.value === 'host' ? last.from === 'host' : last.from === 'me'
  const prefix = mine ? '我：' : (mode.value === 'host' ? `${conv.guestName}：` : '主人：')
  return prefix + last.text
}

function timeLabel(value) {
  if (!value) return ''
  const date = new Date(value)
  return Number.isNaN(date.getTime()) ? '' : date.toLocaleDateString('zh-CN', { month: '2-digit', day: '2-digit' })
}

function remove(conv) {
  const label = mode.value === 'host' ? conv.guestName : conv.familyName
  if (!confirm('确定删除与「' + label + '」的对话吗？')) return
  if (mode.value === 'host') removeHostConversation(conv.familyId, conv.userKey)
  else removeConversation(conv.familyId)
  notify('对话已删除', 'success')
}
</script>

<template>
  <PageHero kicker="把问题问清楚，再放心托付" title="我的消息" description="和寄养主人直接沟通环境、档期与照护细节；发布服务后，也能在这里收到咨询。">
    <button class="button ghost" @click="navigate('/foster')">去找寄养家庭</button>
  </PageHero>

  <section class="section-wrap page-body">
    <div class="toolbar">
      <div class="tabs">
        <button :class="{ active: mode === 'guest' }" @click="switchMode('guest')">我发起的对话</button>
        <button :class="{ active: mode === 'host' }" @click="switchMode('host')">收到的咨询</button>
      </div>
      <span class="result-count">{{ list.length }} 个对话</span>
    </div>

    <div v-if="!list.length" class="empty-state">
      <template v-if="mode === 'host'">
        你发布的寄养服务还没有收到咨询。<button class="inline-link" @click="navigate('/orders')">查看已发布服务</button>
      </template>
      <template v-else>
        还没有和寄养主人的对话。<button class="inline-link" @click="navigate('/foster')">去寄养家庭主页聊聊</button>
      </template>
    </div>
    <div v-else class="messages-layout">
      <aside class="conversation-list">
        <button v-for="conv in list" :key="conversationKey(conv)" class="conversation-item" :class="{ active: conversationKey(conv) === selected }" type="button" @click="select(conv)">
          <img class="conversation-avatar" :src="familyPhoto({ id: conv.familyId })" alt="" @error="e => e.target.style.display = 'none'" />
          <span class="conversation-copy">
            <strong>{{ mode === 'host' ? conv.guestName : conv.familyName }}</strong>
            <small>{{ mode === 'host' ? conv.familyName + ' · ' : '' }}{{ preview(conv) }}</small>
          </span>
          <span v-if="mode === 'host' ? conv.hostUnread : conv.guestUnread" class="unread-dot">{{ mode === 'host' ? conv.hostUnread : conv.guestUnread }}</span>
        </button>
      </aside>

      <article v-if="current" class="conversation-main">
        <header class="conversation-head">
          <img class="chat-avatar" :src="familyPhoto({ id: current.familyId })" alt="" @error="e => e.target.style.display = 'none'" />
          <div>
            <strong>{{ mode === 'host' ? current.guestName : current.familyName }}</strong>
            <small>{{ mode === 'host' ? '咨询者 · 你的寄养服务' : '寄养主人 · 在线沟通' }}</small>
          </div>
          <button class="button ghost small" type="button" @click="navigate('/foster/' + current.familyId)">查看服务</button>
          <button class="icon-btn" type="button" title="删除对话" @click="remove(current)">✕</button>
        </header>
        <div class="chat-thread message-thread">
          <div v-for="msg in thread" :key="msg.id" class="chat-bubble" :class="outgoing(msg) ? 'me' : 'host'">
            <span>{{ msg.text }}</span>
            <small>{{ timeLabel(msg.time) }}</small>
          </div>
          <div ref="threadEnd"></div>
        </div>
        <form class="chat-compose" @submit.prevent="submit">
          <input v-model="text" class="input" maxlength="500" placeholder="写下你想说的话…" />
          <button class="button small" type="submit">发送</button>
        </form>
      </article>
    </div>
  </section>
</template>
