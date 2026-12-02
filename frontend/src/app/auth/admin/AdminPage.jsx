import { useMemo, useState } from 'react'
import { useQuery } from '@tanstack/react-query'
import { ArrowLeft, Lock, ShieldCheck, UserCog, Users } from 'lucide-react'
import { Link } from 'react-router-dom'
import { useTranslation } from 'react-i18next'
import { EmptyState, ErrorState, Field, IconButton, Input, PageHeader, Select, StatusBadge, Table, Tabs } from '../../../shared/ui'
import { useAccess } from '../../../shared/auth/useAccess'
import LanguageSwitcher from '../../LanguageSwitcher'
import { focusOnSurface } from '../../styles'
import UserMenu from '../UserMenu'
import { AUTH_KEYS, authApi } from '../authApi'
import PersonAccessDialog from './PersonAccessDialog'
import { STATUS_TONES, accountState, moduleName, roleName } from './accessLabels'

const STATES = ['NONE', 'INVITED', 'ACTIVE', 'DISABLED']

/**
 * The Administration screen of the platform (ADR 0005), for platform admins only: the people of
 * the directory with their account and their module roles, and who may open each module. Part of
 * app/auth: it goes away with the identity module.
 */
export default function AdminPage() {
  const { t } = useTranslation()
  const { enabled, isPlatformAdmin } = useAccess()
  const [selected, setSelected] = useState(null)

  return (
    <div className="flex min-h-dvh flex-col bg-surface">
      <header className="flex flex-wrap items-center justify-between gap-4 border-b border-border-subtle px-4 py-3 sm:px-8">
        <div className="flex min-w-0 items-center gap-3">
          <img src="/logo.webp" alt="" width="40" height="40" className="size-10 shrink-0 rounded-tile" />
          <p className="truncate font-semibold text-text">{t('appName')}</p>
        </div>
        <div className="flex items-center gap-3">
          <UserMenu tone="onSurface" className="hidden w-56 sm:flex" />
          <LanguageSwitcher tone="onSurface" className="w-36 shrink-0" />
        </div>
      </header>
      <main className="mx-auto flex w-full max-w-6xl flex-1 flex-col gap-6 px-4 py-6 sm:px-8">
        <Link to="/" className={`inline-flex w-fit items-center gap-2 rounded-control text-sm font-medium text-primary hover:underline ${focusOnSurface}`}>
          <ArrowLeft size={16} aria-hidden="true" />
          {t('auth.admin.back')}
        </Link>
        {enabled && isPlatformAdmin ? (
          <AdminContent onOpen={setSelected} />
        ) : (
          <EmptyState icon={Lock} title={t('auth.admin.forbiddenTitle')} message={t('auth.admin.forbidden')} />
        )}
      </main>
      <PersonAccessDialog person={selected} onClose={() => setSelected(null)} />
    </div>
  )
}

function AdminContent({ onOpen }) {
  const { t } = useTranslation()
  const people = useQuery({ queryKey: AUTH_KEYS.people, queryFn: authApi.people })
  const catalogs = useQuery({ queryKey: AUTH_KEYS.catalogs, queryFn: authApi.catalogs, staleTime: Infinity })
  const failed = people.isError || catalogs.isError
  const loading = people.isPending || catalogs.isPending

  return (
    <>
      <PageHeader title={t('auth.admin.title')} subtitle={t('auth.admin.subtitle')} />
      {failed ? (
        <ErrorState onRetry={() => { people.refetch(); catalogs.refetch() }} />
      ) : (
        <Tabs
          label={t('auth.admin.title')}
          defaultValue="people"
          tabs={[
            {
              id: 'people',
              label: t('auth.admin.tabs.people'),
              icon: Users,
              content: <PeopleTab people={people.data ?? []} loading={loading} onOpen={onOpen} />,
            },
            {
              id: 'modules',
              label: t('auth.admin.tabs.modules'),
              icon: ShieldCheck,
              content: (
                <ModulesTab people={people.data ?? []} catalogs={catalogs.data ?? []} loading={loading} onOpen={onOpen} />
              ),
            },
          ]}
        />
      )}
    </>
  )
}

/** Every person of the directory: account state, platform role, modules; search and state filter. */
function PeopleTab({ people, loading, onOpen }) {
  const { t } = useTranslation()
  const [search, setSearch] = useState('')
  const [state, setState] = useState('')
  const rows = useMemo(() => {
    const needle = search.trim().toLowerCase()
    return people.filter((person) =>
      (!state || accountState(person) === state)
      && (!needle || `${person.fullName} ${person.email ?? ''}`.toLowerCase().includes(needle)))
  }, [people, search, state])

  const columns = [
    { key: 'fullName', header: t('auth.admin.columns.name') },
    { key: 'email', header: t('auth.admin.columns.email'), cell: (person) => person.email ?? '—' },
    {
      key: 'state',
      header: t('auth.admin.columns.account'),
      sortValue: accountState,
      cell: (person) => (person.account
        ? <StatusBadge tone={STATUS_TONES[person.account.status]} label={t(`auth.status.${person.account.status}`)} />
        : <StatusBadge tone="neutral" label={t('auth.access.noAccount')} />),
    },
    {
      key: 'role',
      header: t('auth.admin.columns.platformRole'),
      sortValue: (person) => person.account?.globalRole ?? '',
      cell: (person) => (person.account ? t(`auth.roles.${person.account.globalRole}`) : '—'),
    },
    {
      key: 'modules',
      header: t('auth.admin.columns.modules'),
      align: 'right',
      sortValue: (person) => moduleCount(person),
      cell: (person) => (person.account?.globalRole === 'PLATFORM_ADMIN' ? t('auth.admin.allModules') : moduleCount(person)),
    },
  ]

  return (
    <div className="flex flex-col gap-4 pt-4">
      <div className="flex flex-wrap items-end gap-3">
        <Field label={t('auth.admin.search')} className="min-w-64 flex-1">
          <Input type="search" value={search} onChange={(event) => setSearch(event.target.value)} />
        </Field>
        <Field label={t('auth.admin.columns.account')} className="w-48">
          <Select value={state} onChange={(event) => setState(event.target.value)}>
            <option value="">{t('auth.admin.allStates')}</option>
            {STATES.map((code) => (
              <option key={code} value={code}>{code === 'NONE' ? t('auth.access.noAccount') : t(`auth.status.${code}`)}</option>
            ))}
          </Select>
        </Field>
      </div>
      <Table
        caption={t('auth.admin.tabs.people')}
        columns={columns}
        rows={rows}
        getRowKey={(person) => person.personId}
        loading={loading}
        emptyMessage={t('auth.admin.noPeople')}
        actionsHeader={t('auth.admin.columns.actions')}
        rowActions={(person) => (
          <OpenAccess person={person} onOpen={onOpen} />
        )}
        defaultSort={{ key: 'fullName', direction: 'asc' }}
      />
    </div>
  )
}

/** For one module: who may open it, with which role. Platform admins are listed apart. */
function ModulesTab({ people, catalogs: all, loading, onOpen }) {
  const { t } = useTranslation()
  const [module, setModule] = useState('')
  // The business modules first, then the shared referentials.
  const catalogs = [...all.filter((c) => !c.sharedReads), ...all.filter((c) => c.sharedReads)]
  const current = module || catalogs[0]?.module || ''
  const catalog = catalogs.find((c) => c.module === current)
  const holders = people.filter((person) => person.moduleRoles?.[current])
  const admins = people.filter((person) => person.account?.globalRole === 'PLATFORM_ADMIN')

  const columns = [
    { key: 'fullName', header: t('auth.admin.columns.name') },
    {
      key: 'role',
      header: t('auth.admin.columns.role'),
      sortValue: (person) => catalog?.roles.findIndex((role) => role.code === person.moduleRoles[current]) ?? 0,
      cell: (person) => roleName(t, person.moduleRoles[current]),
    },
    {
      key: 'state',
      header: t('auth.admin.columns.account'),
      sortValue: accountState,
      cell: (person) => (person.account
        ? <StatusBadge tone={STATUS_TONES[person.account.status]} label={t(`auth.status.${person.account.status}`)} />
        : <StatusBadge tone="neutral" label={t('auth.access.noAccount')} />),
    },
  ]

  return (
    <div className="flex flex-col gap-4 pt-4">
      <Field label={t('auth.admin.module')} className="w-64">
        <Select value={current} onChange={(event) => setModule(event.target.value)}>
          {catalogs.map((c) => <option key={c.module} value={c.module}>{moduleName(t, c.module)}</option>)}
        </Select>
      </Field>
      {catalog?.sharedReads && <p className="text-sm text-text-muted">{t('auth.access.referentialsHint')}</p>}
      <Table
        caption={moduleName(t, current)}
        columns={columns}
        rows={holders}
        getRowKey={(person) => person.personId}
        loading={loading}
        emptyMessage={t('auth.admin.nobodyInModule')}
        actionsHeader={t('auth.admin.columns.actions')}
        rowActions={(person) => <OpenAccess person={person} onOpen={onOpen} />}
        defaultSort={{ key: 'fullName', direction: 'asc' }}
      />
      {admins.length > 0 && (
        <p className="text-sm text-text-muted">
          {t('auth.admin.adminsToo', { names: admins.map((person) => person.fullName).join(', ') })}
        </p>
      )}
    </div>
  )
}

function OpenAccess({ person, onOpen }) {
  const { t } = useTranslation()
  return (
    <IconButton icon={UserCog} label={t('auth.admin.manage', { name: person.fullName })} onClick={() => onOpen(person)} />
  )
}

function moduleCount(person) {
  return Object.keys(person.moduleRoles ?? {}).length
}
