import { useEffect, useMemo } from 'react'
import { useQuery, useQueryClient } from '@tanstack/react-query'
import { AccessContext } from '../../shared/auth/accessContext'
import { UNAUTHORIZED_EVENT } from '../../shared/api/client'
import { markSessionExpired } from './sessionExpiry'
import { AUTH_KEYS, authApi } from './authApi'

/**
 * Reads whether sign-in is on and who is signed in, and shares it with the screens with the
 * sign-in and sign-out actions (ADR 0005). Mounted above the router (main.jsx).
 *
 * Detachable: when the backend has no identity module, /api/auth/status answers 404 and the
 * application runs as before, with no sign-in and full access. A 401 of any API call (session
 * ended) clears the user, so that RequireAuth sends to the sign-in page.
 */
export default function AuthProvider({ children }) {
  const queryClient = useQueryClient()
  const status = useQuery({
    queryKey: AUTH_KEYS.status,
    queryFn: () => authApi.status().catch((error) => {
      if (error.status === 404) return { enabled: false }
      throw error
    }),
    staleTime: Infinity,
    retry: 1,
  })
  const enabled = status.data?.enabled === true
  const me = useQuery({
    queryKey: AUTH_KEYS.me,
    queryFn: () => authApi.me().catch((error) => {
      if (error.status === 401) return null
      throw error
    }),
    enabled,
    staleTime: 60_000,
    retry: false,
  })

  useEffect(() => {
    function onUnauthorized(event) {
      if (event.detail?.url === '/api/me') return
      // A user was signed in: its session ended while it worked (expired, or signed out elsewhere).
      if (queryClient.getQueryData(AUTH_KEYS.me)) markSessionExpired()
      queryClient.setQueryData(AUTH_KEYS.me, null)
    }
    window.addEventListener(UNAUTHORIZED_EVENT, onUnauthorized)
    return () => window.removeEventListener(UNAUTHORIZED_EVENT, onUnauthorized)
  }, [queryClient])

  const value = useMemo(
    () => ({
      enabled,
      user: me.data ?? null,
      // Still asking the backend: RequireAuth waits instead of redirecting too early.
      loading: status.isPending || (enabled && me.isPending),
      failed: status.isError || me.isError,
      retry: () => (status.isError ? status.refetch() : me.refetch()),
      async signIn(email, password) {
        const user = await authApi.login(email, password)
        forgetOtherData(queryClient)
        queryClient.setQueryData(AUTH_KEYS.me, user)
        return user
      },
      async signOut() {
        await authApi.logout().catch(() => {})
        forgetOtherData(queryClient)
        queryClient.setQueryData(AUTH_KEYS.me, null)
      },
      refreshUser: () => queryClient.invalidateQueries({ queryKey: AUTH_KEYS.me }),
    }),
    [enabled, me, status, queryClient],
  )

  return <AccessContext.Provider value={value}>{children}</AccessContext.Provider>
}

/** Drops the data read for the previous user; the auth queries stay, so the screens do not remount. */
function forgetOtherData(queryClient) {
  queryClient.removeQueries({ predicate: (query) => query.queryKey[0] !== 'auth' })
}
