import { Lock } from 'lucide-react'
import { Outlet, useNavigate } from 'react-router-dom'
import { useTranslation } from 'react-i18next'
import { EmptyState } from '../shared/ui'
import { useAccess } from '../shared/auth/useAccess'

/**
 * The screens of one module, for the users who may open it (ADR 0005). The others see why they
 * cannot, with the way back home, instead of screens whose every call would be refused.
 *
 * @param {{ module: string }} props the module id (`nav.id`)
 */
export default function RequireModuleAccess({ module }) {
  const { t } = useTranslation()
  const { canView } = useAccess(module)
  const navigate = useNavigate()
  if (canView) return <Outlet />
  return (
    <div className="flex min-h-[60dvh] items-center justify-center p-6">
      <EmptyState
        icon={Lock}
        title={t('auth.noModuleAccess.title')}
        message={t('auth.noModuleAccess.message')}
        actionLabel={t('auth.noModuleAccess.home')}
        onAction={() => navigate('/')}
      />
    </div>
  )
}
