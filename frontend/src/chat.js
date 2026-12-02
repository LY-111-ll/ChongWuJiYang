import { ref } from 'vue'
import { auth } from './store'

// 后端还没有会话接口，沟通数据暂存在浏览器本地。
// 一条会话同时记录咨询者（userKey）与服务主人（hostKey），
// 因此发布者登录后也能收到并回复其他用户的咨询。
const CHAT_KEY = 'warmhome.chats'
export const chatVersion = ref(0)

const keyOf = (value) => String(value ?? 'guest')

function normalize(conversation) {
  const guestUnread = conversation.guestUnread ?? conversation.unread ?? 0
  return {
    ...conversation,
    familyId: conversation.familyId,
    familyName: conversation.familyName || '寄养家庭',
    userKey: keyOf(conversation.userKey ?? conversation.guestKey),
    guestName: conversation.guestName || '访客',
    hostKey: conversation.hostKey != null ? keyOf(conversation.hostKey) : null,
    messages: (conversation.messages || []).map((message) => ({
      ...message,
      from: message.from === 'host' ? 'host' : 'me',
    })),
    guestUnread,
    hostUnread: conversation.hostUnread ?? 0,
    unread: guestUnread,
    updatedAt: conversation.updatedAt || 0,
  }
}

function read() {
  try {
    const raw = localStorage.getItem(CHAT_KEY)
    const list = raw ? JSON.parse(raw) : []
    return Array.isArray(list) ? list.map(normalize) : []
  } catch {
    return []
  }
}

function write(list) {
  localStorage.setItem(CHAT_KEY, JSON.stringify(list))
  chatVersion.value += 1
}

function ownerKey() { return keyOf(auth.user?.id ?? 'guest') }
function ownerName() { return auth.user?.username || '访客' }

function replyFor(text) {
  const value = String(text || '')
  if (/价格|费用|多少钱|收费/.test(value)) return '费用按天计算，我可以按你的日期帮你确认总价，也可以先看看家庭环境照片～'
  if (/空位|档期|时间|日期|有空/.test(value)) return '最近档期相对宽松，方便的话把宠物情况和入住日期发我，我帮你核对一下～'
  if (/猫|狗|兔|宠物|体型|疫苗/.test(value)) return '没问题，可以先告诉我它的品种、体重和照护习惯，我会提前做好准备。'
  if (/环境|照片|房间|家里/.test(value)) return '家庭环境照片已经上传啦，有独立活动区域，也可以约时间实地看看。'
  return '收到啦！我一般会尽快回复，你也可以留言具体日期和宠物情况，我们慢慢沟通。'
}

function newMessage(from, text, senderKey) {
  return { id: Date.now() + Math.random(), from, text, time: new Date().toISOString(), senderKey }
}

// ---- 咨询者视角 ----

export function conversations() {
  chatVersion.value
  const me = ownerKey()
  return read()
    .filter(c => c.userKey === me)
    .sort((a, b) => (b.updatedAt || 0) - (a.updatedAt || 0))
}

export function messages(familyId) {
  chatVersion.value
  return read().find(c => c.userKey === ownerKey() && String(c.familyId) === String(familyId))?.messages || []
}

/** 咨询者发送消息；演示模式下主人会自动回复，便于体验完整流程。 */
export function sendMessage(family, text) {
  const content = String(text || '').trim()
  if (!content || !family) return messages(family?.id)
  const list = read()
  const me = ownerKey()
  const hostKey = family.ownerUserId != null ? keyOf(family.ownerUserId) : null
  let conv = list.find(c => c.userKey === me && String(c.familyId) === String(family.id))
  if (!conv) {
    conv = {
      familyId: Number(family.id), familyName: family.name || '寄养家庭',
      userKey: me, guestName: ownerName(), hostKey,
      messages: [], guestUnread: 0, hostUnread: 0, updatedAt: Date.now(),
    }
    list.push(conv)
  }
  // 老会话补齐主人信息，让发布者也能看到历史咨询
  if (!conv.hostKey && hostKey) conv.hostKey = hostKey
  conv.messages.push(newMessage('me', content, me))
  conv.updatedAt = Date.now()
  conv.hostUnread = (conv.hostUnread || 0) + 1
  write(list)

  window.setTimeout(() => {
    const fresh = read()
    const target = fresh.find(c => c.userKey === me && String(c.familyId) === String(family.id))
    if (!target) return
    target.messages.push(newMessage('host', replyFor(content), target.hostKey || 'host'))
    target.guestUnread = (target.guestUnread || 0) + 1
    target.updatedAt = Date.now()
    write(fresh)
  }, 900 + Math.random() * 500)
  return messages(family.id)
}

export function markRead(familyId) {
  const list = read()
  const conv = list.find(c => c.userKey === ownerKey() && String(c.familyId) === String(familyId))
  if (conv && conv.guestUnread) {
    conv.guestUnread = 0
    conv.unread = 0
    write(list)
  }
}

export function removeConversation(familyId) {
  const list = read().filter(c => !(c.userKey === ownerKey() && String(c.familyId) === String(familyId)))
  write(list)
}

// ---- 服务主人（发布者）视角 ----

export function hostConversations() {
  chatVersion.value
  const me = ownerKey()
  return read()
    .filter(c => c.hostKey === me)
    .sort((a, b) => (b.updatedAt || 0) - (a.updatedAt || 0))
}

export function conversationsForFamily(familyId) {
  chatVersion.value
  return hostConversations().filter(c => String(c.familyId) === String(familyId))
}

export function hostMessages(familyId, guestKey) {
  chatVersion.value
  return read().find(c => c.hostKey === ownerKey()
    && String(c.familyId) === String(familyId) && c.userKey === keyOf(guestKey))?.messages || []
}

/** 主人回复某位咨询者，对方下次打开消息页即可看到。 */
export function sendHostMessage(familyId, guestKey, text) {
  const content = String(text || '').trim()
  if (!content) return
  const list = read()
  const conv = list.find(c => c.hostKey === ownerKey()
    && String(c.familyId) === String(familyId) && c.userKey === keyOf(guestKey))
  if (!conv) throw new Error('未找到该咨询对话')
  conv.messages.push(newMessage('host', content, ownerKey()))
  conv.guestUnread = (conv.guestUnread || 0) + 1
  conv.updatedAt = Date.now()
  write(list)
}

export function markHostRead(familyId, guestKey) {
  const list = read()
  const conv = list.find(c => c.hostKey === ownerKey()
    && String(c.familyId) === String(familyId) && c.userKey === keyOf(guestKey))
  if (conv && conv.hostUnread) {
    conv.hostUnread = 0
    write(list)
  }
}

export function removeHostConversation(familyId, guestKey) {
  const list = read().filter(c => !(c.hostKey === ownerKey()
    && String(c.familyId) === String(familyId) && c.userKey === keyOf(guestKey)))
  write(list)
}

// ---- 未读数 ----

export function guestUnreadCount() {
  chatVersion.value
  return conversations().reduce((sum, c) => sum + (c.guestUnread || 0), 0)
}

export function hostUnreadCount() {
  chatVersion.value
  return hostConversations().reduce((sum, c) => sum + (c.hostUnread || 0), 0)
}

export function unreadCount() {
  return guestUnreadCount() + hostUnreadCount()
}
