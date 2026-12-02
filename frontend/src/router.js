import { reactive } from 'vue'

export const route = reactive({
  path: '/',
  params: {},
  query: {},
})

export function parseHash() {
  const raw = (location.hash || '#/').slice(1) || '/'
  const [pathname, queryString = ''] = raw.split('?')
  const path = pathname.startsWith('/') ? pathname : '/' + pathname
  const segments = path.split('/').filter(Boolean)
  const params = {}
  if (segments.length >= 2) {
    params.id = Number(segments[1]) || segments[1]
  }
  return { path, params, query: new URLSearchParams(queryString) }
}

function sync() {
  const next = parseHash()
  route.path = next.path
  route.params = next.params
  route.query = Object.fromEntries(next.query)
  window.scrollTo({ top: 0, behavior: 'instant' in window ? 'instant' : 'auto' })
}

export function navigate(to) {
  if (to.startsWith('#')) to = to.slice(1)
  if (to === route.path) {
    window.scrollTo({ top: 0, behavior: 'smooth' })
    return
  }
  location.hash = to
}

export function installRouter() {
  window.addEventListener('hashchange', sync)
  if (!location.hash) location.hash = '#/'
  sync()
}

export function isActive(path) {
  if (path === '/') return route.path === '/'
  return route.path === path || route.path.startsWith(path + '/')
}
