import { auth, notify } from './store'
import { demoData } from './demo-data'

// 接口地址：优先使用 .env 中的 VITE_API_BASE，默认本机 Spring Boot 端口。
// 后端未启动时自动降级为示例数据，保证网站可以完整浏览。
const API_BASE = (import.meta.env.VITE_API_BASE || 'http://localhost:8080').replace(/\/$/, '')
const DEMO_KEY = 'warmhome.demo-db'

function demoDb() {
  try {
    const raw = localStorage.getItem(DEMO_KEY)
    if (raw) {
      const cached = JSON.parse(raw)
      // 兼容旧缓存：移除旧演示管理员，加入固定管理员 LY；角色统一为 ADMIN / USER
      cached.users = (cached.users || []).filter(u => u.username !== 'admin_demo')
      const admin = cached.users.find(u => u.username === 'LY')
      if (!admin) {
        cached.users.unshift({
          id: 900, username: 'LY', accountType: 'PERSONAL', role: 'ADMIN', status: 'ACTIVE', password: 'qweasdzxc',
        })
      } else {
        // 旧缓存中可能缺少密码字段或角色不正确，固定管理员始终以约定值为准
        Object.assign(admin, { role: 'ADMIN', status: 'ACTIVE', password: 'qweasdzxc' })
      }
      cached.users.forEach(u => { if (!['ADMIN', 'USER'].includes(u.role)) u.role = 'USER' })
      cached.teams = cached.teams || clone(demoData.teams)
      cached.teamApplications = cached.teamApplications || []
      // 兼容旧缓存：补齐管理后台展示所需的用户档案与组织标记字段
      cached.users.forEach(u => {
        if (u.name === undefined) {
          const seed = demoData.users.find(s => s.id === u.id)
          Object.assign(u, {
            name: seed?.name || '暖窝用户', gender: seed?.gender || 'UNSPECIFIED',
            phone: seed?.phone || '', email: seed?.email || '', mark: '',
            createdAt: seed?.createdAt || '2026-08-02 09:00:00',
          })
        }
        if (u.mark === undefined) u.mark = ''
      })
      cached.teams.forEach(t => { if (t.mark === undefined) t.mark = '' })
      persist(cached)
      return cached
    }
  } catch { /* 忽略损坏的本地数据 */ }
  const seed = JSON.parse(JSON.stringify(demoData))
  localStorage.setItem(DEMO_KEY, JSON.stringify(seed))
  return seed
}

function persist(db) {
  localStorage.setItem(DEMO_KEY, JSON.stringify(db))
}

const clone = (value) => JSON.parse(JSON.stringify(value))

let nextId = 100000
function freshId() {
  const db = demoDb()
  const allIds = [
    ...db.pets.map(x => x.id), ...db.families.map(x => x.id), ...db.orders.map(x => x.id),
    ...db.listings.map(x => x.profileId), ...db.applications.map(x => x.id), ...db.users.map(x => x.id),
    ...(db.teams || []).map(x => x.id), ...(db.teamApplications || []).map(x => x.id),
  ]
  const maxId = Math.max(nextId, ...allIds)
  nextId = maxId + 1
  return nextId
}

function isLoggedIn() { return Boolean(auth.token && auth.user) }
function currentUser() { return auth.user || { id: 0, role: 'USER' } }

function err(message, status = 400) {
  const error = new Error(message)
  error.status = status
  return error
}

// 演示模式下的接口实现，字段与后端实体/DTO 保持一致。
function demoRequest(method, fullPath, body) {
  const db = demoDb()
  const user = currentUser()
  const [path, queryString = ''] = fullPath.split('?')
  const query = new URLSearchParams(queryString)
  let match

  if (path === '/api/health' && method === 'GET') return { status: 'UP' }

  if (path === '/api/auth/login' && method === 'POST') {
    const username = String(body.username || '').trim()
    const password = String(body.password || '')
    const found = db.users.find(u => u.username === username)
    // 固定管理员账号需精确校验密码；其余演示账号保持任意 8 位以上密码即可。
    if (!found) throw err('用户名或密码不正确', 401)
    if (found.username === 'LY') {
      if (password !== 'qweasdzxc') throw err('用户名或密码不正确', 401)
    } else if (password.length < 8) throw err('用户名或密码不正确', 401)
    return {
      accessToken: 'demo-token-' + found.id,
      tokenType: 'Bearer',
      expiresIn: 43200,
      user: { id: found.id, username: found.username, accountType: found.accountType, role: found.role },
    }
  }
  if (path === '/api/auth/register' && method === 'POST') {
    const username = String(body.username || '').trim()
    if (username.length < 1 || username.length > 50) throw err('用户名长度需在 1-50 字之间')
    if (db.users.some(u => u.username === username)) throw err('用户名已被注册')
    const created = {
      id: freshId(), username,
      accountType: body.accountType || 'PERSONAL', role: 'USER', status: 'ACTIVE',
    }
    db.users.push(created)
    persist(db)
    return {
      accessToken: 'demo-token-' + created.id,
      tokenType: 'Bearer',
      expiresIn: 43200,
      user: { id: created.id, username: created.username, accountType: created.accountType, role: created.role },
    }
  }

  if (path === '/api/foster-families' && method === 'GET') {
    return clone(db.families.filter(f => f.status === 'ACTIVE').sort((a, b) => b.id - a.id))
  }
  if (path === '/api/foster-families/mine' && method === 'GET') {
    if (!isLoggedIn()) throw err('请先登录', 401)
    return clone(db.families.filter(f => user.role === 'ADMIN' || f.ownerUserId === user.id).sort((a, b) => b.id - a.id))
  }
  if (path === '/api/foster-families' && method === 'POST') {
    if (!isLoggedIn()) throw err('请先登录', 401)
    const created = {
      id: freshId(), ownerUserId: user.id, name: String(body.name || '').trim(),
      address: String(body.address || '').trim(), description: body.description || '',
      capacity: Number(body.capacity), pricePerDay: Number(body.pricePerDay),
      status: 'PENDING', createdAt: new Date().toISOString(),
    }
    db.families.push(created); persist(db); return clone(created)
  }
  if ((match = path.match(/^\/api\/foster-families\/(\d+)$/)) && method === 'PUT') {
    const family = db.families.find(f => f.id === Number(match[1]))
    if (!family) throw err('寄养家庭不存在', 404)
    if (family.ownerUserId !== user.id && user.role !== 'ADMIN') throw err('无权修改该服务', 403)
    Object.assign(family, {
      name: String(body.name || '').trim(), address: String(body.address || '').trim(),
      description: body.description || '', capacity: Number(body.capacity), pricePerDay: Number(body.pricePerDay),
    })
    persist(db); return clone(family)
  }

  if (path === '/api/pets' && method === 'GET') {
    if (!isLoggedIn()) throw err('请先登录', 401)
    const owner = query.get('ownerUserId')
    const status = query.get('status')
    return clone(db.pets.filter(p => user.role === 'ADMIN' ? true : p.ownerUserId === user.id))
      .filter(p => !owner || String(p.ownerUserId) === owner)
      .filter(p => !status || p.status === status)
  }
  if (path === '/api/pets' && method === 'POST') {
    if (!isLoggedIn()) throw err('请先登录', 401)
    const created = {
      id: freshId(), ownerUserId: user.id, ...body, status: 'ACTIVE', createdAt: new Date().toISOString(),
    }
    db.pets.push(created); persist(db); return clone(created)
  }
  if ((match = path.match(/^\/api\/pets\/(\d+)$/))) {
    const pet = db.pets.find(p => p.id === Number(match[1]))
    if (!pet) throw err('宠物档案不存在', 404)
    if (pet.ownerUserId !== user.id && user.role !== 'ADMIN') throw err('无权操作该宠物', 403)
    if (method === 'PUT') { Object.assign(pet, body); persist(db); return clone(pet) }
    if (method === 'DELETE') {
      db.pets = db.pets.filter(p => p.id !== pet.id); persist(db); return null
    }
  }

  if (path === '/api/foster-orders' && method === 'GET') {
    if (!isLoggedIn()) throw err('请先登录', 401)
    const mine = db.families.filter(f => f.ownerUserId === user.id).map(f => f.id)
    return clone(db.orders.filter(o => user.role === 'ADMIN' || o.customerUserId === user.id || mine.includes(o.familyId))
      .sort((a, b) => b.id - a.id))
  }
  if (path === '/api/foster-orders' && method === 'POST') {
    if (!isLoggedIn()) throw err('请先登录', 401)
    const pet = db.pets.find(p => p.id === Number(body.petId))
    const family = db.families.find(f => f.id === Number(body.familyId))
    if (!pet || !family) throw err('宠物或寄养家庭不存在')
    const days = Math.max(1, Math.ceil((new Date(body.endDate) - new Date(body.startDate)) / 86400000))
    const created = {
      id: freshId(), orderNo: 'WH' + Date.now(), customerUserId: user.id,
      petId: Number(body.petId), familyId: Number(body.familyId),
      startDate: body.startDate, endDate: body.endDate, pricePerDay: Number(family.pricePerDay),
      totalAmount: Number(family.pricePerDay) * days, status: 'PENDING',
      specialRequirements: body.specialRequirements || '', createdAt: new Date().toISOString(),
    }
    db.orders.push(created); persist(db); return clone(created)
  }
  if ((match = path.match(/^\/api\/foster-orders\/(\d+)\/(\w+)$/)) && method === 'POST') {
    if (!isLoggedIn()) throw err('请先登录', 401)
    const order = db.orders.find(o => o.id === Number(match[1]))
    if (!order) throw err('订单不存在', 404)
    const allowed = {
      accept: ['PENDING', 'ACCEPTED'], cancel: ['PENDING', 'ACCEPTED'],
      start: ['ACCEPTED', 'IN_PROGRESS'], complete: ['IN_PROGRESS', 'COMPLETED'],
    }
    const action = match[2]
    if (!allowed[action]) throw err('不支持的操作')
    if (!allowed[action].includes(order.status)) throw err('当前订单状态不能执行该操作')
    order.status = { accept: 'ACCEPTED', cancel: 'CANCELLED', start: 'IN_PROGRESS', complete: 'COMPLETED' }[action]
    persist(db); return clone(order)
  }

  if (path === '/api/adoptions/profiles' && method === 'GET') {
    return clone(db.listings.filter(l => ['SEEKING', 'APPLICATION_PENDING'].includes(l.status))
      .sort((a, b) => b.profileId - a.profileId))
  }
  if (path === '/api/adoptions/profiles' && method === 'POST') {
    if (!isLoggedIn()) throw err('请先登录', 401)
    const pet = db.pets.find(p => p.id === Number(body.petId))
    if (!pet) throw err('宠物档案不存在')
    const created = {
      profileId: freshId(), petId: pet.id, reason: body.reason || '',
      adoptionRequirements: body.adoptionRequirements || '', status: 'SEEKING',
      publishedAt: new Date().toISOString(),
      pet: { id: pet.id, name: pet.name, species: pet.species, breed: pet.breed, gender: pet.gender, birthDate: pet.birthDate, weightKg: pet.weightKg },
    }
    db.listings.push(created); persist(db); return clone(created)
  }
  if ((match = path.match(/^\/api\/adoptions\/profiles\/(\d+)$/)) && method === 'DELETE') {
    const listing = db.listings.find(l => l.profileId === Number(match[1]))
    if (!listing) throw err('领养档案不存在', 404)
    db.listings = db.listings.filter(l => l.profileId !== listing.profileId); persist(db); return null
  }
  if (path === '/api/adoptions/applications' && method === 'POST') {
    if (!isLoggedIn()) throw err('请先登录', 401)
    const created = {
      id: freshId(), profileId: Number(body.profileId), applicantUserId: user.id,
      message: body.message || '', status: 'PENDING', createdAt: new Date().toISOString(),
    }
    db.applications.push(created); persist(db); return clone(created)
  }
  if (path === '/api/adoptions/applications/mine' && method === 'GET') {
    if (!isLoggedIn()) throw err('请先登录', 401)
    return clone(db.applications.filter(a => a.applicantUserId === user.id).sort((a, b) => b.id - a.id))
  }
  if ((match = path.match(/^\/api\/adoptions\/profiles\/(\d+)\/applications$/)) && method === 'GET') {
    if (!isLoggedIn()) throw err('请先登录', 401)
    return clone(db.applications.filter(a => a.profileId === Number(match[1])))
  }
  if ((match = path.match(/^\/api\/adoptions\/applications\/(\d+)$/)) && method === 'DELETE') {
    const app = db.applications.find(a => a.id === Number(match[1]))
    if (!app) throw err('申请不存在', 404)
    db.applications = db.applications.filter(a => a.id !== app.id); persist(db); return null
  }
  if ((match = path.match(/^\/api\/adoptions\/applications\/(\d+)\/review$/)) && method === 'POST') {
    if (!isLoggedIn()) throw err('请先登录', 401)
    const app = db.applications.find(a => a.id === Number(match[1]))
    if (!app) throw err('申请不存在', 404)
    app.status = body.decision === 'APPROVED' ? 'APPROVED' : 'REJECTED'
    persist(db); return clone(app)
  }

  // ---- 团队 / 组织 ----
  // 浏览：全平台注册的团队
  if (path === '/api/teams' && method === 'GET') {
    const keyword = (query.get('keyword') || '').trim()
    return clone(db.teams.filter(t => t.status === 'ACTIVE' && (!keyword || t.name.includes(keyword) || (t.description || '').includes(keyword) || (t.contactName || '').includes(keyword)))
      .sort((a, b) => b.id - a.id))
  }
  // 我创建的团队
  if (path === '/api/teams/mine' && method === 'GET') {
    if (!isLoggedIn()) throw err('请先登录', 401)
    return clone(db.teams.filter(t => t.ownerUserId === user.id).sort((a, b) => b.id - a.id))
  }
  // 创建团队
  if (path === '/api/teams' && method === 'POST') {
    if (!isLoggedIn()) throw err('请先登录后创建团队', 401)
    const name = String(body.name || '').trim()
    if (!name || name.length > 50) throw err('团队名称需在 1-50 字之间')
    const created = {
      id: freshId(), ownerUserId: user.id, name,
      description: String(body.description || '').trim(),
      contactName: String(body.contactName || user.username).trim(),
      contactPhone: String(body.contactPhone || '').trim(),
      isPublicWelfare: Boolean(body.isPublicWelfare), status: 'ACTIVE',
      createdAt: new Date().toISOString(), caredPetCount: 0,
      members: [{ userId: user.id, name: user.username, memberRole: '创建者', gender: 'UNSPECIFIED' }],
    }
    db.teams.unshift(created); persist(db); return clone(created)
  }
  // 团队详情
  if ((match = path.match(/^\/api\/teams\/(\d+)$/)) && method === 'GET') {
    const team = db.teams.find(t => t.id === Number(match[1]))
    if (!team) throw err('团队不存在', 404)
    return clone(team)
  }
  // 申请加入团队（提交申请，等待创建者审核）
  if ((match = path.match(/^\/api\/teams\/(\d+)\/apply$/)) && method === 'POST') {
    if (!isLoggedIn()) throw err('请先登录后申请加入', 401)
    const team = db.teams.find(t => t.id === Number(match[1]))
    if (!team) throw err('团队不存在', 404)
    if (team.ownerUserId === user.id) throw err('这是你创建的团队')
    const pending = db.teamApplications.find(a => a.teamId === team.id && a.applicantUserId === user.id && a.status === 'PENDING')
    if (pending) throw err('你已提交申请，请等待审核')
    const member = (team.members || []).some(m => m.userId === user.id)
    if (member) throw err('你已经是该团队成员')
    const created = {
      id: freshId(), teamId: team.id, teamName: team.name,
      applicantUserId: user.id, applicantName: user.username,
      message: String(body.message || '').trim(), status: 'PENDING',
      createdAt: new Date().toISOString(),
    }
    db.teamApplications.push(created); persist(db); return clone(created)
  }
  // 我的入团申请
  if (path === '/api/teams/applications/mine' && method === 'GET') {
    if (!isLoggedIn()) throw err('请先登录', 401)
    return clone(db.teamApplications.filter(a => a.applicantUserId === user.id)
      .sort((a, b) => b.id - a.id))
  }
  // 团队收到的申请（创建者查看）
  if ((match = path.match(/^\/api\/teams\/(\d+)\/applications$/)) && method === 'GET') {
    if (!isLoggedIn()) throw err('请先登录', 401)
    const team = db.teams.find(t => t.id === Number(match[1]))
    if (!team) throw err('团队不存在', 404)
    if (team.ownerUserId !== user.id && user.role !== 'ADMIN') throw err('无权查看该团队的申请', 403)
    return clone(db.teamApplications.filter(a => a.teamId === team.id).sort((a, b) => b.id - a.id))
  }
  // 审核入团申请
  if ((match = path.match(/^\/api\/teams\/applications\/(\d+)\/review$/)) && method === 'POST') {
    if (!isLoggedIn()) throw err('请先登录', 401)
    const application = db.teamApplications.find(a => a.id === Number(match[1]))
    if (!application) throw err('申请不存在', 404)
    const team = db.teams.find(t => t.id === application.teamId)
    if (!team || (team.ownerUserId !== user.id && user.role !== 'ADMIN')) throw err('无权审核该申请', 403)
    application.status = body.decision === 'APPROVED' ? 'APPROVED' : 'REJECTED'
    if (application.status === 'APPROVED') {
      team.members = team.members || []
      if (!team.members.some(m => m.userId === application.applicantUserId)) {
        team.members.push({ userId: application.applicantUserId, name: application.applicantName, memberRole: '成员', gender: 'UNSPECIFIED' })
      }
    }
    persist(db); return clone(application)
  }

  if (path === '/api/admin/foster-families/pending' && method === 'GET') {
    return clone(db.families.filter(f => f.status === 'PENDING'))
  }
  if ((match = path.match(/^\/api\/admin\/foster-families\/(\d+)\/review$/)) && method === 'PATCH') {
    const family = db.families.find(f => f.id === Number(match[1]))
    if (!family) throw err('寄养家庭不存在', 404)
    family.status = body.decision === 'APPROVED' ? 'ACTIVE' : 'REJECTED'
    persist(db); return clone(family)
  }
  if (path === '/api/admin/users' && method === 'GET') {
    return clone(db.users.map(u => ({
      id: u.id, username: u.username, name: u.name || '暖窝用户', gender: u.gender || 'UNSPECIFIED',
      phone: u.phone || '', email: u.email || '', accountType: u.accountType || 'PERSONAL',
      role: u.role, status: u.status, mark: u.mark || '', createdAt: u.createdAt || '',
    })).sort((a, b) => b.id - a.id))
  }
  if (path === '/api/admin/organizations' && method === 'GET') {
    return clone((db.teams || []).map(t => ({
      id: t.id, ownerUserId: t.ownerUserId, name: t.name, description: t.description || '',
      contactName: t.contactName || '', contactPhone: t.contactPhone || '',
      isPublicWelfare: Boolean(t.isPublicWelfare), status: t.status, mark: t.mark || '',
      ownerName: (db.users.find(u => u.id === t.ownerUserId) || {}).name || '组织负责人',
      memberCount: (t.members || []).length, caredPetCount: t.caredPetCount || 0,
    })).sort((a, b) => b.id - a.id))
  }
  if ((match = path.match(/^\/api\/admin\/users\/(\d+)\/(role|status|mark)$/)) && method === 'PATCH') {
    const target = db.users.find(u => u.id === Number(match[1]))
    if (!target) throw err('用户不存在', 404)
    const kind = match[2]
    target[kind] = kind === 'mark' ? String(body.mark || '').trim() : (kind === 'role' ? body.role : body.status)
    persist(db)
    return clone({
      id: target.id, username: target.username, name: target.name || '', gender: target.gender || '',
      phone: target.phone || '', email: target.email || '', accountType: target.accountType || 'PERSONAL',
      role: target.role, status: target.status, mark: target.mark || '', createdAt: target.createdAt || '',
    })
  }
  if ((match = path.match(/^\/api\/admin\/organizations\/(\d+)\/(status|mark)$/)) && method === 'PATCH') {
    const team = (db.teams || []).find(t => t.id === Number(match[1]))
    if (!team) throw err('组织不存在', 404)
    const kind = match[2]
    team[kind] = kind === 'mark' ? String(body.mark || '').trim() : body.status
    persist(db)
    return clone({
      id: team.id, name: team.name, status: team.status, mark: team.mark || '',
      memberCount: (team.members || []).length, caredPetCount: team.caredPetCount || 0,
    })
  }

  throw err('演示模式暂不支持该操作')
}

let demoNotified = false
function switchToDemo(reason) {
  if (auth.mode !== 'demo' && !demoNotified) {
    notify('后端服务未连接，已切换到示例数据模式（数据保存在浏览器本地）', 'warn')
    demoNotified = true
  }
  auth.mode = 'demo'
  return reason
}

/**
 * 统一请求入口。网络失败自动降级为演示数据；业务错误（4xx/5xx）原样抛出。
 */
export async function request(method, path, body, options = {}) {
  // 团队接口后端尚未提供，始终使用本地演示数据，避免落到后端 401。
  const isTeamPath = path === '/api/teams' || path.startsWith('/api/teams/')
  if (isTeamPath || (auth.mode === 'demo' && !options.forceLive)) {
    return demoRequest(method, path, body)
  }
  const headers = { Accept: 'application/json' }
  if (body !== undefined) headers['Content-Type'] = 'application/json'
  if (auth.token) headers.Authorization = `Bearer ${auth.token}`
  try {
    const response = await fetch(API_BASE + path, {
      method, headers, body: body === undefined ? undefined : JSON.stringify(body),
      signal: AbortSignal.timeout(options.timeout || 6000),
    })
    auth.mode = 'live'
    demoNotified = false
    const text = await response.text()
    let data = null
    try { data = text ? JSON.parse(text) : null } catch { data = text }
    if (!response.ok) {
      const message = (data && (data.error || data.message)) || `请求失败（${response.status}）`
      throw err(message, response.status)
    }
    return data
  } catch (error) {
    if (error.status) throw error
    // 网络层错误（后端未启动 / 超时）→ 降级
    switchToDemo(error.message)
    return demoRequest(method, path, body)
  }
}

export const api = {
  get: (path, options) => request('GET', path, undefined, options),
  post: (path, body, options) => request('POST', path, body, options),
  put: (path, body, options) => request('PUT', path, body, options),
  patch: (path, body, options) => request('PATCH', path, body, options),
  delete: (path, options) => request('DELETE', path, undefined, options),
}

export const apiBase = API_BASE
