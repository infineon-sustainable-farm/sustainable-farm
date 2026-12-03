import { ShieldCheck } from 'lucide-react'
import { Link } from 'react-router-dom'
import { useTranslation } from 'react-i18next'
import { focusOnImage, shellTransition } from '../styles'
import { ADMIN_PATH } from './authPaths'
import { useAuth } from './useAuth'

/**
 * The way to the Administration screen from the launcher header, written out for a platform admin;
 * nothing for the others or without the identity module.
 */
export default function AdminLink({ className = '' }) {
  const { t } = useTranslation()
  const { enabled, user } = useAuth()
  if (!enabled || user?.globalRole !== 'PLATFORM_ADMIN') return null
  return (
    <Link
      to={ADMIN_PATH}
      title={t('auth.admin.title')}
      className={`inline-flex min-h-9 items-center gap-2 rounded-control border border-on-scrim px-3 text-sm font-semibold text-on-scrim
        hover:bg-scrim pointer-coarse:min-h-11 ${focusOnImage} ${shellTransition} ${className}`}
    >
      <ShieldCheck size={16} aria-hidden="true" />
      {/* The icon alone under 1024 px, where the header is short of room; the name stays for screen readers. */}
      <span className="max-lg:sr-only">{t('auth.admin.title')}</span>
    </Link>
  )
}
