// Labels and rules of the Administration screen (ADR 0005), shared by its parts.
import { MapPinned } from 'lucide-react'

/** Tone of the account state badge. */
export const STATUS_TONES = { ACTIVE: 'success', INVITED: 'info', DISABLED: 'neutral', NONE: 'warning' }

/** Value of a role choice meaning "no access" (or "read only" for a shared referential). */
export const NO_ROLE = ''

/** The state of a person's account: NONE without one. */
export function accountState(person) {
  return person.account?.status ?? 'NONE'
}

export function isAdmin(person) {
  return person.account?.globalRole === 'PLATFORM_ADMIN'
}

/** An active member who opens no module yet: an admin still has to give the access. */
export function lacksAccess(person) {
  return accountState(person) === 'ACTIVE' && !isAdmin(person) && Object.keys(person.moduleRoles ?? {}).length === 0
}

/** The filters of the people list, with the test of each. */
export const FILTERS = {
  all: () => true,
  active: (person) => accountState(person) === 'ACTIVE',
  invited: (person) => accountState(person) === 'INVITED',
  none: (person) => accountState(person) === 'NONE',
  noAccess: lacksAccess,
  disabled: (person) => accountState(person) === 'DISABLED',
}

/** The translated name of a module, or of a shared referential (farm). */
export function moduleName(t, module) {
  return t(`auth.admin.referentials.${module}`, { defaultValue: '' }) || t(`${module}:name`, { defaultValue: module })
}

/** The icon of a module, from its `nav`; the farm referential has its own. */
export function moduleIcon(navs, module) {
  if (module === 'farm') return MapPinned
  return navs?.find((nav) => nav.id === module)?.icon ?? null
}

/** The translated name of a role of a module. */
export function roleName(t, code) {
  return t(`auth.moduleRole.${code}`, { defaultValue: code })
}

/** Initials of a name, for the avatar. */
export function initials(name) {
  return (name ?? '?').split(/\s+/).filter(Boolean).slice(0, 2).map((part) => part[0]).join('').toUpperCase()
}
