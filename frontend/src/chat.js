import { ref } from 'vue'
import { auth } from './store'

// 当前后端还没有会话接口，主人沟通先保存在浏览器本地；
// 会话结构与接口一一对应，后续接 /api/messages 时可直接替换读写实现。
const CHAT_KEY = 'warmhome.chats'
export const chatVersion = ref(0)

function read() {
  try {
    const raw = localStorage.getItem(CHAT_KEY)
    return raw ? JSON.parse(raw) : []
  } catch {
    return []
  }
}

function write(list) {
  localStorage.setItem(CHAT_KEY, JSON.stringify(list))
  chatVersion.value += 1
}

function ownerKey() { return auth.user?.id ?? 'guest' }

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

function replyFor(text) {
  const value = String(text || '')
  if (/价格|费用|多少钱|收费/.test(value)) return '费用按天计算，我可以按你的日期帮你确认总价，也可以先看看家庭环境照片～'
  if (/空位|档期|时间|日期|有空/.test(value)) return '最近档期相对宽松，方便的话把宠物情况和入住日期发我，我帮你核对一下～'
  if (/猫|狗|兔|宠物|体型|疫苗/.test(value)) return '没问题，可以先告诉我它的品种、体重和照护习惯，我会提前做好准备。'
  if (/环境|照片|房间|家里/.test(value)) return '家庭环境照片已经上传啦，有独立活动区域，也可以约时间实地看看。'
  return '收到啦！我一般会尽快回复，你也可以留言具体日期和宠物情况，我们慢慢沟通。'
}

/** 发送消息，并模拟主人稍后回复，便于演示完整沟通流程。 */
export function sendMessage(family, text) {
  const content = String(text || '').trim()
  if (!content || !family) return messages(family?.id)
  const list = read()
  const me = ownerKey()
  let conv = list.find(c => c.userKey === me && String(c.familyId) === String(family.id))
  if (!conv) {
    conv = {
      familyId: Number(family.id), familyName: family.name || '寄养家庭',
      userKey: me, messages: [], unread: 0, updatedAt: Date.now(),
    }
    list.push(conv)
  }
  conv.messages.push({ id: Date.now() + Math.random(), from: 'me', text: content, time: new Date().toISOString() })
  conv.updatedAt = Date.now()
  write(list)

  window.setTimeout(() => {
    const fresh = read()
    const target = fresh.find(c => c.userKey === me && String(c.familyId) === String(family.id))
    if (!target) return
    target.messages.push({
      id: Date.now() + Math.random(), from: 'host', text: replyFor(content), time: new Date().toISOString(),
    })
    target.unread = (target.unread || 0) + 1
    target.updatedAt = Date.now()
    write(fresh)
  }, 900 + Math.random() * 500)
  return messages(family.id)
}

export function markRead(familyId) {
  const list = read()
  const conv = list.find(c => c.userKey === ownerKey() && String(c.familyId) === String(familyId))
  if (conv && conv.unread) {
    conv.unread = 0
    write(list)
  }
}

export function unreadCount() {
  chatVersion.value
  return conversations().reduce((sum, c) => sum + (c.unread || 0), 0)
}

export function removeConversation(familyId) {
  const list = read().filter(c => !(c.userKey === ownerKey() && String(c.familyId) === String(familyId)))
  write(list)
}
