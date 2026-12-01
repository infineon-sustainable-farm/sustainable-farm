import { Navigate, Outlet, useLocation } from 'react-router-dom'
import { useTranslation } from 'react-i18next'
import { ErrorState } from '../../shared/ui'
import { CHANGE_PASSWORD_PATH, LOGIN_PATH } from './authPaths'
import { useAuth } from './useAuth'

/**
 * The screens behind sign-in (ADR 0005). Without the identity module they are open. Signed out:
 * to the sign-in page, which comes back here after. With a temporary password: to the password
 * change first.
 */
export default function RequireAuth() {
  const { t } = useTranslation()
  const { enabled, user, loading, failed, retry } = useAuth()
  const location = useLocation()
  if (loading) return null
  if (failed) {
    return (
      <div className="flex min-h-dvh items-center justify-center p-6">
        <ErrorState message={t('auth.unavailable')} onRetry={retry} />
      </div>
    )
  }
  if (!enabled) return <Outlet />
  const here = location.pathname + location.search
  if (!user) return <Navigate to={`${LOGIN_PATH}?next=${encodeURIComponent(here)}`} replace />
  if (user.mustChangePassword && location.pathname !== CHANGE_PASSWORD_PATH) {
    return <Navigate to={CHANGE_PASSWORD_PATH} replace />
  }
  return <Outlet />
}

