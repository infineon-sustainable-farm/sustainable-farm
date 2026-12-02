import { useTranslation } from 'react-i18next'
import { SegmentedControl } from '../../../shared/ui'
import { NO_ROLE, moduleIcon, moduleName, roleName } from './accessLabels'

/**
 * One line per module: its icon and name, what the chosen role allows, and the choice itself in one
 * click ("No access", then the roles of the module from the weakest). A shared referential starts
 * at "Read" instead: everyone signed in reads it.
 *
 * @param {{ catalogs: object[], roles: Record<string, string>, navs?: object[], disabled?: boolean,
 *   onChange: (module: string, role: string) => void }} props
 */
export default function ModuleRoleRows({ catalogs, roles, navs, disabled = false, onChange }) {
  const { t } = useTranslation()
  return (
    <ul className="divide-y divide-border-divider rounded-tile border border-border-subtle bg-surface-raised">
      {catalogs.map((catalog) => {
        const name = moduleName(t, catalog.module)
        const Icon = moduleIcon(navs, catalog.module)
        const current = roles[catalog.module] ?? NO_ROLE
        const writers = catalog.sharedReads ? catalog.roles.filter((role) => role.writes) : catalog.roles
        const options = [
          { value: NO_ROLE, label: catalog.sharedReads ? t('auth.access.readOnly') : t('auth.access.noModuleAccess') },
          ...writers.map((role) => ({ value: role.code, label: roleName(t, role.code) })),
        ]
        const help = current === NO_ROLE
          ? t(catalog.sharedReads ? 'auth.roleHelp.SHARED' : 'auth.roleHelp.NONE')
          : t(`auth.roleHelp.${current}`, { defaultValue: '' })
        return (
          <li key={catalog.module} className="flex flex-wrap items-center gap-x-4 gap-y-2 px-4 py-3">
            <span className="flex size-9 shrink-0 items-center justify-center rounded-tile bg-primary-tint text-primary">
              {Icon && <Icon size={18} aria-hidden="true" />}
            </span>
            <div className="min-w-40 flex-1">
              <p className="text-sm font-semibold text-text">{name}</p>
              <p className="text-xs text-text-muted">{help}</p>
            </div>
            <SegmentedControl
              size="sm"
              label={t('auth.access.roleIn', { module: name })}
              options={options}
              value={current}
              disabled={disabled}
              onChange={(role) => onChange(catalog.module, role)}
            />
          </li>
        )
      })}
    </ul>
  )
}
