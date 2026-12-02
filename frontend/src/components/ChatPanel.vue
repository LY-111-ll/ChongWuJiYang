<script setup>
import { computed, nextTick, ref, watch } from 'vue'
import { messages, sendMessage, markRead } from '../chat'
import { familyOwnerName, familyPhoto } from '../photos'
import { isLoggedIn, notify } from '../store'
import { navigate } from '../router'

const props = defineProps({
  family: { type: Object, default: null },
  open: { type: Boolean, default: false },
})
const emit = defineEmits(['close'])

const text = ref('')
const threadEnd = ref(null)
const thread = computed(() => props.family ? messages(props.family.id) : [])

watch(() => props.open, (open) => {
  if (open && props.family) {
    markRead(props.family.id)
    scrollToEnd()
  }
})
watch(() => thread.value.length, () => scrollToEnd())

function scrollToEnd() {
  nextTick(() => threadEnd.value?.scrollIntoView({ behavior: 'smooth', block: 'end' }))
}

function submit() {
  if (!isLoggedIn.value) {
    emit('close')
    notify('请先登录后再联系寄养主人', 'warn')
    navigate('/login')
    return
  }
  if (!text.value.trim()) return
  try {
    sendMessage(props.family, text.value)
    text.value = ''
  } catch (e) {
    notify(e.message, 'error')
  }
}

function quick(content) { text.value = content }

function timeLabel(value) {
  if (!value) return ''
  const date = new Date(value)
  return Number.isNaN(date.getTime()) ? '' : date.toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit' })
}
</script>

<template>
  <div v-if="open && family" class="modal-backdrop chat-backdrop" @click.self="emit('close')">
    <section class="chat-panel" role="dialog" aria-label="与寄养主人沟通">
      <header class="chat-head">
        <img class="chat-avatar" :src="familyPhoto(family)" :alt="family.name + '的家庭环境'" @error="e => e.target.style.display = 'none'" />
        <div class="chat-head-copy">
          <strong>{{ familyOwnerName(family) }}</strong>
          <small>{{ family.name }} · 通常回复很快</small>
        </div>
        <button class="icon-btn" type="button" aria-label="关闭" @click="emit('close')">✕</button>
      </header>

      <div class="chat-thread">
        <div class="chat-intro">
          <img class="chat-intro-avatar" :src="familyPhoto(family)" alt="" @error="e => e.target.style.display = 'none'" />
          <p>你好，我是「{{ family.name }}」的寄养主人。想了解环境、档期或费用，都可以直接问我。</p>
        </div>
        <div v-for="msg in thread" :key="msg.id" class="chat-bubble" :class="msg.from">
          <span>{{ msg.text }}</span>
          <small>{{ timeLabel(msg.time) }}</small>
        </div>
        <div ref="threadEnd"></div>
      </div>

      <div class="chat-quick">
        <button v-for="item in ['还有空位吗？', '可以看看环境吗？', '费用怎么算？']" :key="item" type="button" @click="quick(item)">{{ item }}</button>
      </div>
      <form class="chat-compose" @submit.prevent="submit">
        <input v-model="text" class="input" maxlength="500" placeholder="输入想对主人说的话…" />
        <button class="button small" type="submit">发送</button>
      </form>
      <p class="chat-footnote">演示模式下对话保存在此浏览器中；服务主人登录后在「消息 → 收到的咨询」即可看到并回复。</p>
    </section>
  </div>
</template>
