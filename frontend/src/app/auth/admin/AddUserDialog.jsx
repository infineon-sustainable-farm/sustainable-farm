import { useId, useState } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { CircleCheck, UserPlus } from 'lucide-react'
import { useTranslation } from 'react-i18next'
import { Button, Field, Input, Modal, SegmentedControl, Skeleton } from '../../../shared/ui'
import { AUTH_KEYS, authApi } from '../authApi'
import FormAlert from '../FormAlert'
import LinkToShare from './LinkToShare'
import ModuleRoleRows from './ModuleRoleRows'
import { NO_ROLE } from './accessLabels'

const EMPTY = { fullName: '', email: '', globalRole: 'MEMBER', roles: {} }

/**
 * Adds a user in one go (ADR 0005): who (name and email; a person already in the Staff directory
 * is found by the email), whether it administers the platform, which modules it opens. The account
 * is invited at once: the person receives a link to choose its password, or the admin passes it on.
 *
 * @param {{ open: boolean, navs?: object[], onClose: () => void }} props
 */
export default function AddUserDialog({ open, navs, onClose }) {
  const { t } = useTranslation()
  const [form, setForm] = useState(EMPTY)
  const [result, setResult] = useState(null)
  const formId = useId()
  const queryClient = useQueryClient()
  const catalogs = useQuery({ queryKey: AUTH_KEYS.catalogs, queryFn: authApi.catalogs, staleTime: Infinity, enabled: open })
  const create = useMutation({
    mutationFn: () => authApi.createUser({
      fullName: form.fullName.trim(),
      email: form.email.trim(),
      globalRole: form.globalRole,
      moduleRoles: form.globalRole === 'PLATFORM_ADMIN'
        ? {}
        : Object.fromEntries(Object.entries(form.roles).filter(([, role]) => role !== NO_ROLE)),
    }),
    onSuccess: (link) => {
      queryClient.invalidateQueries({ queryKey: AUTH_KEYS.people })
      setResult(link)
    },
  })

  const setRole = (module, role) => setForm((current) => ({ ...current, roles: { ...current.roles, [module]: role } }))

  function close() {
    setForm(EMPTY)
    setResult(null)
    create.reset()
    onClose()
  }

  function again() {
    setForm(EMPTY)
    setResult(null)
    create.reset()
  }

  const ready = form.fullName.trim() !== '' && /^\S+@\S+\.\S+$/.test(form.email.trim())
  const error = create.error
    ? (create.error.status === 409 ? t('auth.admin.add.exists') : create.error.message)
    : null

  return (
    <Modal
      open={open}
      onClose={close}
      size="xl"
      dismissible={!create.isPending}
      title={t('auth.admin.add.title')}
      description={result ? null : t('auth.admin.add.subtitle')}
      footer={result ? (
        <>
          <Button variant="secondary" onClick={again}>{t('auth.admin.add.another')}</Button>
          <Button onClick={close}>{t('auth.admin.add.done')}</Button>
        </>
      ) : (
        <>
          <Button variant="secondary" disabled={create.isPending} onClick={close}>{t('auth.cancel')}</Button>
          <Button type="submit" form={formId} icon={UserPlus} loading={create.isPending} disabled={!ready}>
            {t('auth.admin.add.submit')}
          </Button>
        </>
      )}
    >
      {result ? (
        <div className="flex flex-col gap-4">
          <p className="flex items-center gap-2 text-base font-semibold text-text">
            <CircleCheck size={22} aria-hidden="true" className="text-success-fg" />
            {t('auth.admin.add.created', { name: result.account.fullName })}
          </p>
          {result.emailSent
            ? <p className="text-sm text-text-muted">{t('auth.admin.add.emailSent', { email: result.account.email })}</p>
            : <LinkToShare path={result.linkPath} />}
        </div>
      ) : (
        <form
          id={formId}
          className="flex flex-col gap-6"
          noValidate
          onSubmit={(event) => {
            event.preventDefault()
            if (ready) create.mutate()
          }}
        >
          <div className="grid gap-4 sm:grid-cols-2">
            <Field label={t('auth.admin.add.fullName')} required>
              <Input value={form.fullName} autoFocus onChange={(e) => setForm({ ...form, fullName: e.target.value })} />
            </Field>
            <Field label={t('auth.fields.email')} hint={t('auth.admin.add.emailHint')} required>
              <Input type="email" value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} />
            </Field>
          </div>

          <div className="flex flex-col gap-2">
            <p className="text-sm font-semibold text-text">{t('auth.access.platformRole')}</p>
            <SegmentedControl
              label={t('auth.access.platformRole')}
              options={[
                { value: 'MEMBER', label: t('auth.roles.MEMBER') },
                { value: 'PLATFORM_ADMIN', label: t('auth.roles.PLATFORM_ADMIN') },
              ]}
              value={form.globalRole}
              onChange={(globalRole) => setForm({ ...form, globalRole })}
            />
            <p className="text-xs text-text-muted">{t('auth.admin.platformRoleHelp')}</p>
          </div>

          {form.globalRole === 'MEMBER' && (
            <div className="flex flex-col gap-2">
              <p className="text-sm font-semibold text-text">{t('auth.access.moduleRoles')}</p>
              <p className="text-xs text-text-muted">{t('auth.admin.add.modulesHint')}</p>
              {catalogs.isPending ? <Skeleton className="h-40" /> : (
                <>
                  <ModuleRoleRows catalogs={(catalogs.data ?? []).filter((c) => !c.sharedReads)} roles={form.roles} navs={navs} onChange={setRole} />
                  {(catalogs.data ?? []).some((c) => c.sharedReads) && (
                    <>
                      <p className="pt-2 text-sm font-semibold text-text">{t('auth.access.referentials')}</p>
                      <p className="text-xs text-text-muted">{t('auth.access.referentialsHint')}</p>
                      <ModuleRoleRows catalogs={(catalogs.data ?? []).filter((c) => c.sharedReads)} roles={form.roles} navs={navs} onChange={setRole} />
                    </>
                  )}
                </>
              )}
            </div>
          )}

          <FormAlert>{error}</FormAlert>
        </form>
      )}
    </Modal>
  )
}
