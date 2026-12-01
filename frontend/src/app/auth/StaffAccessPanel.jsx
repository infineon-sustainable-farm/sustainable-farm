import { useState } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { Copy, Mail, RotateCcw } from 'lucide-react'
import { useTranslation } from 'react-i18next'
import { Button, ErrorState, Field, Modal, Select, Skeleton, StatusBadge, useToast } from '../../shared/ui'
import { useAccess } from '../../shared/auth/useAccess'
import { AUTH_KEYS, authApi } from './authApi'
import FormAlert from './FormAlert'

const STATUS_TONES = { ACTIVE: 'success', INVITED: 'info', DISABLED: 'neutral' }

/**
 * Access of one person of the Staff directory (ADR 0005), for platform admins: the sign-in account
 * (invitation, reset link, enable or disable, platform role) and the module roles. Renders nothing
 * without the identity module or for a user who is not a platform admin.
 *
 * @param {{ person: { personId: number, fullName: string, email?: string } | null, onClose: () => void }} props
 */
export default function StaffAccessPanel({ person, onClose }) {
  const { t } = useTranslation()
  const { enabled, user } = useAccess()
  if (!enabled || user?.globalRole !== 'PLATFORM_ADMIN') return null
  return (
    <Modal open={Boolean(person)} onClose={onClose} size="lg" title={person ? t('auth.access.title', { name: person.fullName }) : ''}>
      {person && <AccessContent person={person} />}
    </Modal>
  )
}


function AccessContent({ person }) {
  const { t } = useTranslation()
  const queryClient = useQueryClient()
  const toast = useToast()
  const [link, setLink] = useState(null)
  const access = useQuery({ queryKey: AUTH_KEYS.person(person.personId), queryFn: () => authApi.personAccess(person.personId) })
  const catalogs = useQuery({ queryKey: AUTH_KEYS.catalogs, queryFn: authApi.catalogs, staleTime: Infinity })

  const refresh = (data) => queryClient.setQueryData(AUTH_KEYS.person(person.personId), data)
  const afterLink = (result) => {
    queryClient.invalidateQueries({ queryKey: AUTH_KEYS.person(person.personId) })
    setLink(result)
    if (result.emailSent) toast.success(t('auth.access.emailSent'))
  }
  const invite = useMutation({ mutationFn: () => authApi.invite(person.personId, 'MEMBER'), onSuccess: afterLink })
  const resetLink = useMutation({ mutationFn: () => authApi.resetLink(access.data.account.accountId), onSuccess: afterLink })
  const change = useMutation({
    mutationFn: (accountChange) => authApi.changeAccount(access.data.account.accountId, accountChange),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: AUTH_KEYS.person(person.personId) }),
  })
  const roles = useMutation({
    mutationFn: ({ module, codes }) => authApi.setModuleRoles(person.personId, module, codes),
    onSuccess: refresh,
  })

  if (access.isPending || catalogs.isPending) return <Skeleton className="h-40" />
  if (access.isError || catalogs.isError) {
    return <ErrorState onRetry={() => { access.refetch(); catalogs.refetch() }} />
  }

  const account = access.data.account
  const moduleRoles = access.data.moduleRoles ?? {}
  const error = invite.error ?? resetLink.error ?? change.error ?? roles.error
  const busy = invite.isPending || resetLink.isPending || change.isPending

  return (
    <div className="flex flex-col gap-6">
      <section className="flex flex-col gap-3">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <div>
            <h3 className="text-base font-semibold text-text">{t('auth.access.account')}</h3>
            <p className="text-sm text-text-muted">{account?.email ?? person.email ?? t('auth.access.noEmail')}</p>
          </div>
          <StatusBadge
            tone={account ? STATUS_TONES[account.status] : 'neutral'}
            label={account ? t(`auth.status.${account.status}`) : t('auth.access.noAccount')}
          />
        </div>

        {account && account.status !== 'INVITED' && (
          <div className="flex flex-wrap items-end gap-3">
            <Field label={t('auth.access.platformRole')} className="min-w-48">
              <Select
                value={account.globalRole}
                disabled={busy}
                onChange={(event) => change.mutate({ globalRole: event.target.value })}
              >
                <option value="MEMBER">{t('auth.roles.MEMBER')}</option>
                <option value="PLATFORM_ADMIN">{t('auth.roles.PLATFORM_ADMIN')}</option>
              </Select>
            </Field>
            {account.status === 'ACTIVE' ? (
              <Button variant="secondary" disabled={busy} onClick={() => change.mutate({ status: 'DISABLED' })}>
                {t('auth.access.disable')}
              </Button>
            ) : (
              <Button variant="secondary" disabled={busy} onClick={() => change.mutate({ status: 'ACTIVE' })}>
                {t('auth.access.enable')}
              </Button>
            )}
            {account.status === 'ACTIVE' && (
              <Button variant="secondary" icon={RotateCcw} loading={resetLink.isPending} disabled={busy} onClick={() => resetLink.mutate()}>
                {t('auth.access.resetLink')}
              </Button>
            )}
          </div>
        )}

        {(!account || account.status === 'INVITED') && (
          <div>
            <Button icon={Mail} loading={invite.isPending} disabled={busy} onClick={() => invite.mutate()}>
              {account ? t('auth.access.inviteAgain') : t('auth.access.invite')}
            </Button>
          </div>
        )}

        {link && !link.emailSent && <LinkToShare path={link.linkPath} />}
        <FormAlert>{error?.message}</FormAlert>
      </section>

      <section className="flex flex-col gap-3">
        <div>
          <h3 className="text-base font-semibold text-text">{t('auth.access.moduleRoles')}</h3>
          <p className="text-sm text-text-muted">{t('auth.access.moduleRolesHint')}</p>
        </div>
        <ul className="divide-y divide-border-divider rounded-tile border border-border-subtle">
          {catalogs.data.map((catalog) => (
            <li key={catalog.module} className="flex flex-wrap items-center justify-between gap-3 px-4 py-3">
              <span className="text-sm font-medium text-text">{t(`${catalog.module}:name`, { defaultValue: catalog.module })}</span>
              <span className="flex flex-wrap gap-4">
                {catalog.roles.map((role) => {
                  const held = (moduleRoles[catalog.module] ?? []).includes(role.code)
                  return (
                    <label key={role.code} className="flex min-h-9 items-center gap-2 text-sm text-text" title={role.description}>
                      <input
                        type="checkbox"
                        className="h-4 w-4 accent-primary"
                        checked={held}
                        disabled={roles.isPending}
                        onChange={() => {
                          const current = moduleRoles[catalog.module] ?? []
                          const codes = held ? current.filter((code) => code !== role.code) : [...current, role.code]
                          roles.mutate({ module: catalog.module, codes })
                        }}
                      />
                      {t(`auth.moduleRole.${role.code}`, { defaultValue: role.code })}
                    </label>
                  )
                })}
              </span>
            </li>
          ))}
        </ul>
      </section>
    </div>
  )
}

/** A one-time link to give to the person, when the application sends no email. */
function LinkToShare({ path }) {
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
