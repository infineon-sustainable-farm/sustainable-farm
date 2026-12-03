import { useContext } from 'react'
import { AccessContext } from '../shared/auth/accessContext'
import { moduleAccessOf } from '../shared/auth/useAccess'

/**
 * The modules the signed-in user may open (ADR 0005): every one for a platform admin or without
 * the identity module, otherwise those where it holds a role. The launcher and the sidebar show
 * these only.
 *
 * @param {object[]} navs `nav` exports of the integrated modules
 */
export function useVisibleNavs(navs) {
  const context = useContext(AccessContext)
  return navs.filter((nav) => moduleAccessOf(context, nav.id).canView)
}

/**
 * The sidebar items of a module the signed-in user may open: an item with `roles` shows only to a
 * user holding one of them in the module (or a platform admin, or without the identity module).
 *
 * @param {object | null} nav `nav` export of the current module
 */
export function useVisibleItems(nav) {
  const context = useContext(AccessContext)
  if (!nav) return []
  const access = moduleAccessOf(context, nav.id)
  return nav.items.filter((item) => !item.roles || item.roles.some((role) => access.hasRole(role)))
}
