/**
 * Remembers that a session ended while the user was working (an API call answered 401), so the
 * sign-in page can say why it shows up ("session expired") instead of appearing out of nowhere.
 */
const KEY = 'sf:sessionExpired'

export function markSessionExpired() {
  try {
    window.sessionStorage.setItem(KEY, '1')
  } catch {
    // Storage refused (private mode): the sign-in page simply shows no notice.
  }
}

/** True once after markSessionExpired, then forgotten. */
export function consumeSessionExpired() {
  try {
    const expired = window.sessionStorage.getItem(KEY) === '1'
    window.sessionStorage.removeItem(KEY)
    return expired
  } catch {
    return false
  }
}
