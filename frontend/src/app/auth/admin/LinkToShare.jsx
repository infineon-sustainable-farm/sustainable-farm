import { Copy } from 'lucide-react'
import { useTranslation } from 'react-i18next'
import { Button, useToast } from '../../../shared/ui'

/** A one-time link to give to the person, when the application sends no email. */
export default function LinkToShare({ path }) {
  const { t } = useTranslation()
  const toast = useToast()
  const url = `${window.location.origin}${path}`
  return (
    <div className="flex flex-col gap-2 rounded-tile border border-border-subtle bg-surface-muted p-3">
      <p className="text-sm text-text">{t('auth.access.linkToShare')}</p>
      <div className="flex items-center gap-2">
        <code className="min-w-0 flex-1 truncate text-xs text-text-muted" title={url}>{url}</code>
        <Button
          size="sm"
          variant="secondary"
          icon={Copy}
          onClick={() => navigator.clipboard?.writeText(url).then(() => toast.success(t('auth.access.copied')))}
        >
          {t('auth.access.copy')}
        </Button>
      </div>
    </div>
  )
}
