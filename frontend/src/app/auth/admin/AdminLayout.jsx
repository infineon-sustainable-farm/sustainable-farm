import { LayoutGrid, ShieldCheck } from 'lucide-react'
import { NavLink } from 'react-router-dom'
import { useTranslation } from 'react-i18next'
import LanguageSwitcher from '../../LanguageSwitcher'
import { focusOnSurface, shellTransition } from '../../styles'
import UserMenu from '../UserMenu'
import { ADMIN_PATH } from '../authPaths'

const NAV_LINK = `inline-flex min-h-9 items-center gap-2 rounded-control px-3 text-sm pointer-coarse:min-h-11 ${focusOnSurface} ${shellTransition}`

/**
 * Frame of the Administration screen: the platform bar on top (logo, the way between the
 * Administration and the modules, the user, the language), the page below.
 */
export default function AdminLayout({ children }) {
  const { t } = useTranslation()
  const linkClass = ({ isActive }) => `${NAV_LINK} ${isActive
    ? 'bg-primary-tint font-semibold text-primary'
    : 'font-medium text-text-muted hover:bg-surface-muted hover:text-text'}`
  return (
    <div className="flex min-h-dvh flex-col bg-surface">
      <header className="border-b border-border-subtle bg-surface-raised">
        <div className="mx-auto flex w-full max-w-7xl flex-wrap items-center gap-x-6 gap-y-2 px-4 py-3 sm:px-8">
          <div className="flex items-center gap-3">
            <img src="/logo.webp" alt="" width="40" height="40" className="size-9 shrink-0 rounded-tile" />
            <p className="font-semibold text-text">{t('appName')}</p>
          </div>
          <nav aria-label={t('auth.admin.platformNav')} className="flex flex-1 items-center gap-1">
            <NavLink to={ADMIN_PATH} end className={linkClass}>
              <ShieldCheck size={16} aria-hidden="true" />
              {t('auth.admin.title')}
            </NavLink>
            <NavLink to="/" end className={linkClass}>
              <LayoutGrid size={16} aria-hidden="true" />
              {t('auth.admin.modules')}
            </NavLink>
          </nav>
          <div className="flex items-center gap-3">
            <UserMenu tone="onSurface" showAdmin={false} className="w-56 max-sm:w-auto" />
            <LanguageSwitcher tone="onSurface" className="w-36 shrink-0" />
          </div>
        </div>
      </header>
      <main className="mx-auto w-full max-w-7xl flex-1 px-4 py-6 sm:px-8">{children}</main>
    </div>
  )
}
