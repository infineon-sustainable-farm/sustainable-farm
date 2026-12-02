import { useState } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { Copy, Mail, RotateCcw } from 'lucide-react'
import { useTranslation } from 'react-i18next'
import { Button, ErrorState, Field, Modal, Select, Skeleton, StatusBadge, useToast } from '../../../shared/ui'
import { AUTH_KEYS, authApi } from '../authApi'
import FormAlert from '../FormAlert'
import { STATUS_TONES, moduleName, roleName } from './accessLabels'

/** Value of the role list meaning "no access to the module". */
const NO_ACCESS = ''

/**
 * Access of one person of the directory (ADR 0005), in the Administration screen: the sign-in
 * account (invitation, reset link, enable or disable, platform role) and one role per module.
 *
 * @param {{ person: { personId: number, fullName: string, email?: string } | null, onClose: () => void }} props
 */
export default function PersonAccessDialog({ person, onClose }) {
  const { t } = useTranslation()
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

  const changed = () => {
    queryClient.invalidateQueries({ queryKey: AUTH_KEYS.person(person.personId) })
    queryClient.invalidateQueries({ queryKey: AUTH_KEYS.people })
  }
  const afterLink = (result) => {
    changed()
    setLink(result)
    if (result.emailSent) toast.success(t('auth.access.emailSent'))
  }
  const invite = useMutation({ mutationFn: () => authApi.invite(person.personId, 'MEMBER'), onSuccess: afterLink })
  const resetLink = useMutation({ mutationFn: () => authApi.resetLink(access.data.account.accountId), onSuccess: afterLink })
  const change = useMutation({
    mutationFn: (accountChange) => authApi.changeAccount(access.data.account.accountId, accountChange),
    onSuccess: changed,
  })
  const role = useMutation({
    mutationFn: ({ module, code }) => authApi.setModuleRole(person.personId, module, code || null),
    onSuccess: (data) => {
      queryClient.setQueryData(AUTH_KEYS.person(person.personId), data)
      queryClient.invalidateQueries({ queryKey: AUTH_KEYS.people })
    },
  })

  if (access.isPending || catalogs.isPending) return <Skeleton className="h-40" />
  if (access.isError || catalogs.isError) {
    return <ErrorState onRetry={() => { access.refetch(); catalogs.refetch() }} />
  }

  const account = access.data.account
  const moduleRoles = access.data.moduleRoles ?? {}
  const error = invite.error ?? resetLink.error ?? change.error ?? role.error
  const busy = invite.isPending || resetLink.isPending || change.isPending
  const isAdmin = account?.globalRole === 'PLATFORM_ADMIN'
  const modules = catalogs.data.filter((catalog) => !catalog.sharedReads)
  const referentials = catalogs.data.filter((catalog) => catalog.sharedReads)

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
            <Button icon={Mail} loading={invite.isPending} disabled={busy || !person.email} onClick={() => invite.mutate()}>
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
          <p className="text-sm text-text-muted">
            {isAdmin ? t('auth.access.adminHasAll') : t('auth.access.moduleRolesHint')}
          </p>
        </div>
        <RoleList catalogs={modules} moduleRoles={moduleRoles} disabled={isAdmin || role.isPending}
          onChange={(module, code) => role.mutate({ module, code })} />
        {referentials.length > 0 && (
          <>
            <div>
              <h3 className="text-base font-semibold text-text">{t('auth.access.referentials')}</h3>
              <p className="text-sm text-text-muted">{t('auth.access.referentialsHint')}</p>
            </div>
            <RoleList catalogs={referentials} moduleRoles={moduleRoles} disabled={isAdmin || role.isPending} referential
              onChange={(module, code) => role.mutate({ module, code })} />
          </>
        )}
      </section>
    </div>
  )
}

/** One role list per module: "No access" (or "Read only" for a referential), then its roles. */
function RoleList({ catalogs, moduleRoles, disabled, referential = false, onChange }) {
  const { t } = useTranslation()
  return (
    <ul className="divide-y divide-border-divider rounded-tile border border-border-subtle">
      {catalogs.map((catalog) => {
        const roles = referential ? catalog.roles.filter((role) => role.writes) : catalog.roles
        return (
          <li key={catalog.module} className="flex flex-wrap items-center justify-between gap-x-4 gap-y-1 px-4 py-2">
            <span className="text-sm font-medium text-text">{moduleName(t, catalog.module)}</span>
            {/* The kit's select fills its box: the box gives it its width. */}
            <div className="w-full sm:w-52">
            <Select
              aria-label={t('auth.access.roleIn', { module: moduleName(t, catalog.module) })}
              value={moduleRoles[catalog.module] ?? NO_ACCESS}
              disabled={disabled}
              onChange={(event) => onChange(catalog.module, event.target.value)}
            >
              <option value={NO_ACCESS}>{referential ? t('auth.access.readOnly') : t('auth.access.noModuleAccess')}</option>
              {roles.map((role) => (
                <option key={role.code} value={role.code} title={role.description}>{roleName(t, role.code)}</option>
              ))}
            </Select>
            </div>
          </li>
        )
      })}
    </ul>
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
