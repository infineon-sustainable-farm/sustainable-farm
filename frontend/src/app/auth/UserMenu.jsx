import { KeyRound, LogOut, ShieldCheck } from 'lucide-react'
import { Link, useNavigate } from 'react-router-dom'
import { useTranslation } from 'react-i18next'
import { focusOnImage, focusOnPrimary, focusOnSurface } from '../styles'
import { ADMIN_PATH, CHANGE_PASSWORD_PATH, LOGIN_PATH } from './authPaths'
import { useAuth } from './useAuth'

const TONES = {
  onPrimary: { text: 'text-on-primary', hover: 'hover:bg-primary-hover', focus: focusOnPrimary, muted: 'opacity-80' },
  onImage: { text: 'text-on-scrim', hover: 'hover:bg-scrim', focus: focusOnImage, muted: 'opacity-90' },
  onSurface: { text: 'text-text', hover: 'hover:bg-surface-muted', focus: focusOnSurface, muted: 'text-text-muted' },
}

/**
 * The signed-in user, with the Administration screen (platform admins), the password change and
 * sign-out. Shown at the foot of the sidebar and in the header of the launcher; nothing without the
 * identity module. `nameClassName` lets a narrow header hide the name and role (e.g. `max-lg:sr-only`).
 */
export default function UserMenu({ tone = 'onPrimary', showAdmin = true, nameClassName = '', className = '' }) {
  const { t } = useTranslation()
  const { enabled, user, signOut } = useAuth()
  const navigate = useNavigate()
  if (!enabled || !user) return null
  const style = TONES[tone] ?? TONES.onPrimary
  const action = `inline-flex min-h-9 items-center justify-center rounded-control px-2 ${style.hover} ${style.focus} pointer-coarse:min-h-11`

  async function onSignOut() {
    await signOut()
    navigate(LOGIN_PATH, { replace: true })
  }

  return (
    <div className={`flex items-center gap-1 ${style.text} ${className}`}>
      <div className={`min-w-0 flex-1 px-1 ${nameClassName}`}>
        <p className="truncate text-sm font-semibold" title={user.fullName}>{user.fullName}</p>
        <p className={`truncate text-xs ${style.muted}`}>
          {user.globalRole === 'PLATFORM_ADMIN' ? t('auth.roles.PLATFORM_ADMIN') : t('auth.roles.MEMBER')}
        </p>
      </div>
      {showAdmin && user.globalRole === 'PLATFORM_ADMIN' && (
        <Link to={ADMIN_PATH} className={action} aria-label={t('auth.menu.admin')} title={t('auth.menu.admin')}>
          <ShieldCheck size={18} aria-hidden="true" />
        </Link>
      )}
      <Link to={CHANGE_PASSWORD_PATH} className={action} aria-label={t('auth.menu.changePassword')} title={t('auth.menu.changePassword')}>
        <KeyRound size={18} aria-hidden="true" />
      </Link>
      <button type="button" onClick={onSignOut} className={action} aria-label={t('auth.menu.signOut')} title={t('auth.menu.signOut')}>
        <LogOut size={18} aria-hidden="true" />
      </button>
    </div>
  )
}
