import { Lock } from 'lucide-react'
import { useNavigate } from 'react-router-dom'
import { useTranslation } from 'react-i18next'
import { EmptyState } from '../ui'
import { useAccess } from './useAccess'

/**
 * A screen of a module for some of its roles only (ADR 0005). The others, who reach it by its URL,
 * see that their role does not open it, with the way back to the module, instead of a screen whose
 * every call the backend refuses. The backend stays the judge; hide the matching sidebar item with
 * `roles` in the module's `nav`.
 *
 * @param {{ module: string, roles: string[], home: string, children: import('react').ReactNode }} props
 *   `home`: where the way back leads (the module home)
 */
export default function RequireModuleRole({ module, roles, home, children }) {
  const { t } = useTranslation()
  const { hasRole } = useAccess(module)
  const navigate = useNavigate()
  if (roles.some((role) => hasRole(role))) return children
  return (
    <div className="flex min-h-[60dvh] items-center justify-center p-6">
      <EmptyState
        icon={Lock}
        title={t('auth.noRoleAccess.title')}
        message={t('auth.noRoleAccess.message')}
        actionLabel={t('auth.noRoleAccess.home')}
        onAction={() => navigate(home)}
      />
    </div>
  )
}
