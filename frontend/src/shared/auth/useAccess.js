import { useContext } from 'react'
import { AccessContext } from './accessContext'

export const VIEWER = 'VIEWER'
export const EDITOR = 'EDITOR'

/**
 * What a user may do in a module (ADR 0005), from the context of AccessContext: its role there
 * (`moduleAccess[module]`, one per module) and whether that role writes. A platform admin, or the
 * application without the identity module, may do everything.
 *
 * @param {{ enabled: boolean, user: object | null }} context
 * @param {string} module the module id, as its `nav.id` ("machinery", "cropstorage")
 */
export function moduleAccessOf({ enabled, user }, module) {
  const isPlatformAdmin = !enabled || user?.globalRole === 'PLATFORM_ADMIN'
  const access = user?.moduleAccess?.[module] ?? null
  const role = access?.role ?? null
  return {
    isPlatformAdmin,
    role,
    canView: isPlatformAdmin || Boolean(access),
    canEdit: isPlatformAdmin || Boolean(access?.writes),
    hasRole: (code) => isPlatformAdmin || role === code,
  }
}

/**
 * What the signed-in user may do in a module (ADR 0005). The backend stays the judge: this only
 * hides what would be refused.
 *
 * - `canView`: the user holds a role in the module (it sees the module);
 * - `canEdit`: its role writes (EDITOR for most modules);
 * - `role`: its role in the module, or null;
 * - `hasRole(role)`: the user holds that role of the module.
 *
 * A platform admin may do everything; so may anyone without the identity module (or before the
 * backend answers).
 *
 * @param {string} module the module id, as its `nav.id` ("machinery", "cropstorage")
 */
export function useAccess(module) {
  const context = useContext(AccessContext)
  return { enabled: context.enabled, user: context.user, ...moduleAccessOf(context, module) }
}
