// Labels of the Administration screen (ADR 0005), shared by its tabs and the access dialog.

/** Tone of the account state badge. */
export const STATUS_TONES = { ACTIVE: 'success', INVITED: 'info', DISABLED: 'neutral' }

/** The state of a person's account: NONE without one. */
export function accountState(person) {
  return person.account?.status ?? 'NONE'
}

/** The translated name of a module, or of a referential (farm). */
export function moduleName(t, module) {
  return t(`auth.admin.referentials.${module}`, { defaultValue: '' }) || t(`${module}:name`, { defaultValue: module })
}

/** The translated name of a role of a module. */
export function roleName(t, code) {
  return t(`auth.moduleRole.${code}`, { defaultValue: code })
}
