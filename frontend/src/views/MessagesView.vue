<script setup>
import { computed, nextTick, ref, watch } from 'vue'
import { conversations, messages, sendMessage, markRead, removeConversation } from '../chat'
import { familyPhoto } from '../photos'
import { navigate } from '../router'
import { isLoggedIn, notify } from '../store'
import PageHero from '../components/PageHero.vue'

const list = computed(() => conversations())
const initialFamily = Number(new URLSearchParams(location.hash.split('?')[1] || '').get('family')) || null
const selected = ref(initialFamily)
const text = ref('')
const threadEnd = ref(null)

const current = computed(() => list.value.find(c => String(c.familyId) === String(selected.value)) || null)
const thread = computed(() => selected.value ? messages(selected.value) : [])
const pseudoFamily = computed(() => current.value ? { id: current.value.familyId, name: current.value.familyName } : null)

watch(list, (items) => {
  if (!items.length) { selected.value = null; return }
  if (!selected.value || !items.some(c => String(c.familyId) === String(selected.value))) {
    selected.value = items[0].familyId
  }
}, { immediate: true })

watch(selected, (id) => {
  if (id) markRead(id)
  scrollToEnd()
})
watch(() => thread.value.length, () => scrollToEnd())

function scrollToEnd() { nextTick(() => threadEnd.value?.scrollIntoView({ behavior: 'smooth', block: 'end' })) }

function select(id) { selected.value = id }

function submit() {
  if (!isLoggedIn.value) { notify('请先登录后再发送消息', 'warn'); navigate('/login'); return }
  if (!text.value.trim() || !pseudoFamily.value) return
  try {
    sendMessage(pseudoFamily.value, text.value)
    text.value = ''
  } catch (e) { notify(e.message, 'error') }
}

function preview(conv) {
  const last = conv.messages?.[conv.messages.length - 1]
  return last ? (last.from === 'me' ? '我：' : '主人：') + last.text : '打个招呼吧'
}

function timeLabel(value) {
  if (!value) return ''
  const date = new Date(value)
  return Number.isNaN(date.getTime()) ? '' : date.toLocaleDateString('zh-CN', { month: '2-digit', day: '2-digit' })
}

function remove(conv) {
  if (!confirm('确定删除与「' + conv.familyName + '」的对话吗？')) return
  removeConversation(conv.familyId)
  notify('对话已删除', 'success')
}
</script>

<template>
  <PageHero kicker="把问题问清楚，再放心托付" title="我的消息" description="和寄养主人直接沟通环境、档期与照护细节，所有对话都在这里。">
    <button class="button ghost" @click="navigate('/foster')">去找寄养家庭</button>
  </PageHero>

  <section class="section-wrap page-body">
    <div v-if="!list.length" class="empty-state">
      还没有和寄养主人的对话。<button class="inline-link" @click="navigate('/foster')">去寄养家庭主页聊聊</button>
    </div>
    <div v-else class="messages-layout">
      <aside class="conversation-list">
        <button v-for="conv in list" :key="conv.familyId" class="conversation-item" :class="{ active: String(conv.familyId) === String(selected) }" type="button" @click="select(conv.familyId)">
          <img class="conversation-avatar" :src="familyPhoto({ id: conv.familyId })" alt="" @error="e => e.target.style.display = 'none'" />
          <span class="conversation-copy">
            <strong>{{ conv.familyName }}</strong>
            <small>{{ preview(conv) }}</small>
          </span>
          <span v-if="conv.unread" class="unread-dot">{{ conv.unread }}</span>
        </button>
      </aside>

      <article v-if="current" class="conversation-main">
        <header class="conversation-head">
          <img class="chat-avatar" :src="familyPhoto({ id: current.familyId })" alt="" @error="e => e.target.style.display = 'none'" />
          <div>
            <strong>{{ current.familyName }}</strong>
            <small>寄养主人 · 在线沟通</small>
          </div>
          <button class="button ghost small" type="button" @click="navigate('/foster/' + current.familyId)">查看家庭</button>
          <button class="icon-btn" type="button" title="删除对话" @click="remove(current)">✕</button>
        </header>
        <div class="chat-thread message-thread">
          <div v-for="msg in thread" :key="msg.id" class="chat-bubble" :class="msg.from">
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
