// Paths of the sign-in pages (ADR 0005).

export const LOGIN_PATH = '/login'
export const CHANGE_PASSWORD_PATH = '/change-password'
export const ADMIN_PATH = '/admin'
export const MIN_PASSWORD_LENGTH = 12

/**
 * A safe place to go after signing in: the page asked (a path of this application only), else the
 * home of the user: the Administration screen for a platform admin, the launcher otherwise.
 */
export function nextPath(search, user = null) {
  const next = new URLSearchParams(search).get('next')
  if (next && next.startsWith('/') && !next.startsWith('//') && next !== '/') return next
  return user?.globalRole === 'PLATFORM_ADMIN' ? ADMIN_PATH : '/'
}

/** A new password long enough and confirmed. */
export function passwordReady(password, confirmation) {
  return password.length >= MIN_PASSWORD_LENGTH && password === confirmation
}
