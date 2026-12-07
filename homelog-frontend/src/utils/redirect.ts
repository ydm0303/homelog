// 登录后回跳地址的安全解析：仅放行站内绝对路径，拦截自指向/畸形 redirect 导致的回环。
const AUTH_PATHS = ['/login', '/register']

export function resolveSafeRedirect(raw: unknown, fallback = '/'): string {
  if (typeof raw !== 'string' || !raw) return fallback

  // 必须以单个 "/" 开头；"//host"（协议相对）和 "http(s)://..."（外链）一律拒绝
  if (raw[0] !== '/' || raw[1] === '/') return fallback

  let path = ''
  try {
    path = new URL(raw, window.location.origin).pathname
  } catch {
    return fallback
  }

  const normalized = path.replace(/\/+$/, '') || '/'
  if (AUTH_PATHS.includes(normalized)) return fallback

  return raw
}
