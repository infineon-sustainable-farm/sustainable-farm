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
