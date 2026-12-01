import { useAccess } from '../../shared/auth/useAccess'

/** Whether the access panel can open: the identity module is on and the user is a platform admin. */
export function useCanManageAccess() {
  const { enabled, user } = useAccess()
  return enabled && user?.globalRole === 'PLATFORM_ADMIN'
}
