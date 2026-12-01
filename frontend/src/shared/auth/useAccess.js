import { useContext } from 'react'
import { AccessContext } from './accessContext'

export const EDITOR = 'EDITOR'

/**
 * What the signed-in user may do in a module (ADR 0005). The backend stays the judge: this only
 * hides what would be refused.
 *
 * - `canEdit`: the user holds the EDITOR role of the module, or is a platform admin;
 * - `hasRole(role)`: the user holds that role of the module, or is a platform admin.
 *
 * Without the identity module (or before the backend answers), everything is allowed.
 *
 * @param {string} module the module id, as its `nav.id` ("machinery", "cropstorage")
 */
export function useAccess(module) {
  const { enabled, user } = useContext(AccessContext)
  const isPlatformAdmin = !enabled || user?.globalRole === 'PLATFORM_ADMIN'
  const roles = user?.moduleRoles?.[module] ?? []
  const hasRole = (role) => isPlatformAdmin || roles.includes(role)
  return { enabled, user, isPlatformAdmin, hasRole, canEdit: hasRole(EDITOR) }
}
