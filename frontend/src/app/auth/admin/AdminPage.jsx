import { useMemo, useState } from 'react'
import { useQuery } from '@tanstack/react-query'
import { Lock, MailQuestion, ShieldCheck, UserPlus, UserRoundX, Users } from 'lucide-react'
import { useSearchParams } from 'react-router-dom'
import { useTranslation } from 'react-i18next'
import {
  Badge, Button, EmptyState, ErrorState, Field, Input, KpiCard, PageHeader, SegmentedControl, Select, StatusBadge, Table, Tabs,
} from '../../../shared/ui'
import { useAccess } from '../../../shared/auth/useAccess'
import { AUTH_KEYS, authApi } from '../authApi'
import AddUserDialog from './AddUserDialog'
import AdminLayout from './AdminLayout'
import PersonAccessDialog from './PersonAccessDialog'
import PersonAvatar from './PersonAvatar'
import { FILTERS, STATUS_TONES, accountState, isAdmin, lacksAccess, moduleName, roleName } from './accessLabels'

/** How many module tags a row shows before "+n". */
const VISIBLE_TAGS = 3

/**
 * The Administration screen (ADR 0005): the home of a platform admin after signing in. On top what
 * needs attention (invitations waiting, people without an account or without a module), then every
 * person with the state of its account and the modules it opens, each with one clear action. Adding
 * a user is the main button. Part of app/auth: it goes away with the identity module.
 *
 * @param {{ navs?: object[] }} props the `nav` exports of the modules (their icons)
 */
export default function AdminPage({ navs = [] }) {
  const { t } = useTranslation()
  const { enabled, isPlatformAdmin } = useAccess()
  return (
    <AdminLayout>
      {enabled && isPlatformAdmin ? (
        <AdminContent navs={navs} />
      ) : (
        <EmptyState icon={Lock} title={t('auth.admin.forbiddenTitle')} message={t('auth.admin.forbidden')} />
      )}
    </AdminLayout>
  )
}

function AdminContent({ navs }) {
  const { t } = useTranslation()
  const [params, setParams] = useSearchParams()
  const [selected, setSelected] = useState(null)
  const [adding, setAdding] = useState(false)
  const people = useQuery({ queryKey: AUTH_KEYS.people, queryFn: authApi.people })
  const catalogs = useQuery({ queryKey: AUTH_KEYS.catalogs, queryFn: authApi.catalogs, staleTime: Infinity })
  const filter = FILTERS[params.get('filter')] ? params.get('filter') : 'all'
  const setFilter = (next) => setParams(next === 'all' ? {} : { filter: next }, { replace: true })
  const all = people.data ?? []
  const count = (name) => all.filter(FILTERS[name]).length

  return (
    <div className="flex flex-col gap-6">
      <PageHeader
        title={t('auth.admin.title')}
        subtitle={t('auth.admin.subtitle')}
        actions={<Button icon={UserPlus} onClick={() => setAdding(true)}>{t('auth.admin.add.title')}</Button>}
      />

      {people.isError || catalogs.isError ? (
        <ErrorState onRetry={() => { people.refetch(); catalogs.refetch() }} />
      ) : (
        <>
          <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 xl:grid-cols-4">
            <KpiCard icon={Users} label={t('auth.admin.kpi.active')} value={people.isPending ? '…' : count('active')} to="?filter=active" />
            <KpiCard icon={MailQuestion} tone="info" label={t('auth.admin.kpi.invited')} hint={t('auth.admin.kpi.invitedHint')}
              value={people.isPending ? '…' : count('invited')} to="?filter=invited" />
            <KpiCard icon={UserRoundX} tone="warning" label={t('auth.admin.kpi.none')} hint={t('auth.admin.kpi.noneHint')}
              value={people.isPending ? '…' : count('none')} to="?filter=none" />
            <KpiCard icon={ShieldCheck} tone="error" label={t('auth.admin.kpi.noAccess')} hint={t('auth.admin.kpi.noAccessHint')}
              value={people.isPending ? '…' : count('noAccess')} to="?filter=noAccess" />
          </div>

          <Tabs
            label={t('auth.admin.title')}
            defaultValue="people"
            tabs={[
              {
                id: 'people',
                label: t('auth.admin.tabs.people'),
                icon: Users,
                content: (
                  <PeopleTab people={all} loading={people.isPending} filter={filter} onFilter={setFilter} count={count}
                    onOpen={setSelected} />
                ),
              },
              {
                id: 'modules',
                label: t('auth.admin.tabs.modules'),
                icon: ShieldCheck,
                content: <ModulesTab people={all} catalogs={catalogs.data ?? []} loading={people.isPending} onOpen={setSelected} />,
              },
            ]}
          />
        </>
      )}

      <PersonAccessDialog person={selected} navs={navs} onClose={() => setSelected(null)} />
      <AddUserDialog open={adding} navs={navs} onClose={() => setAdding(false)} />
    </div>
  )
}

/** The people of the directory: search, a filter by state, and one action per row. */
function PeopleTab({ people, loading, filter, onFilter, count, onOpen }) {
  const { t } = useTranslation()
  const [search, setSearch] = useState('')
  const rows = useMemo(() => {
    const needle = search.trim().toLowerCase()
    return people.filter((person) => FILTERS[filter](person)
      && (!needle || `${person.fullName} ${person.email ?? ''}`.toLowerCase().includes(needle)))
  }, [people, search, filter])

  const columns = [
    {
      key: 'fullName',
      header: t('auth.admin.columns.name'),
      sortValue: (person) => person.fullName,
      cell: (person) => (
        <span className="flex items-center gap-3">
          <PersonAvatar name={person.fullName} />
          <span className="min-w-0">
            <span className="block truncate font-semibold text-text">{person.fullName}</span>
            <span className="block truncate text-xs font-normal text-text-muted">{person.email ?? t('auth.access.noEmail')}</span>
          </span>
        </span>
      ),
    },
    {
      key: 'state',
      header: t('auth.admin.columns.account'),
      sortValue: accountState,
      hideBelow: 'sm',
      cell: (person) => {
        const state = accountState(person)
        return <StatusBadge tone={STATUS_TONES[state]} label={state === 'NONE' ? t('auth.access.noAccount') : t(`auth.status.${state}`)} />
      },
    },
    {
      key: 'access',
      hideBelow: 'md',
      header: t('auth.admin.columns.access'),
      sortValue: (person) => (isAdmin(person) ? 100 : Object.keys(person.moduleRoles ?? {}).length),
      cell: (person) => <AccessTags person={person} />,
    },
  ]

  return (
    <div className="flex flex-col gap-4 pt-2">
      <div className="flex flex-col gap-3 lg:flex-row lg:items-end">
        <Field label={t('auth.admin.search')} className="min-w-64 flex-1">
          <Input type="search" value={search} onChange={(event) => setSearch(event.target.value)} />
        </Field>
        <div className="overflow-x-auto">
          <SegmentedControl
            label={t('auth.admin.filterLabel')}
            value={filter}
            onChange={onFilter}
            options={Object.keys(FILTERS).map((name) => ({
              value: name,
              label: `${t(`auth.admin.filters.${name}`)} (${count(name)})`,
            }))}
          />
        </div>
      </div>
      <Table
        caption={t('auth.admin.tabs.people')}
        columns={columns}
        rows={rows}
        getRowKey={(person) => person.personId}
        loading={loading}
        emptyMessage={t('auth.admin.noPeople')}
        actionsHeader={t('auth.admin.columns.actions')}
        rowActions={(person) => <RowAction person={person} onOpen={onOpen} />}
        defaultSort={{ key: 'fullName', direction: 'asc' }}
      />
    </div>
  )
}

/** The one action of a row, named for what the person needs next. */
function RowAction({ person, onOpen }) {
  const { t } = useTranslation()
  const state = accountState(person)
  const label = state === 'NONE' ? t('auth.admin.actions.invite') : lacksAccess(person) ? t('auth.admin.actions.giveAccess') : t('auth.admin.actions.manage')
  return (
    <Button
      size="sm"
      variant={state === 'NONE' || lacksAccess(person) ? 'primary' : 'secondary'}
      aria-label={`${label} ${person.fullName}`}
      onClick={() => onOpen(person)}
    >
      {label}
    </Button>
  )
}

/** The modules a person opens, as tags "Module · Role". */
function AccessTags({ person }) {
  const { t } = useTranslation()
  if (isAdmin(person)) return <Badge tone="info" icon={ShieldCheck}>{t('auth.admin.allModules')}</Badge>
  const entries = Object.entries(person.moduleRoles ?? {})
  if (entries.length === 0) return <span className="text-sm text-text-muted">{t('auth.admin.noModule')}</span>
  return (
    <span className="flex flex-wrap gap-1">
      {entries.slice(0, VISIBLE_TAGS).map(([module, role]) => (
        <Badge key={module}>{`${moduleName(t, module)} · ${roleName(t, role)}`}</Badge>
      ))}
      {entries.length > VISIBLE_TAGS && <Badge>{`+${entries.length - VISIBLE_TAGS}`}</Badge>}
    </span>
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
  const admins = people.filter(isAdmin)

  const columns = [
    {
      key: 'fullName',
      header: t('auth.admin.columns.name'),
      cell: (person) => (
        <span className="flex items-center gap-3">
          <PersonAvatar name={person.fullName} />
          <span className="font-semibold text-text">{person.fullName}</span>
        </span>
      ),
      sortValue: (person) => person.fullName,
    },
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
      cell: (person) => {
        const state = accountState(person)
        return <StatusBadge tone={STATUS_TONES[state]} label={state === 'NONE' ? t('auth.access.noAccount') : t(`auth.status.${state}`)} />
      },
    },
  ]

  return (
    <div className="flex flex-col gap-4 pt-2">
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
        rowActions={(person) => (
          <Button size="sm" variant="secondary" aria-label={`${t('auth.admin.actions.manage')} ${person.fullName}`} onClick={() => onOpen(person)}>
            {t('auth.admin.actions.manage')}
          </Button>
        )}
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
