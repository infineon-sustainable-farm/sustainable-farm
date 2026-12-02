import { useState } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { Mail, RotateCcw, ShieldCheck, UserCheck, UserX } from 'lucide-react'
import { useTranslation } from 'react-i18next'
import { Button, ConfirmDialog, ErrorState, Modal, SegmentedControl, Skeleton, StatusBadge, useToast } from '../../../shared/ui'
import { AUTH_KEYS, authApi } from '../authApi'
import FormAlert from '../FormAlert'
import { useAuth } from '../useAuth'
import LinkToShare from './LinkToShare'
import ModuleRoleRows from './ModuleRoleRows'
import PersonAvatar from './PersonAvatar'
import { STATUS_TONES } from './accessLabels'

/**
 * Everything an admin does for one person (ADR 0005), in three steps read from top to bottom: the
 * account (what state it is in, and the one next action), whether the person administers the
 * platform, and which modules it opens, each in one click.
 *
 * @param {{ person: { personId: number, fullName: string, email?: string } | null, navs?: object[],
 *   onClose: () => void }} props
 */
export default function PersonAccessDialog({ person, navs, onClose }) {
  const { t } = useTranslation()
  return (
    <Modal
      open={Boolean(person)}
      onClose={onClose}
      size="xl"
      title={person ? t('auth.access.title', { name: person.fullName }) : ''}
    >
      {person && <AccessContent person={person} navs={navs} />}
    </Modal>
  )
}

function AccessContent({ person, navs }) {
  const { t } = useTranslation()
  const queryClient = useQueryClient()
  const toast = useToast()
  const { user } = useAuth()
  const [link, setLink] = useState(null)
  const [confirmDisable, setConfirmDisable] = useState(false)
  const access = useQuery({ queryKey: AUTH_KEYS.person(person.personId), queryFn: () => authApi.personAccess(person.personId) })
  const catalogs = useQuery({ queryKey: AUTH_KEYS.catalogs, queryFn: authApi.catalogs, staleTime: Infinity })

  const changed = () => {
    queryClient.invalidateQueries({ queryKey: AUTH_KEYS.person(person.personId) })
    queryClient.invalidateQueries({ queryKey: AUTH_KEYS.people })
  }
  const afterLink = (result) => {
    changed()
    setLink(result)
    toast.success(result.emailSent ? t('auth.access.emailSent') : t('auth.access.linkReady'))
  }
  const invite = useMutation({ mutationFn: () => authApi.invite(person.personId, 'MEMBER'), onSuccess: afterLink })
  const resetLink = useMutation({ mutationFn: () => authApi.resetLink(access.data.account.accountId), onSuccess: afterLink })
  const change = useMutation({
    mutationFn: (accountChange) => authApi.changeAccount(access.data.account.accountId, accountChange),
    onSuccess: () => {
      changed()
      toast.success(t('auth.access.saved'))
    },
  })
  // One click, one save: the choice shows at once and the clicks are never blocked; a failure
  // brings back what the server holds.
  const rolesKey = ['identity', 'set-role', person.personId]
  const role = useMutation({
    mutationKey: rolesKey,
    // Saved one after the other, in the order of the clicks: the last click wins.
    scope: { id: `set-role-${person.personId}` },
    mutationFn: ({ module, code }) => authApi.setModuleRole(person.personId, module, code || null),
    onMutate: ({ module, code }) => {
      queryClient.setQueryData(AUTH_KEYS.person(person.personId), (current) => {
        if (!current) return current
        const roles = { ...current.moduleRoles }
        if (code) roles[module] = code
        else delete roles[module]
        return { ...current, moduleRoles: roles }
      })
    },
    onSuccess: () => toast.success(t('auth.access.saved')),
    onSettled: () => {
      // Reload once the last save is done, so that the display never goes back between two clicks.
      if (queryClient.isMutating({ mutationKey: rolesKey }) > 1) return
      queryClient.invalidateQueries({ queryKey: AUTH_KEYS.person(person.personId) })
      queryClient.invalidateQueries({ queryKey: AUTH_KEYS.people })
    },
  })

  if (access.isPending || catalogs.isPending) return <Skeleton className="h-64" />
  if (access.isError || catalogs.isError) {
    return <ErrorState onRetry={() => { access.refetch(); catalogs.refetch() }} />
  }

  const account = access.data.account
  const email = account?.email ?? access.data.email ?? person.email
  const state = account?.status ?? 'NONE'
  const isAdmin = account?.globalRole === 'PLATFORM_ADMIN'
  const isSelf = Boolean(account) && account.accountId === user?.accountId
  const busy = invite.isPending || resetLink.isPending || change.isPending
  const error = invite.error ?? resetLink.error ?? change.error ?? role.error
  const modules = catalogs.data.filter((catalog) => !catalog.sharedReads)
  const referentials = catalogs.data.filter((catalog) => catalog.sharedReads)
  const lastLogin = account?.lastLoginAt
    ? new Intl.DateTimeFormat(undefined, { dateStyle: 'medium', timeStyle: 'short' }).format(new Date(account.lastLoginAt))
    : null

  return (
    <div className="flex flex-col gap-6">
      <div className="flex items-center gap-3">
        <PersonAvatar name={person.fullName} size="lg" />
        <div className="min-w-0 flex-1">
          <p className="truncate text-base font-semibold text-text">{person.fullName}</p>
          <p className="truncate text-sm text-text-muted">{email ?? t('auth.access.noEmail')}</p>
        </div>
        <StatusBadge tone={STATUS_TONES[state]} label={state === 'NONE' ? t('auth.access.noAccount') : t(`auth.status.${state}`)} />
      </div>

      <Step number={1} title={t('auth.access.account')}>
        <p className="text-sm text-text">{t(`auth.admin.state.${state}`, { date: lastLogin ?? t('auth.admin.never') })}</p>
        <div className="flex flex-wrap gap-2">
          {state === 'NONE' && (
            <Button icon={Mail} loading={invite.isPending} disabled={busy || !email} onClick={() => invite.mutate()}>
              {t('auth.access.invite')}
            </Button>
          )}
          {state === 'INVITED' && (
            <Button icon={Mail} loading={invite.isPending} disabled={busy} onClick={() => invite.mutate()}>
              {t('auth.access.inviteAgain')}
            </Button>
          )}
          {state === 'ACTIVE' && (
            <>
              <Button variant="secondary" icon={RotateCcw} loading={resetLink.isPending} disabled={busy} onClick={() => resetLink.mutate()}>
                {t('auth.access.resetLink')}
              </Button>
              {!isSelf && (
                <Button variant="secondary" icon={UserX} disabled={busy} onClick={() => setConfirmDisable(true)}>
                  {t('auth.access.disable')}
                </Button>
              )}
            </>
          )}
          {state === 'DISABLED' && (
            <Button icon={UserCheck} loading={change.isPending} disabled={busy} onClick={() => change.mutate({ status: 'ACTIVE' })}>
              {t('auth.access.enable')}
            </Button>
          )}
        </div>
        {state === 'NONE' && !email && <p className="text-xs text-text-muted">{t('auth.admin.needsEmail')}</p>}
        {link && !link.emailSent && <LinkToShare path={link.linkPath} />}
      </Step>

      <Step number={2} title={t('auth.access.platformRole')}>
        <SegmentedControl
          label={t('auth.access.platformRole')}
          options={[
            { value: 'MEMBER', label: t('auth.roles.MEMBER') },
            { value: 'PLATFORM_ADMIN', label: t('auth.roles.PLATFORM_ADMIN') },
          ]}
          value={account?.globalRole ?? 'MEMBER'}
          disabled={!account || isSelf || busy}
          onChange={(globalRole) => change.mutate({ globalRole })}
        />
        <p className="text-xs text-text-muted">
          {!account ? t('auth.admin.roleAfterInvite') : isSelf ? t('auth.admin.selfRole') : t('auth.admin.platformRoleHelp')}
        </p>
      </Step>

      <Step number={3} title={t('auth.access.moduleRoles')}>
        {isAdmin ? (
          <p className="flex items-center gap-2 rounded-tile bg-primary-tint px-4 py-3 text-sm text-text">
            <ShieldCheck size={18} aria-hidden="true" className="shrink-0 text-primary" />
            {t('auth.access.adminHasAll')}
          </p>
        ) : (
          <>
            <p className="text-xs text-text-muted">{t('auth.access.moduleRolesHint')}</p>
            <ModuleRoleRows
              catalogs={modules}
              roles={access.data.moduleRoles ?? {}}
              navs={navs}
              onChange={(module, code) => role.mutate({ module, code })}
            />
            {referentials.length > 0 && (
              <>
                <p className="pt-2 text-sm font-semibold text-text">{t('auth.access.referentials')}</p>
                <p className="text-xs text-text-muted">{t('auth.access.referentialsHint')}</p>
                <ModuleRoleRows
                  catalogs={referentials}
                  roles={access.data.moduleRoles ?? {}}
                  navs={navs}
                  onChange={(module, code) => role.mutate({ module, code })}
                />
              </>
            )}
          </>
        )}
      </Step>

      <FormAlert>{error?.message}</FormAlert>

      <ConfirmDialog
        open={confirmDisable}
        title={t('auth.admin.disableTitle', { name: person.fullName })}
        message={t('auth.admin.disableMessage')}
        confirmLabel={t('auth.access.disable')}
        onConfirm={() => change.mutate({ status: 'DISABLED' }, { onSettled: () => setConfirmDisable(false) })}
        onClose={() => setConfirmDisable(false)}
        loading={change.isPending}
      />
    </div>
  )
}

/** A numbered step of the dialog. */
function Step({ number, title, children }) {
  return (
    <section className="flex flex-col gap-3">
      <h3 className="flex items-center gap-2 text-sm font-semibold tracking-wide text-text uppercase">
        <span aria-hidden="true" className="flex size-6 items-center justify-center rounded-pill bg-primary text-xs text-on-primary">
          {number}
        </span>
        {title}
      </h3>
      {children}
    </section>
  )
}
